package org.example;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.commons.csv.DuplicateHeaderMode;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class ProductCsv {
    private ProductCsv() {
    }

    static List<StockedProduct> read(Path file) throws IOException {
        if (!file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".csv")) {
            throw new IllegalArgumentException("Wähle eine Datei mit der Endung .csv.");
        }

        String content = Files.readString(file);
        if (content.startsWith("\uFEFF")) {
            content = content.substring(1);
        }
        String header = content.lines().findFirst().orElse("");
        char delimiter = header.contains(";") ? ';' : ',';
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setDelimiter(delimiter)
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreHeaderCase(true)
                .setDuplicateHeaderMode(DuplicateHeaderMode.DISALLOW)
                .setTrim(true)
                .get();

        try (CSVParser parser = CSVParser.parse(content, format)) {
            List<String> columns = parser.getHeaderNames().stream()
                    .map(name -> name.toLowerCase(Locale.ROOT))
                    .toList();
            if (!columns.containsAll(List.of("ean", "name", "preis"))) {
                throw new IllegalArgumentException("Die CSV braucht die Spalten ean, name und preis.");
            }

            List<StockedProduct> products = new ArrayList<>();
            for (CSVRecord record : parser) {
                try {
                    products.add(readProduct(record));
                } catch (IllegalArgumentException exception) {
                    throw new IllegalArgumentException("CSV-Datensatz " + record.getRecordNumber()
                            + ": " + exception.getMessage(), exception);
                }
            }
            return products;
        } catch (UncheckedIOException exception) {
            throw exception.getCause();
        }
    }

    private static StockedProduct readProduct(CSVRecord record) {
        if (!record.isConsistent()) {
            throw new IllegalArgumentException("Die Anzahl der Spalten stimmt nicht mit der Kopfzeile überein.");
        }
        String ean = record.get("ean");
        if (!ean.matches("[0-9]{8}|[0-9]{13}")) {
            throw new IllegalArgumentException("Die EAN muss aus 8 oder 13 Ziffern bestehen.");
        }
        String name = record.get("name");
        if (name.isBlank() || name.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Gib einen einzeiligen Produktnamen ein.");
        }
        String price = record.get("preis");
        if (!price.matches("[0-9]+([.,][0-9]{1,2})?")) {
            throw new IllegalArgumentException("Der Preis muss ein Eurobetrag mit höchstens zwei Nachkommastellen sein.");
        }
        String stock = record.isMapped("bestand") ? record.get("bestand") : "0";
        int quantity;
        try {
            quantity = Integer.parseInt(stock);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Der Bestand muss eine ganze Zahl ab 0 sein.", exception);
        }
        if (quantity < 0) {
            throw new IllegalArgumentException("Der Bestand muss eine ganze Zahl ab 0 sein.");
        }

        return new StockedProduct(new Product(ean, name, new BigDecimal(price.replace(',', '.'))), quantity);
    }
}
