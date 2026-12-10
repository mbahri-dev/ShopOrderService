package org.example;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class OrderListRepoTest {
    private final OrderRepo orderRepo = new OrderListRepo();
    private final Product keyboard = new Product("P1", "Tastatur", new BigDecimal("49.99"));
    private final Order firstOrder = new Order("B1", Map.of(keyboard, 1));
    private final Order secondOrder = new Order("B2", Map.of(keyboard, 2));

    @Test
    void add_ShouldStoreOrderById_WhenOrderIsAdded() {
        // Given
        orderRepo.add(firstOrder);

        // When
        orderRepo.add(secondOrder);

        // Then
        assertThat(orderRepo.getById("B2")).isSameAs(secondOrder);
    }

    @Test
    void getAll_ShouldReturnOrdersInInsertionOrder_WhenMultipleOrdersAreStored() {
        // Given
        orderRepo.add(firstOrder);
        orderRepo.add(secondOrder);

        // When
        List<Order> result = orderRepo.getAll();

        // Then
        assertThat(result).containsExactly(firstOrder, secondOrder);
    }

    @Test
    void remove_ShouldRemoveOnlyMatchingOrder_WhenOrderIdExists() {
        // Given
        orderRepo.add(firstOrder);
        orderRepo.add(secondOrder);

        // When
        orderRepo.remove("B1");

        // Then
        assertThat(orderRepo.getById("B1")).isNull();
        assertThat(orderRepo.getAll()).containsExactly(secondOrder);
    }

    @Test
    void getById_ShouldReturnNull_WhenOrderIdIsUnknown() {
        // Given
        orderRepo.add(firstOrder);

        // When
        Order result = orderRepo.getById("B99");

        // Then
        assertThat(result).isNull();
    }
}
