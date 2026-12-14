package services;
import models.Table;

/** Provides reusable checks for names, quantities, payments, and table availability. */
public class ValidationService {
    public static boolean isValidName(String name) {
        return name != null && !name.trim().isEmpty();
    }

    public static boolean isValidQuantity(int qty) {
        return qty >= 1;
    }

    public static boolean isPaymentSufficient(double bill, double payment) {
        return payment >= bill;
    }

    public static boolean isTableAvailable(Table table) {
        return !table.isOccupied();
    }
}