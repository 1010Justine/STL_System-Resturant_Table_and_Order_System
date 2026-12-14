package services;

import interfaces.Manageable;
import models.FoodItem;
import models.Order;

import java.util.ArrayList;
import java.util.List;

/** Applies order operations and delegates all order-file access to FileService. */
public class OrderService implements Manageable {
    private final FileService fileService;
    private final List<Order> orders;

    public OrderService() {
        fileService = new FileService();
        orders = new ArrayList<>(fileService.loadOrders());
    }

    public Order createOrder(int tableNumber, List<FoodItem> items) {
        Order order = new Order(tableNumber, items);
        addRecord(order);
        return order;
    }

    @Override
    public void addRecord(Object obj) {
        if (!(obj instanceof Order)) {
            throw new IllegalArgumentException("Only Order records can be saved");
        }

        Order order = (Order) obj;
        validate(order);
        int previousId = order.getId();
        if (previousId <= 0) {
            order.setId(nextId());
        } else if (findById(previousId) != null) {
            throw new IllegalArgumentException("Duplicate order ID: " + previousId);
        }

        orders.add(order);
        try {
            fileService.saveOrders(orders);
        } catch (RuntimeException e) {
            orders.remove(order);
            order.setId(previousId);
            throw e;
        }
    }

    public boolean deleteOrder(int id) {
        Order order = findById(id);
        if (order == null) {
            return false;
        }

        int index = orders.indexOf(order);
        orders.remove(index);
        try {
            fileService.saveOrders(orders);
        } catch (RuntimeException e) {
            orders.add(index, order);
            throw e;
        }
        return true;
    }

    @Override
    public void viewRecords() {
        for (Order order : orders) {
            System.out.println("Order #" + order.getId()
                    + " | Table " + order.getTableNumber()
                    + " | " + order.getStatus()
                    + " | Total: " + order.getTotal());
        }
    }

    @Override
    public void updateRecord(Object obj) {
        if (!(obj instanceof Order)) {
            throw new IllegalArgumentException("Only Order records can be updated");
        }

        Order updated = (Order) obj;
        Order existing = findById(updated.getId());
        if (existing == null) {
            throw new IllegalArgumentException("Order was not found");
        }

        String previousStatus = existing.getStatus();
        existing.setStatus(updated.getStatus());
        try {
            fileService.saveOrders(orders);
        } catch (RuntimeException e) {
            existing.setStatus(previousStatus);
            throw e;
        }
    }

    public List<Order> getOrders() {
        return new ArrayList<>(orders);
    }

    private Order findById(int id) {
        for (Order order : orders) {
            if (order.getId() == id) {
                return order;
            }
        }
        return null;
    }

    private int nextId() {
        int biggestId = 0;
        for (Order order : orders) {
            biggestId = Math.max(biggestId, order.getId());
        }
        return biggestId + 1;
    }

    private void validate(Order order) {
        if (order.getTableNumber() <= 0 || order.getCreatedAt() == null
                || order.getStatus() == null || order.getStatus().trim().isEmpty()
                || order.getItems().isEmpty() || !Double.isFinite(order.getTotal())
                || order.getTotal() < 0) {
            throw new IllegalArgumentException("Order is incomplete or invalid");
        }
        for (FoodItem item : order.getItems()) {
            if (item == null || item.getId() <= 0) {
                throw new IllegalArgumentException("Order contains an invalid menu item");
            }
        }
    }
}
