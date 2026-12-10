package org.example;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class Inventory {
    private final Map<String, Integer> stock = new HashMap<>();
    private final List<StockMovement> movements = new ArrayList<>();

    int quantityOf(String productId) {
        return stock.getOrDefault(productId, 0);
    }

    List<StockMovement> movements() {
        return List.copyOf(movements);
    }

    void checkChange(String productId, int change) {
        int available = quantityOf(productId);
        long newStock = (long) available + change;
        if (newStock < 0) {
            throw new IllegalArgumentException("Zu wenig Bestand für " + productId
                    + ". Verfügbar sind " + available + " Stück.");
        }
        if (newStock > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Der Bestand für " + productId + " wäre zu groß.");
        }
    }

    void recordChange(String productId, int change, String cause, String reference) {
        if (change == 0) {
            return;
        }
        int newStock = quantityOf(productId) + change;
        stock.put(productId, newStock);
        movements.add(new StockMovement(LocalDateTime.now(), productId, change, newStock, cause, reference));
    }
}
