package models;

import java.util.ArrayList;
import java.util.List;
import java.time.LocalDateTime;

/** Represents a saved customer order, including its table, items, status, and total. */
public class Order {
    private int id;
    private int tableNumber;
    private LocalDateTime createdAt;
    private List<FoodItem> items;
    private String status;
    private double total;

    public Order() {
        this.items = new ArrayList<>();
        this.status = "not ready";
        this.createdAt = LocalDateTime.now();
    }

    public Order(int tableNumber, List<FoodItem> items) {
        this();
        if (tableNumber <= 0 || items == null || items.isEmpty()) {
            throw new IllegalArgumentException("An order requires a table and at least one item");
        }
        this.tableNumber = tableNumber;
        for (FoodItem item : items) {
            if (item == null || item.getId() <= 0) {
                throw new IllegalArgumentException("Order items must be valid menu items");
            }
            FoodItem snapshot = new FoodItem(
                    item.getId(),
                    item.getName(),
                    item.getDescription(),
                    item.getPrice(),
                    item.isAvailable()
            );
            this.items.add(snapshot);
            this.total += snapshot.getPrice();
        }
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        if (id < 0) {
            throw new IllegalArgumentException("Order ID cannot be negative");
        }
        this.id = id;
    }

    public int getTableNumber() {
        return tableNumber;
    }

    public void setTableNumber(int tableNumber) {
        if (tableNumber < 0) {
            throw new IllegalArgumentException("Table number cannot be negative");
        }
        this.tableNumber = tableNumber;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        if (createdAt == null) {
            throw new IllegalArgumentException("Order creation time cannot be null");
        }
        this.createdAt = createdAt;
    }
    
    public void addItem(FoodItem item) {
        items.add(item);
    }

    public List<FoodItem> getItems() {
        return items;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        if (status == null || status.trim().isEmpty()
                || status.contains("|") || status.contains("\n") || status.contains("\r")) {
            throw new IllegalArgumentException("Order status cannot be empty or contain file delimiters");
        }
        this.status = status;
    }

    public double getTotal() {
        return total;
    }

    public void setTotal(double total) {
        if (!Double.isFinite(total) || total < 0) {
            throw new IllegalArgumentException("Order total must be a non-negative number");
        }
        this.total = total;
    }
}