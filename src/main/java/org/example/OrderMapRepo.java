package org.example;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class OrderMapRepo implements OrderRepo {
    private final Map<String, Order> orders = new HashMap<>();

    @Override
    public void add(Order order) {
        orders.put(order.id(), order);
    }

    @Override
    public void remove(String id) {
        orders.remove(id);
    }

    @Override
    public Order getById(String id) {
        return orders.get(id);
    }

    @Override
    public List<Order> getAll() {
        return List.copyOf(orders.values());
    }
}