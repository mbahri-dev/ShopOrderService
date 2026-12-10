package org.example;

import java.math.BigDecimal;
import java.util.List;
import java.util.Scanner;

public class Main {
    static void main() {
        Product product1 = new Product("P1", "Tastatur", new BigDecimal("49.99"));
        Product product2 = new Product("P2", "Maus", new BigDecimal("19.99"));
        Product product3 = new Product("P3", "Monitor", new BigDecimal("189.99"));
        Product product4 = new Product("P4", "Headset", new BigDecimal("59.99"));
        Product product5 = new Product("P5", "Webcam", new BigDecimal("39.99"));
        Product product6 = new Product("P6", "USB-Kabel", new BigDecimal("8.99"));
        Product product7 = new Product("P7", "Mauspad", new BigDecimal("12.99"));
        Product product8 = new Product("P8", "USB-Stick", new BigDecimal("14.99"));
        Product product9 = new Product("P9", "Lautsprecher", new BigDecimal("69.99"));
        Product product10 = new Product("P10", "Laptop", new BigDecimal("799.00"));

        ProductRepo productRepo = new ProductRepo(List.of(
                product1, product2, product3, product4, product5,
                product6, product7, product8, product9, product10
        ));

        OrderRepo orderRepo = new OrderMapRepo();
        ShopService shopService = new ShopService(productRepo, orderRepo);
        for (Product product : productRepo.getAll()) {
            shopService.receiveStock(product.id(), 10, "Startbestand");
        }

        try (Scanner scanner = new Scanner(System.in)) {
            ShopConsole console = new ShopConsole(scanner, productRepo, orderRepo, shopService);
            console.run();
        }
    }
}
