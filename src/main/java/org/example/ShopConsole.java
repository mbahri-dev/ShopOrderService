package org.example;

import java.awt.FileDialog;
import java.awt.Frame;
import java.awt.HeadlessException;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class ShopConsole {
    private static final String RESET = "\u001B[0m";
    private static final String HEADING = "\u001B[1;36m";
    private static final String SUCCESS = "\u001B[32m";
    private static final String PROMPT = "\u001B[33m";
    private static final String ERROR = "\u001B[31m";
    private static final DateTimeFormatter STOCK_LOG_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");

    private final Scanner scanner;
    private final ProductRepo productRepo;
    private final OrderRepo orderRepo;
    private final ShopService shopService;
    private final NumberFormat euroFormat = NumberFormat.getCurrencyInstance(Locale.GERMANY);

    public ShopConsole(Scanner scanner, ProductRepo productRepo, OrderRepo orderRepo, ShopService shopService) {
        this.scanner = scanner;
        this.productRepo = productRepo;
        this.orderRepo = orderRepo;
        this.shopService = shopService;
    }

    public void run() {
        try {
            while (true) {
                showMenu();

                switch (readLine("Auswahl > ")) {
                    case "1" -> showProducts();
                    case "2" -> findProduct();
                    case "3" -> addProduct();
                    case "4" -> removeProduct();
                    case "5" -> placeOrder();
                    case "6" -> showOrders();
                    case "7" -> findOrder();
                    case "8" -> changeOrderQuantity();
                    case "9" -> removeOrder();
                    case "10" -> importProducts();
                    case "11" -> recordStockMovement(true);
                    case "12" -> recordStockMovement(false);
                    case "13" -> showStockLog();
                    case "0" -> {
                        System.out.println("Programm beendet.");
                        return;
                    }
                    default -> printColored(ERROR, "Ungültige Auswahl. Gib eine Zahl von 0 bis 13 ein.");
                }
            }
        } catch (NoSuchElementException endOfInput) {
            System.out.println();
        }
    }

    private void showMenu() {
        System.out.println();
        printColored(HEADING, "ShopOrderService");
        printColored(HEADING, "Produkte");
        System.out.print("""
                  1  Alle Produkte anzeigen
                  2  Produkt suchen
                  3  Produkt hinzufügen
                  4  Produkt entfernen
                 10  CSV-Datei öffnen / hinzufügen

                """);
        printColored(HEADING, "Bestellungen");
        System.out.print("""
                  5  Bestellung aufgeben
                  6  Alle Bestellungen anzeigen
                  7  Bestellung suchen
                  8  Bestellmenge ändern
                  9  Bestellung entfernen

                """);
        printColored(HEADING, "Lager");
        System.out.print("""
                 11  Wareneingang buchen
                 12  Warenausgang buchen
                 13  Lagerprotokoll anzeigen

                  0  Beenden
                """);
    }

    private void showProducts() {
        List<Product> products = productRepo.getAll();
        if (products.isEmpty()) {
            System.out.println("Im Katalog sind keine Produkte.");
            return;
        }

        printColored(HEADING, "%-14s %-24s %12s %10s".formatted("ID / EAN", "Produkt", "Preis", "Bestand"));
        for (Product product : products) {
            printProduct(product);
        }
    }

    private void printProduct(Product product) {
        System.out.printf("%-14s %-24s %12s %10d%n",
                product.id(), product.name(), euroFormat.format(product.price()), shopService.stockOf(product.id()));
    }

    private void findProduct() {
        Product product = readProduct();
        if (product != null) {
            printProduct(product);
        }
    }

    private void addProduct() {
        String id = readId("Neue Produkt-ID > ");
        if (id.isEmpty()) {
            printColored(ERROR, "Gib eine Produkt-ID ein.");
            return;
        }
        if (productRepo.getById(id) != null) {
            printColored(ERROR, "Die Produkt-ID " + id + " ist bereits vergeben.");
            return;
        }

        String name = readLine("Produktname > ");
        if (name.isEmpty()) {
            printColored(ERROR, "Gib einen Produktnamen ein.");
            return;
        }

        BigDecimal price = readPrice();
        productRepo.add(new Product(id, name, price));
        printColored(SUCCESS, "Produkt " + id + " hinzugefügt.");
    }

    private void removeProduct() {
        Product product = readProduct();
        if (product != null) {
            productRepo.remove(product.id());
            printColored(SUCCESS, "Produkt " + product.id() + " entfernt.");
        }
    }

    private Product readProduct() {
        String id = readId("Produkt-ID > ");
        Product product = productRepo.getById(id);
        if (product == null) {
            printColored(ERROR, "Produkt mit ID " + id + " wurde nicht gefunden.");
        }
        return product;
    }

    private void placeOrder() {
        if (productRepo.getAll().isEmpty()) {
            printColored(ERROR, "Füge zuerst ein Produkt zum Katalog hinzu.");
            return;
        }

        showProducts();
        Map<String, Integer> quantities = new LinkedHashMap<>();
        while (true) {
            String id = readId("Produkt-ID eingeben oder mit Enter abschließen > ");
            if (id.isEmpty()) {
                break;
            }
            if (productRepo.getById(id) == null) {
                printColored(ERROR, "Produkt mit ID " + id + " wurde nicht gefunden.");
                continue;
            }

            int quantity = readQuantity();
            int available = shopService.stockOf(id);
            if (quantity > available) {
                printColored(ERROR, "Zu wenig Bestand für " + id + ". Verfügbar sind " + available + " Stück.");
                continue;
            }
            quantities.put(id, quantity);
            System.out.println(id + " auf " + quantity + " Stück gesetzt.");
        }

        if (quantities.isEmpty()) {
            System.out.println("Bestellung abgebrochen.");
            return;
        }

        Order order = shopService.addOrder(quantities);
        if (order != null) {
            printColored(SUCCESS, "Bestellung " + order.id() + " gespeichert.");
            printOrder(order);
        }
    }

    private void showOrders() {
        List<Order> orders = orderRepo.getAll();
        if (orders.isEmpty()) {
            System.out.println("Es sind keine Bestellungen gespeichert.");
            return;
        }

        for (Order order : orders) {
            printOrder(order);
        }
    }

    private void findOrder() {
        Order order = readOrder();
        if (order != null) {
            printOrder(order);
        }
    }

    private void changeOrderQuantity() {
        Order order = readOrder();
        if (order == null) {
            return;
        }

        printOrder(order);
        String productId = readId("Produkt-ID > ");
        int quantity = readQuantity();
        try {
            shopService.changeOrderQuantity(order.id(), productId, quantity);
            printColored(SUCCESS, "Menge geändert.");
            printOrder(order);
        } catch (IllegalArgumentException exception) {
            printColored(ERROR, exception.getMessage());
        }
    }

    private void removeOrder() {
        Order order = readOrder();
        if (order == null) {
            return;
        }
        try {
            shopService.cancelOrder(order.id());
            printColored(SUCCESS, "Bestellung " + order.id() + " storniert. Die Ware ist wieder verfügbar.");
        } catch (IllegalArgumentException exception) {
            printColored(ERROR, exception.getMessage());
        }
    }

    private void importProducts() {
        try {
            Path file = chooseCsvFile();
            if (file == null) {
                System.out.println("Dateiauswahl abgebrochen.");
                return;
            }
            List<StockedProduct> products = ProductCsv.read(file);
            shopService.addProducts(products, file.getFileName().toString());
            printColored(SUCCESS, products.size() + " Produkte aus " + file.getFileName() + " hinzugefügt.");
        } catch (HeadlessException exception) {
            printColored(ERROR, "Die Dateiauswahl braucht eine grafische Windows-Sitzung.");
        } catch (IOException | IllegalArgumentException exception) {
            printColored(ERROR, "CSV-Import fehlgeschlagen. " + exception.getMessage());
        }
    }

    private Path chooseCsvFile() {
        FileDialog dialog = new FileDialog((Frame) null, "CSV-Datei öffnen", FileDialog.LOAD);
        try {
            dialog.setDirectory(System.getProperty("user.dir"));
            dialog.setFile("*.csv");
            dialog.setVisible(true);
            File[] files = dialog.getFiles();
            return files.length == 0 ? null : files[0].toPath();
        } finally {
            dialog.dispose();
        }
    }

    private void recordStockMovement(boolean inbound) {
        Product product = readProduct();
        if (product == null) {
            return;
        }
        int quantity = readQuantity();
        String reason = readLine("Grund oder Beleg (optional) > ");

        try {
            String reference = inbound
                    ? shopService.receiveStock(product.id(), quantity, reason)
                    : shopService.sendStock(product.id(), quantity, reason);
            printColored(SUCCESS, "Beleg " + reference + " gebucht. Bestand: "
                    + shopService.stockOf(product.id()) + " Stück.");
        } catch (IllegalArgumentException exception) {
            printColored(ERROR, exception.getMessage());
        }
    }

    private void showStockLog() {
        List<StockMovement> movements = shopService.stockLog();
        if (movements.isEmpty()) {
            System.out.println("Es sind keine Lagerbewegungen gespeichert.");
            return;
        }
        printColored(HEADING, "Zeit                  ID / EAN       Änderung  Bestand  Vorgang / Beleg");
        for (StockMovement movement : movements) {
            System.out.printf("%-21s %-14s %+8d %8d  %s / %s%n",
                    STOCK_LOG_TIME.format(movement.time()), movement.productId(), movement.change(),
                    movement.stockAfter(), movement.cause(), movement.reference());
        }
    }

    private Order readOrder() {
        String id = readId("Bestell-ID > ");
        Order order = orderRepo.getById(id);
        if (order == null) {
            printColored(ERROR, "Bestellung mit ID " + id + " wurde nicht gefunden.");
        }
        return order;
    }

    private void printOrder(Order order) {
        printColored(HEADING, "Bestellung " + order.id());
        for (Map.Entry<Product, Integer> entry : order.quantities().entrySet()) {
            Product product = entry.getKey();
            System.out.printf("  %d x %s (%s) zu je %s%n",
                    entry.getValue(), product.name(), product.id(), euroFormat.format(product.price()));
        }
        printColored(HEADING, "  Gesamtsumme " + euroFormat.format(order.totalPrice()));
    }

    private BigDecimal readPrice() {
        while (true) {
            String price = readLine("Preis in Euro (z. B. 19,99) > ");
            if (price.matches("[0-9]+([.,][0-9]{1,2})?")) {
                return new BigDecimal(price.replace(',', '.'));
            }
            printColored(ERROR, "Gib einen Eurobetrag mit höchstens zwei Nachkommastellen ein.");
        }
    }

    private int readQuantity() {
        while (true) {
            String input = readLine("Menge > ");
            try {
                int quantity = Integer.parseInt(input);
                if (quantity > 0) {
                    return quantity;
                }
            } catch (NumberFormatException exception) {
                // Die Eingabe wird bei einer ungültigen Zahl erneut abgefragt.
            }
            printColored(ERROR, "Gib eine ganze Menge ab 1 ein.");
        }
    }

    private String readId(String prompt) {
        return readLine(prompt).toUpperCase(Locale.ROOT);
    }

    private String readLine(String prompt) {
        System.out.print(PROMPT + prompt + RESET);
        System.out.flush();
        return scanner.nextLine().trim();
    }

    private static void printColored(String color, String text) {
        System.out.println(color + text + RESET);
    }
}
