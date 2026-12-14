package models;
import abstracts.Person;
/** Stores customer identity details for reservations and orders. */
public class Customer extends Person {
    private int selectedTable;

    public Customer(String name, String id) {
        super(name, id);
    }

    public int getSelectedTable() {
        return selectedTable;
    }

    public void setSelectedTable(int selectedTable) {
        this.selectedTable = selectedTable;
    }

    @Override
    public String getRole() {
        return "Customer";
    }
}