package org.example;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

class ProductCsvTest {
    @TempDir
    Path directory;

    @Test
    void read_ShouldKeepLeadingZerosAndReadStock_WhenSemicolonCsvHasBom() throws IOException {
        // Given
        Path file = Files.writeString(directory.resolve("produkte.csv"),
                "\uFEFFEAN;Name;Preis;Bestand\n00123456;\"Aufsteller; groß\";12,50;4\n");

        // When
        List<StockedProduct> products = ProductCsv.read(file);

        // Then
        Product expected = new Product("00123456", "Aufsteller; groß", new BigDecimal("12.50"));
        assertThat(products).containsExactly(new StockedProduct(expected, 4));
    }

    @Test
    void read_ShouldDefaultToZeroStock_WhenStockColumnIsMissing() throws IOException {
        // Given
        Path file = Files.writeString(directory.resolve("produkte.csv"),
                "name,ean,preis\n\"Kabel, kurz\",2000000000015,9.99\n");

        // When
        List<StockedProduct> products = ProductCsv.read(file);

        // Then
        Product expected = new Product("2000000000015", "Kabel, kurz", new BigDecimal("9.99"));
        assertThat(products).containsExactly(new StockedProduct(expected, 0));
    }

    @Test
    void read_ShouldRejectFile_WhenStockIsNegative() throws IOException {
        // Given
        Path file = Files.writeString(directory.resolve("produkte.csv"),
                "ean;name;preis;bestand\n2000000000015;Kabel;9,99;-1\n");

        // When
        Throwable failure = catchThrowable(() -> ProductCsv.read(file));

        // Then
        assertThat(failure).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Bestand");
    }
}
