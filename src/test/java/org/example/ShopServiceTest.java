package org.example;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

class ShopServiceTest {
    private final Product keyboard = new Product("P1", "Tastatur", new BigDecimal("49.99"));
    private final Product mouse = new Product("P2", "Maus", new BigDecimal("19.99"));
    private final OrderRepo orderRepo = new OrderListRepo();
    private final ProductRepo productRepo = new ProductRepo(List.of(keyboard, mouse));
    private final ShopService shopService = new ShopService(productRepo, orderRepo);

    @BeforeEach
    void setUpStock() {
        shopService.receiveStock("P1", 10, "Startbestand");
        shopService.receiveStock("P2", 10, "Startbestand");
    }

    @Test
    void addOrder_ShouldSaveOrderWithQuantitiesAndTotalPrice_WhenQuantitiesAreValid() {
        // Given
        Map<String, Integer> quantities = Map.of("P1", 2, "P2", 1);

        // When
        shopService.addOrder(quantities);

        // Then
        assertThat(orderRepo.getAll()).singleElement().satisfies(order -> {
            assertThat(order.quantities()).containsExactlyInAnyOrderEntriesOf(Map.of(keyboard, 2, mouse, 1));
            assertThat(order.totalPrice()).isEqualByComparingTo("119.97");
        });
    }

    @Test
    void addOrder_ShouldCountItemsPerProduct_WhenProductIdIsRepeated() {
        // Given
        List<String> productIds = List.of("P2", "P2");

        // When
        shopService.addOrder(productIds);

        // Then
        assertThat(orderRepo.getAll()).singleElement().satisfies(order -> {
            assertThat(order.quantities()).containsOnlyKeys(mouse).containsEntry(mouse, 2);
            assertThat(order.totalPrice()).isEqualByComparingTo("39.98");
        });
    }

    @Test
    void addOrder_ShouldRejectWholeOrder_WhenOneProductIsUnknown() {
        // Given
        List<String> productIds = List.of("P1", "P99");

        // When
        shopService.addOrder(productIds);

        // Then
        assertThat(orderRepo.getAll()).isEmpty();
    }

    @Test
    void addOrder_ShouldRejectOrder_WhenQuantityIsZero() {
        // Given
        Map<String, Integer> quantities = Map.of("P1", 0);

        // When
        shopService.addOrder(quantities);

        // Then
        assertThat(orderRepo.getAll()).isEmpty();
    }

    @Test
    void changeQuantity_ShouldUpdateQuantityAndTotal_WhenNewQuantityIsValid() {
        // Given
        shopService.addOrder(Map.of("P1", 2, "P2", 1));
        Order order = orderRepo.getAll().get(0);

        // When
        shopService.changeOrderQuantity(order.id(), "P1", 3);

        // Then
        assertThat(orderRepo.getById(order.id()).quantities()).containsEntry(keyboard, 3);
        assertThat(order.totalPrice()).isEqualByComparingTo("169.96");
        assertThat(shopService.stockOf("P1")).isEqualTo(7);
        assertThat(shopService.stockLog().getLast().reference()).isEqualTo(order.id());
    }

    @Test
    void addOrder_ShouldKeepStockAndLogUnchanged_WhenOneProductHasInsufficientStock() {
        // Given
        Map<String, Integer> quantities = new LinkedHashMap<>();
        quantities.put("P1", 2);
        quantities.put("P2", 11);
        List<StockMovement> logBefore = shopService.stockLog();

        // When
        Order order = shopService.addOrder(quantities);

        // Then
        assertThat(order).isNull();
        assertThat(orderRepo.getAll()).isEmpty();
        assertThat(shopService.stockOf("P1")).isEqualTo(10);
        assertThat(shopService.stockOf("P2")).isEqualTo(10);
        assertThat(shopService.stockLog()).isEqualTo(logBefore);
    }

    @Test
    void changeOrderQuantity_ShouldKeepOrderAndStockUnchanged_WhenIncreaseExceedsStock() {
        // Given
        Order order = shopService.addOrder(Map.of("P1", 2));
        List<StockMovement> logBefore = shopService.stockLog();

        // When
        Throwable failure = catchThrowable(() -> shopService.changeOrderQuantity(order.id(), "P1", 11));

        // Then
        assertThat(failure).isInstanceOf(IllegalArgumentException.class);
        assertThat(order.quantities()).containsEntry(keyboard, 2);
        assertThat(shopService.stockOf("P1")).isEqualTo(8);
        assertThat(shopService.stockLog()).isEqualTo(logBefore);
    }

    @Test
    void cancelOrder_ShouldReturnStockAndLinkLogToOrder_WhenOrderExists() {
        // Given
        Order order = shopService.addOrder(Map.of("P1", 2));

        // When
        shopService.cancelOrder(order.id());

        // Then
        assertThat(orderRepo.getById(order.id())).isNull();
        assertThat(shopService.stockOf("P1")).isEqualTo(10);
        StockMovement lastMovement = shopService.stockLog().getLast();
        assertThat(lastMovement.reference()).isEqualTo(order.id());
        assertThat(lastMovement.change()).isEqualTo(2);
    }

    @Test
    void sendStock_ShouldDecreaseStockAndLogReference_WhenShipmentIsBooked() {
        // Given
        String receipt = shopService.receiveStock("P1", 5, "Lieferschein 42");

        // When
        String shipment = shopService.sendStock("P1", 3, "Wasserschaden");

        // Then
        assertThat(shopService.stockOf("P1")).isEqualTo(12);
        assertThat(shopService.stockLog()).extracting(StockMovement::reference).contains(receipt, shipment);
        assertThat(shopService.stockLog().getLast().change()).isEqualTo(-3);
    }

    @Test
    void addProducts_ShouldRejectWholeImport_WhenProductIdAlreadyExists() {
        // Given
        Product cable = new Product("2000000000015", "HDMI-Kabel", new BigDecimal("9.99"));
        List<StockedProduct> products = List.of(new StockedProduct(cable, 5), new StockedProduct(keyboard, 2));
        List<StockMovement> logBefore = shopService.stockLog();

        // When
        Throwable failure = catchThrowable(() -> shopService.addProducts(products, "import.csv"));

        // Then
        assertThat(failure).isInstanceOf(IllegalArgumentException.class);
        assertThat(productRepo.getById(cable.id())).isNull();
        assertThat(shopService.stockOf(cable.id())).isZero();
        assertThat(shopService.stockLog()).isEqualTo(logBefore);
    }
}
