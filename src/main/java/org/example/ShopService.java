package org.example;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public class ShopService {
    private final ProductRepo productRepo;
    private final OrderRepo orderRepo;
    private final Inventory inventory = new Inventory();
    private final Set<String> issuedOrderIds = new HashSet<>();
    private int nextMovementNumber = 1;

    public ShopService(ProductRepo productRepo, OrderRepo orderRepo) {
        this.productRepo = productRepo;
        this.orderRepo = orderRepo;
    }

    public Order addOrder(List<String> productIds) {
        Map<String, Integer> quantities = new LinkedHashMap<>();

        for (String productId : productIds) {
            int quantity = quantities.getOrDefault(productId, 0);
            quantities.put(productId, quantity + 1);
        }

        return addOrder(quantities);
    }

    public synchronized Order addOrder(Map<String, Integer> quantities) {
        Map<Product, Integer> products = new LinkedHashMap<>();

        for (Map.Entry<String, Integer> entry : quantities.entrySet()) {
            String productId = entry.getKey();
            int quantity = entry.getValue();
            Product product = productRepo.getById(productId);

            if (product == null) {
                System.out.println("Produkt mit ID " + productId + " wurde nicht gefunden.");
                return null;
            }

            if (quantity < 1) {
                System.out.println("Die Menge für " + productId + " muss mindestens 1 sein.");
                return null;
            }

            try {
                inventory.checkChange(productId, -quantity);
            } catch (IllegalArgumentException exception) {
                System.out.println(exception.getMessage());
                return null;
            }

            products.put(product, quantity);
        }

        int number = 1000 + new Random().nextInt(9000);
        String orderId = "B" + number;

        while (issuedOrderIds.contains(orderId) || orderRepo.getById(orderId) != null) {
            number++;
            orderId = "B" + number;
        }

        Order order = new Order(orderId, products);
        orderRepo.add(order);
        issuedOrderIds.add(orderId);
        for (Map.Entry<Product, Integer> entry : products.entrySet()) {
            inventory.recordChange(entry.getKey().id(), -entry.getValue(), "Bestellung", orderId);
        }
        return order;
    }

    public synchronized int stockOf(String productId) {
        return inventory.quantityOf(productId);
    }

    public synchronized List<StockMovement> stockLog() {
        return inventory.movements();
    }

    public synchronized void addProducts(List<StockedProduct> products, String source) {
        Set<String> ids = new HashSet<>();
        for (Product product : productRepo.getAll()) {
            ids.add(product.id());
        }
        for (StockedProduct entry : products) {
            String id = entry.product().id();
            if (!ids.add(id)) {
                throw new IllegalArgumentException("Die Produkt-ID " + id + " ist bereits vergeben.");
            }
            if (entry.stock() < 0) {
                throw new IllegalArgumentException("Der Bestand für " + id + " muss mindestens 0 sein.");
            }
            inventory.checkChange(id, entry.stock());
        }

        for (StockedProduct entry : products) {
            productRepo.add(entry.product());
            inventory.recordChange(entry.product().id(), entry.stock(), "CSV-Import", source);
        }
    }

    public synchronized String receiveStock(String productId, int quantity, String reason) {
        checkMovement(productId, quantity);
        return moveStock(productId, quantity, "Wareneingang", "WE", reason);
    }

    public synchronized String sendStock(String productId, int quantity, String reason) {
        checkMovement(productId, quantity);
        return moveStock(productId, -quantity, "Warenausgang", "WA", reason);
    }

    private void checkMovement(String productId, int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Die Menge muss mindestens 1 sein.");
        }
        if (productRepo.getById(productId) == null) {
            throw new IllegalArgumentException("Produkt mit ID " + productId + " wurde nicht gefunden.");
        }
    }

    private String moveStock(String productId, int change, String cause, String prefix, String reason) {
        inventory.checkChange(productId, change);
        String reference = prefix + nextMovementNumber++;
        if (!reason.isBlank()) {
            reference += " (" + reason + ")";
        }
        inventory.recordChange(productId, change, cause, reference);
        return reference;
    }

    public synchronized void changeOrderQuantity(String orderId, String productId, int quantity) {
        Order order = requireOrder(orderId);
        if (quantity < 1) {
            throw new IllegalArgumentException("Die Menge muss mindestens 1 sein.");
        }

        int previousQuantity = order.quantityOf(productId);
        int change = previousQuantity - quantity;
        inventory.checkChange(productId, change);
        order.changeQuantity(productId, quantity);
        inventory.recordChange(productId, change, "Bestellmenge geändert", orderId);
    }

    public synchronized void cancelOrder(String orderId) {
        Order order = requireOrder(orderId);
        Map<Product, Integer> quantities = order.quantities();
        for (Map.Entry<Product, Integer> entry : quantities.entrySet()) {
            inventory.checkChange(entry.getKey().id(), entry.getValue());
        }
        orderRepo.remove(orderId);
        for (Map.Entry<Product, Integer> entry : quantities.entrySet()) {
            inventory.recordChange(entry.getKey().id(), entry.getValue(), "Bestellung storniert", orderId);
        }
    }

    private Order requireOrder(String orderId) {
        Order order = orderRepo.getById(orderId);
        if (order == null) {
            throw new IllegalArgumentException("Bestellung mit ID " + orderId + " wurde nicht gefunden.");
        }
        return order;
    }
}
