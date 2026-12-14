package abstracts;
/** Base type for payment details used by the restaurant application. */
public abstract class Payment {
    protected double amount;
    
    public Payment(double amount) {
        this.amount = amount;
    }

    public double getAmount() {
        return amount;
    }

    public abstract boolean processPayment();
}