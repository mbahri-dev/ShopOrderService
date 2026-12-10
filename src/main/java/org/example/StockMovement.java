package org.example;

import java.time.LocalDateTime;

public record StockMovement(LocalDateTime time, String productId, int change, int stockAfter,
                            String cause, String reference) {
}
