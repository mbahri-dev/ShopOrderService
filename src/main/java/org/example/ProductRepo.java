package org.example;

import java.util.ArrayList;
import java.util.List;

public class ProductRepo {
    private final List<Product> products;

    public ProductRepo() {
        this(List.of());
    }

    public ProductRepo(List<Product> products) {
        this.products = new ArrayList<>(products);
    }

    public void add(Product product) {
        products.add(product);
    }

    public void remove(String id) {
        products.removeIf(product -> product.id().equals(id));
    }

    public Product getById(String id) {
        for (Product product : products) {
            if (product.id().equals(id)) {
                return product;
            }
        }

        return null;
    }

    public List<Product> getAll() {
        return List.copyOf(products);
    }
}