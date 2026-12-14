package models;
/** Connects a customer to a reserved restaurant table. */
public class Reservation {
    private Customer customer;
    private Table table;

    public Reservation(Customer customer, Table table) {
        this.customer = customer;
        this.table = table;
    }
    public Customer getCustomer() {
        return customer;
    }

    public Table getTable() {
        return table;
    }
}