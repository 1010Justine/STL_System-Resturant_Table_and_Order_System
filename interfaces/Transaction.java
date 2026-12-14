package interfaces;
/** Defines the operations required for a restaurant transaction. */
public interface Transaction {
    double calculateTotal();
    boolean validatePayment(double amount);
}