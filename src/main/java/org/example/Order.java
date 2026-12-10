package org.example;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

public class Order {
    private final String id;
    private final Map<Product, Integer> quantities;

    public Order(String id, Map<Product, Integer> quantities) {
        this.id = id;
        this.quantities = new HashMap<>(quantities);
    }

    public String id() {
        return id;
    }

    public Map<Product, Integer> quantities() {
        return Map.copyOf(quantities);
    }

    public BigDecimal totalPrice() {
        BigDecimal total = BigDecimal.ZERO;

        for (Map.Entry<Product, Integer> entry : quantities.entrySet()) {
            BigDecimal price = entry.getKey().price();
            BigDecimal quantity = BigDecimal.valueOf(entry.getValue());
            total = total.add(price.multiply(quantity));
        }

        return total;
    }

    int quantityOf(String productId) {
        return quantities.get(findProduct(productId));
    }

    void changeQuantity(String productId, int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Die Menge muss mindestens 1 sein.");
        }
        quantities.put(findProduct(productId), quantity);
    }

    private Product findProduct(String productId) {
        for (Product product : quantities.keySet()) {
            if (product.id().equals(productId)) {
                return product;
            }
        }

        throw new IllegalArgumentException(
                "Produkt mit ID " + productId + " ist nicht in der Bestellung."
        );
    }
}
