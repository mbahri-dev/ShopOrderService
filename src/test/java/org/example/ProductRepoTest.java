package org.example;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ProductRepoTest {
    private final Product keyboard = new Product("P1", "Tastatur", new BigDecimal("49.99"));
    private final Product mouse = new Product("P2", "Maus", new BigDecimal("19.99"));

    @Test
    void constructor_ShouldKeepStartingProducts_WhenSourceListIsCleared() {
        // Given
        List<Product> startingProducts = new ArrayList<>(List.of(keyboard, mouse));
        ProductRepo productRepo = new ProductRepo(startingProducts);

        // When
        startingProducts.clear();

        // Then
        assertThat(productRepo.getAll()).containsExactly(keyboard, mouse);
    }

    @Test
    void add_ShouldStoreProductById_WhenProductIsAdded() {
        // Given
        ProductRepo productRepo = new ProductRepo();

        // When
        productRepo.add(keyboard);

        // Then
        assertThat(productRepo.getById("P1")).isEqualTo(keyboard);
        assertThat(productRepo.getAll()).containsExactly(keyboard);
    }

    @Test
    void remove_ShouldRemoveOnlyMatchingProduct_WhenProductIdExists() {
        // Given
        ProductRepo productRepo = new ProductRepo(List.of(keyboard, mouse));

        // When
        productRepo.remove("P1");

        // Then
        assertThat(productRepo.getById("P1")).isNull();
        assertThat(productRepo.getAll()).containsExactly(mouse);
    }

    @Test
    void getById_ShouldReturnNull_WhenProductIdIsUnknown() {
        // Given
        ProductRepo productRepo = new ProductRepo(List.of(keyboard));

        // When
        Product result = productRepo.getById("P99");

        // Then
        assertThat(result).isNull();
    }
}
