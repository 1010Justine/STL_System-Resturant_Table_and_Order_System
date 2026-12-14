package services;

import models.FoodItem;
import models.Order;
import models.Staff;
import models.Table;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Reads and writes the application's menu, orders, tables, accounts, and manager credential files. */
public class FileService {
    private static final Path MENU_FILE = Paths.get("data", "menu.txt");
    private static final Path ORDERS_FILE = Paths.get("data", "orders.txt");
    private static final Path PAID_LOGS_FILE = Paths.get("data", "paid_logs.txt");
    private static final Path TABLES_FILE = Paths.get("data", "tables.txt");
    private static final Path ACCOUNTS_FILE = Paths.get("data", "accounts.txt");
    private static final Path MANAGER_FILE = Paths.get("data", "manager.txt");
    private static final int MIN_PASSWORD_LENGTH = 8;
    private final ArrayList<FoodItem> items = new ArrayList<>();

    public FileService() {
        loadMenu();
    }

    public void add(FoodItem item) {
        if (item == null) {
            throw new IllegalArgumentException("Menu item cannot be null");
        }
        int previousId = item.getId();
        item.setId(nextId());
        items.add(item);
        try {
            saveMenu();
        } catch (RuntimeException e) {
            items.remove(items.size() - 1);
            item.setId(previousId);
            throw e;
        }
    }

    public boolean delete(int id) {
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).getId() == id) {
                FoodItem removed = items.remove(i);
                try {
                    saveMenu();
                } catch (RuntimeException e) {
                    items.add(i, removed);
                    throw e;
                }
                return true;
            }
        }
        return false;
    }

    public boolean update(FoodItem updated) {
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).getId() == updated.getId()) {
                FoodItem previous = items.get(i);
                items.set(i, updated);
                try {
                    saveMenu();
                } catch (RuntimeException e) {
                    items.set(i, previous);
                    throw e;
                }
                return true;
            }
        }
        return false;
    }

    public FoodItem findById(int id) {
        for (FoodItem item : items) {
            if (item.getId() == id) {
                return item;
            }
        }
        return null;
    }

    public List<FoodItem> getAll() {
        return new ArrayList<>(items);
    }

    public int nextId() {
        int biggestId = 0;
        for (FoodItem item : items) {
            biggestId = Math.max(biggestId, item.getId());
        }
        return biggestId + 1;
    }

    public List<Table> loadTables() {
        List<Table> tables = new ArrayList<>();
        Set<Integer> tableNumbers = new HashSet<>();
        if (!Files.exists(TABLES_FILE)) {
            throw new IllegalStateException("Tables file does not exist: " + TABLES_FILE);
        }

        try {
            for (String line : Files.readAllLines(TABLES_FILE, StandardCharsets.UTF_8)) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }

                String[] parts = line.split("\\|", -1);
                if (parts.length != 2 && parts.length != 3) {
                    throw new IllegalArgumentException("Invalid table line: " + line);
                }

                try {
                    int number = Integer.parseInt(parts[0].trim());
                    int capacity = Integer.parseInt(parts[1].trim());
                    if (number <= 0 || capacity <= 0 || !tableNumbers.add(number)) {
                        throw new IllegalArgumentException("Invalid or duplicate table: " + line);
                    }
                    Table table = new Table(number, capacity);
                    if (parts.length == 3) {
                        if (!parts[2].equalsIgnoreCase("true")
                                && !parts[2].equalsIgnoreCase("false")) {
                            throw new IllegalArgumentException("Invalid table status: " + line);
                        }
                        table.setOccupied(Boolean.parseBoolean(parts[2]));
                    }
                    tables.add(table);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Invalid table line: " + line, e);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not read the tables file: " + TABLES_FILE, e);
        }
        return tables;
    }

    public boolean setTableOccupied(int tableNumber, boolean occupied) {
        List<Table> tables = loadTables();
        Table selected = null;
        for (Table table : tables) {
            if (table.getTableNumber() == tableNumber) {
                selected = table;
                break;
            }
        }
        if (selected == null) {
            throw new IllegalArgumentException("Table was not found: " + tableNumber);
        }
        if (selected.isOccupied() == occupied) {
            return false;
        }

        selected.setOccupied(occupied);
        try {
            saveTables(tables);
        } catch (RuntimeException e) {
            selected.setOccupied(!occupied);
            throw e;
        }
        return true;
    }

    public void saveTables(List<Table> tables) {
        if (tables == null) {
            throw new IllegalArgumentException("Tables cannot be null");
        }

        List<String> lines = new ArrayList<>();
        lines.add("# table-number|capacity|occupied");
        Set<Integer> tableNumbers = new HashSet<>();
        for (Table table : tables) {
            if (table.getTableNumber() <= 0 || table.getCapacity() <= 0
                    || !tableNumbers.add(table.getTableNumber())) {
                throw new IllegalArgumentException("Invalid or duplicate table");
            }
            lines.add(table.getTableNumber() + "|" + table.getCapacity()
                    + "|" + table.isOccupied());
        }
        writeLines(TABLES_FILE, lines, "Could not save the tables file");
    }

    public List<Staff> loadAccounts() {
        List<Staff> accounts = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        Set<String> usernames = new HashSet<>();
        if (!Files.exists(ACCOUNTS_FILE)) {
            return accounts;
        }

        try {
            for (String line : Files.readAllLines(ACCOUNTS_FILE, StandardCharsets.UTF_8)) {
                int recordNumber = accounts.size() + 1;
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }

                String[] parts = line.split("\\|", -1);
                if (parts.length != 4) {
                    throw new IllegalArgumentException(
                            "Invalid account record " + recordNumber
                    );
                }
                for (String part : parts) {
                    if (part.trim().isEmpty()) {
                        throw new IllegalArgumentException(
                                "Invalid account record " + recordNumber
                        );
                    }
                }
                if (!ids.add(parts[0])) {
                    throw new IllegalArgumentException(
                            "Duplicate staff ID at account record " + recordNumber
                    );
                }
                if (!usernames.add(parts[2])) {
                    throw new IllegalArgumentException(
                            "Duplicate username at account record " + recordNumber
                    );
                }
                accounts.add(new Staff(parts[1], parts[0], parts[2], parts[3]));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not read the accounts file: " + ACCOUNTS_FILE, e);
        }
        return accounts;
    }

    public void saveAccounts(List<Staff> accounts) {
        if (accounts == null) {
            throw new IllegalArgumentException("Accounts cannot be null");
        }

        List<String> lines = new ArrayList<>();
        lines.add("# id|name|username|password");
        Set<String> ids = new HashSet<>();
        Set<String> usernames = new HashSet<>();
        for (Staff staff : accounts) {
            if (staff == null) {
                throw new IllegalArgumentException("Staff accounts cannot contain null entries");
            }
            validateAccountField(staff.getId());
            validateAccountField(staff.getName());
            validateAccountField(staff.getUsername());
            validateAccountField(staff.getPassword());
            if (!ids.add(staff.getId())) {
                throw new IllegalArgumentException("Staff IDs must be unique");
            }
            if (!usernames.add(staff.getUsername())) {
                throw new IllegalArgumentException("Staff usernames must be unique");
            }
            lines.add(staff.getId() + "|" + staff.getName() + "|"
                    + staff.getUsername() + "|" + staff.getPassword());
        }
        writeLines(ACCOUNTS_FILE, lines, "Could not save the accounts file");
    }

    public List<Order> loadOrders() {
        if (!Files.exists(ORDERS_FILE)) {
            return new ArrayList<>();
        }

        Set<Integer> ids = new HashSet<>();
        Map<Integer, Order> loadedOrders = new LinkedHashMap<>();
        try {
            for (String line : Files.readAllLines(ORDERS_FILE, StandardCharsets.UTF_8)) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                if (line.startsWith("ORDER|")) {
                    Order order = parseOrder(line);
                    if (!ids.add(order.getId())) {
                        throw new IllegalArgumentException("Duplicate order ID: " + order.getId());
                    }
                    loadedOrders.put(order.getId(), order);
                } else if (line.startsWith("ITEM|")) {
                    parseOrderItem(line, loadedOrders);
                } else {
                    throw new IllegalArgumentException("Invalid orders file record: " + line);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not read the orders file: " + ORDERS_FILE, e);
        }

        List<Order> orders = new ArrayList<>(loadedOrders.values());
        for (Order order : orders) {
            validateOrder(order);
        }
        return orders;
    }

    public void saveOrders(List<Order> orders) {
        if (orders == null) {
            throw new IllegalArgumentException("Orders cannot be null");
        }

        List<String> lines = new ArrayList<>();
        lines.add("# ORDER|id|table|created-at|status|total");
        lines.add("# ITEM|order-id|food-id|name|description|price|available");
        Set<Integer> ids = new HashSet<>();
        for (Order order : orders) {
            validateOrder(order);
            if (!ids.add(order.getId())) {
                throw new IllegalArgumentException("Duplicate order ID: " + order.getId());
            }
            lines.add("ORDER|" + order.getId()
                    + "|" + order.getTableNumber()
                    + "|" + order.getCreatedAt()
                    + "|" + order.getStatus()
                    + "|" + order.getTotal());
            for (FoodItem item : order.getItems()) {
                lines.add("ITEM|" + order.getId() + "|" + item.toLine());
            }
        }
        writeLines(ORDERS_FILE, lines, "Could not save the orders file");
    }

    /** Loads saved paid-order records. Fields: order ID, paid-at, table, items, total, method, receipt. */
    public List<String[]> loadPaidLogs() {
        List<String[]> records = new ArrayList<>();
        if (!Files.exists(PAID_LOGS_FILE)) {
            return records;
        }

        try {
            int recordNumber = 0;
            for (String line : Files.readAllLines(PAID_LOGS_FILE, StandardCharsets.UTF_8)) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                recordNumber++;
                String[] parts = line.split("\\|", -1);
                if (parts.length != 8 || !"PAID".equals(parts[0])) {
                    throw new IllegalArgumentException("Invalid paid log record " + recordNumber);
                }
                try {
                    int orderId = Integer.parseInt(parts[1]);
                    LocalDateTime paidAt = LocalDateTime.parse(parts[2]);
                    int tableNumber = Integer.parseInt(parts[3]);
                    double total = Double.parseDouble(parts[5]);
                    if (orderId <= 0 || tableNumber <= 0 || !Double.isFinite(total) || total < 0) {
                        throw new IllegalArgumentException("Invalid paid log values");
                    }
                    String items = new String(Base64.getDecoder().decode(parts[4]), StandardCharsets.UTF_8);
                    String method = new String(Base64.getDecoder().decode(parts[6]), StandardCharsets.UTF_8);
                    String receipt = new String(Base64.getDecoder().decode(parts[7]), StandardCharsets.UTF_8);
                    records.add(new String[]{
                        String.valueOf(orderId), paidAt.toString(), String.valueOf(tableNumber),
                        items, String.valueOf(total), method, receipt
                    });
                } catch (RuntimeException e) {
                    throw new IllegalArgumentException("Invalid paid log record " + recordNumber, e);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not read the paid logs file: " + PAID_LOGS_FILE, e);
        }
        return records;
    }

    /** Saves one paid order and its complete receipt to the paid logs file. */
    public void addPaidLog(int orderId, String paidAt, int tableNumber, String items,
            double total, String paymentMethod, String receipt) {
        if (orderId <= 0 || tableNumber <= 0 || paidAt == null || items == null
                || paymentMethod == null || paymentMethod.trim().isEmpty()
                || receipt == null || !Double.isFinite(total) || total < 0) {
            throw new IllegalArgumentException("Paid order information is incomplete or invalid");
        }
        LocalDateTime.parse(paidAt);
        for (String[] record : loadPaidLogs()) {
            if (Integer.parseInt(record[0]) == orderId && record[1].equals(paidAt)) {
                throw new IllegalArgumentException("This payment is already recorded");
            }
        }

        List<String> lines = new ArrayList<>();
        if (Files.exists(PAID_LOGS_FILE)) {
            try {
                lines.addAll(Files.readAllLines(PAID_LOGS_FILE, StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new IllegalStateException("Could not read the paid logs file: " + PAID_LOGS_FILE, e);
            }
        }
        if (lines.isEmpty()) {
            lines.add("# PAID|order-id|paid-at|table|items-base64|total|method-base64|receipt-base64");
        }

        Base64.Encoder encoder = Base64.getEncoder();
        lines.add("PAID|" + orderId
                + "|" + paidAt
                + "|" + tableNumber
                + "|" + encoder.encodeToString(items.getBytes(StandardCharsets.UTF_8))
                + "|" + total
                + "|" + encoder.encodeToString(paymentMethod.getBytes(StandardCharsets.UTF_8))
                + "|" + encoder.encodeToString(receipt.getBytes(StandardCharsets.UTF_8)));
        writeLines(PAID_LOGS_FILE, lines, "Could not save the paid logs file");
    }

    /** Removes a just-added paid log if closing the matching order fails. */
    public boolean removePaidLog(int orderId, String paidAt) {
        if (!Files.exists(PAID_LOGS_FILE)) {
            return false;
        }

        try {
            List<String> lines = Files.readAllLines(PAID_LOGS_FILE, StandardCharsets.UTF_8);
            boolean removed = lines.removeIf(line -> {
                if (!line.startsWith("PAID|")) {
                    return false;
                }
                String[] parts = line.split("\\|", -1);
                return parts.length == 8
                        && parts[1].equals(String.valueOf(orderId))
                        && parts[2].equals(paidAt);
            });
            if (removed) {
                writeLines(PAID_LOGS_FILE, lines,
                        "Could not update the paid logs file during rollback");
            }
            return removed;
        } catch (IOException e) {
            throw new IllegalStateException("Could not update the paid logs file: " + PAID_LOGS_FILE, e);
        }
    }

    public boolean hasManagerPassword() {
        return Files.exists(MANAGER_FILE);
    }

    public void saveManagerPassword(char[] password) {
        validateManagerPassword(password);
        List<String> lines = new ArrayList<>();
        lines.add("# PASSWORD|manager password in plain text");
        lines.add("PASSWORD|" + new String(password));
        writeLines(MANAGER_FILE, lines, "Could not save the manager password");
    }

    public boolean verifyManagerPassword(char[] password) {
        validateManagerPassword(password);
        if (!Files.exists(MANAGER_FILE)) {
            return false;
        }

        List<String> records = new ArrayList<>();
        try {
            for (String line : Files.readAllLines(MANAGER_FILE, StandardCharsets.UTF_8)) {
                if (!line.trim().isEmpty() && !line.startsWith("#")) {
                    records.add(line);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not read the manager password file", e);
        }
        if (records.size() != 1) {
            throw new IllegalArgumentException("Invalid manager password file");
        }

        if (!records.get(0).startsWith("PASSWORD|")) {
            throw new IllegalArgumentException("Invalid manager password file");
        }
        return records.get(0).substring("PASSWORD|".length()).equals(new String(password));
    }

    private void loadMenu() {
        items.clear();
        if (!Files.exists(MENU_FILE)) {
            return;
        }
        try {
            for (String line : Files.readAllLines(MENU_FILE, StandardCharsets.UTF_8)) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                FoodItem item = FoodItem.fromLine(line);
                if (findById(item.getId()) != null) {
                    throw new IllegalArgumentException("Duplicate menu item ID: " + item.getId());
                }
                items.add(item);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not read the menu file: " + MENU_FILE, e);
        }
    }

    private void saveMenu() {
        List<String> lines = new ArrayList<>();
        lines.add("# id|name|description|price|available");
        for (FoodItem item : items) {
            validateDelimitedText(item.getName());
            validateDelimitedText(item.getDescription());
            lines.add(item.toLine());
        }
        writeLines(MENU_FILE, lines, "Could not save the menu file");
    }

    private Order parseOrder(String line) {
        String[] parts = line.split("\\|", -1);
        if (parts.length != 6) {
            throw new IllegalArgumentException("Invalid order record: " + line);
        }
        try {
            Order order = new Order();
            order.setId(Integer.parseInt(parts[1]));
            order.setTableNumber(Integer.parseInt(parts[2]));
            order.setCreatedAt(LocalDateTime.parse(parts[3]));
            order.setStatus(parts[4]);
            order.setTotal(Double.parseDouble(parts[5]));
            return order;
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Invalid order record: " + line, e);
        }
    }

    private void parseOrderItem(String line, Map<Integer, Order> orders) {
        String[] parts = line.split("\\|", -1);
        if (parts.length != 7) {
            throw new IllegalArgumentException("Invalid order item record: " + line);
        }
        try {
            int orderId = Integer.parseInt(parts[1]);
            Order order = orders.get(orderId);
            if (order == null) {
                throw new IllegalArgumentException("Order item refers to a missing order");
            }
            order.addItem(FoodItem.fromLine(
                    parts[2] + "|" + parts[3] + "|" + parts[4] + "|"
                    + parts[5] + "|" + parts[6]
            ));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Invalid order item record: " + line, e);
        }
    }

    private void validateOrder(Order order) {
        if (order == null || order.getId() <= 0 || order.getTableNumber() <= 0
                || order.getCreatedAt() == null || order.getStatus() == null
                || order.getStatus().trim().isEmpty() || order.getStatus().contains("|")
                || order.getStatus().contains("\n") || order.getStatus().contains("\r")
                || order.getItems().isEmpty() || !Double.isFinite(order.getTotal())
                || order.getTotal() < 0) {
            throw new IllegalArgumentException("Order is incomplete or invalid");
        }
        for (FoodItem item : order.getItems()) {
            if (item == null || item.getId() <= 0) {
                throw new IllegalArgumentException("Order contains an invalid menu item");
            }
            validateDelimitedText(item.getName());
            validateDelimitedText(item.getDescription());
        }
    }

    private void validateAccountField(String value) {
        validateDelimitedText(value);
        if (value.trim().isEmpty()) {
            throw new IllegalArgumentException("Account fields cannot be empty");
        }
    }

    private void validateDelimitedText(String value) {
        if (value == null || value.contains("|") || value.contains("\n") || value.contains("\r")) {
            throw new IllegalArgumentException("File fields cannot contain delimiters or line breaks");
        }
    }

    private void validateManagerPassword(char[] password) {
        if (password == null || password.length < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(
                    "Manager password must contain at least " + MIN_PASSWORD_LENGTH + " characters"
            );
        }
        for (char character : password) {
            if (character == '|' || character == '\n' || character == '\r') {
                throw new IllegalArgumentException("Manager password cannot contain file delimiters");
            }
        }
        for (char character : password) {
            if (!Character.isWhitespace(character)) {
                return;
            }
        }
        throw new IllegalArgumentException("Manager password cannot contain only whitespace");
    }

    private void writeLines(Path file, List<String> lines, String errorMessage) {
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(errorMessage + ": " + file, e);
        }
    }
}
