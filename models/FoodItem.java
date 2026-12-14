package models;
/** Stores the menu details and availability of one food item. */
public class FoodItem {
    private int id;
    private String name;
    private String description;
    private double price;
    private boolean available;

    public FoodItem(String name, String description, double price, boolean available) {
        this(0, name, description, price, available);
    }

    public FoodItem(int id, String name, String description, double price, boolean available) {
        if (id < 0 || name == null || name.trim().isEmpty() || description == null
                || name.contains("|") || description.contains("|")
                || !Double.isFinite(price) || price < 0) {
            throw new IllegalArgumentException("Invalid menu item");
        }
        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
        this.available = available;
    }

    public int getId() {
        return id;
    }

    public int getID() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public double getPrice() {
        return price;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public String toLine() {
        return id + "|" + name + "|" + description + "|" + price + "|" + available;
    }

    public static FoodItem fromLine(String line) {
        String[] parts = line.split("\\|", -1);
        if (parts.length != 5) {
            throw new IllegalArgumentException("Invalid menu line: " + line);
        }

        try {
            int id = Integer.parseInt(parts[0]);
            double price = Double.parseDouble(parts[3]);
            if (id <= 0 || !Double.isFinite(price)
                    || !(parts[4].equalsIgnoreCase("true") || parts[4].equalsIgnoreCase("false"))) {
                throw new IllegalArgumentException("Invalid menu line: " + line);
            }
            return new FoodItem(id, parts[1], parts[2], price, Boolean.parseBoolean(parts[4]));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid menu line: " + line, e);
        }
    }
}