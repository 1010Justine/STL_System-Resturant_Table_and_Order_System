package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.math.BigDecimal;
import java.math.RoundingMode;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Collects payment for one order and reports how it was paid. */
public class PaymentDialog extends JDialog {

    private static final String CASH = "Cash";
    private static final String GCASH = "GCash";
    private static final String CARD = "Credit/Debit Card";
    private static final Color ERROR_COLOR = new Color(160, 45, 35);

    private final int orderId;
    private final int tableNumber;
    private final BigDecimal total;

    private final JComboBox<String> methodBox =
            new JComboBox<>(new String[]{CASH, GCASH, CARD});
    private final JTextField receivedField = new JTextField(14);
    private final JTextField referenceField = new JTextField(14);
    private final JLabel receivedLabel = createFormLabel("Amount received");
    private final JLabel referenceLabel = createFormLabel("");
    private final JLabel changeLabel = createFormLabel("Change");
    private final JLabel changeValue = DesignHelper.createLabel(
            "₱0.00", DesignHelper.headingFont(), DesignHelper.BROWN
    );
    private final JLabel errorLabel = DesignHelper.createLabel(
            " ", DesignHelper.smallFont(), ERROR_COLOR
    );

    // result of the dialog - read these after setVisible(true) returns
    private boolean paid;
    private String paymentMethod = "";
    private String reference = "";
    private BigDecimal amountReceived = BigDecimal.ZERO;
    private BigDecimal change = BigDecimal.ZERO;

    public PaymentDialog(Window owner, int orderId, int tableNumber, double total) {
        super(owner, "Payment - Order #" + orderId, Dialog.ModalityType.APPLICATION_MODAL);
        this.orderId = orderId;
        this.tableNumber = tableNumber;
        this.total = BigDecimal.valueOf(total).setScale(2, RoundingMode.HALF_UP);

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);
        getContentPane().setBackground(DesignHelper.BG);
        setLayout(new BorderLayout());

        add(createHeader(), BorderLayout.NORTH);
        add(createForm(), BorderLayout.CENTER);
        add(createButtons(), BorderLayout.SOUTH);

        methodBox.addActionListener(e -> updateMethodFields());
        receivedField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e)  { updateChange(); }
            public void removeUpdate(DocumentEvent e)  { updateChange(); }
            public void changedUpdate(DocumentEvent e) { updateChange(); }
        });

        updateMethodFields();
    }

    // ---------- layout ----------

    private JPanel createHeader() {
        JPanel header = DesignHelper.createPanel(DesignHelper.BROWN);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBorder(new EmptyBorder(16, 24, 16, 24));

        header.add(DesignHelper.createLabel(
                "PAYMENT", DesignHelper.titleFont(), DesignHelper.GOLD
        ));
        header.add(Box.createVerticalStrut(4));
        header.add(DesignHelper.createLabel(
                "Order #" + orderId + "  |  Table " + tableNumber,
                DesignHelper.normalFont(),
                DesignHelper.CREAM
        ));
        return header;
    }

    private JPanel createForm() {
        JPanel wrapper = DesignHelper.createPanel(DesignHelper.BG);
        wrapper.setLayout(new BorderLayout());
        wrapper.setBorder(new EmptyBorder(20, 24, 8, 24));

        JPanel form = DesignHelper.createRoundedPanel(DesignHelper.WHITE);
        form.setLayout(new GridBagLayout());

        methodBox.setFont(DesignHelper.normalFont());
        receivedField.setFont(DesignHelper.normalFont());
        referenceField.setFont(DesignHelper.normalFont());

        addRow(form, 0, createFormLabel("Total due"), DesignHelper.createLabel(
                String.format("₱%.2f", total),
                new Font("SansSerif", Font.BOLD, 22),
                DesignHelper.BROWN
        ));
        addRow(form, 1, createFormLabel("Payment method"), methodBox);
        addRow(form, 2, receivedLabel, receivedField);
        addRow(form, 3, changeLabel, changeValue);
        addRow(form, 4, referenceLabel, referenceField);

        errorLabel.setBorder(new EmptyBorder(8, 2, 0, 0));

        wrapper.add(form, BorderLayout.CENTER);
        wrapper.add(errorLabel, BorderLayout.SOUTH);
        return wrapper;
    }

    private JPanel createButtons() {
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setBackground(DesignHelper.BG);
        buttons.setBorder(new EmptyBorder(8, 24, 20, 24));

        JButton cancelButton = DesignHelper.createButton("Cancel");
        JButton confirmButton = DesignHelper.createButton("Confirm Payment");
        cancelButton.addActionListener(e -> dispose());
        confirmButton.addActionListener(e -> confirmPayment());
        buttons.add(cancelButton);
        buttons.add(confirmButton);

        getRootPane().setDefaultButton(confirmButton);   // Enter = confirm
        getRootPane().registerKeyboardAction(            // Esc = cancel
                e -> dispose(),
                KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );
        return buttons;
    }

    private void addRow(JPanel form, int row, JComponent label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0;
        c.insets = new Insets(6, 4, 6, 14);
        form.add(label, c);

        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(6, 4, 6, 4);
        form.add(field, c);
    }

    private static JLabel createFormLabel(String text) {
        return DesignHelper.createLabel(text, DesignHelper.normalFont(), DesignHelper.LIGHT_BROWN);
    }

    // ---------- behavior ----------

    /** Cash needs amount received + change. GCash and card need a reference number. */
    private void updateMethodFields() {
        String method = (String) methodBox.getSelectedItem();
        boolean cash = CASH.equals(method);

        receivedLabel.setVisible(cash);
        receivedField.setVisible(cash);
        changeLabel.setVisible(cash);
        changeValue.setVisible(cash);
        referenceLabel.setVisible(!cash);
        referenceField.setVisible(!cash);
        referenceLabel.setText(GCASH.equals(method) ? "GCash reference no." : "Card approval code");

        errorLabel.setText(" ");
        pack();
        setLocationRelativeTo(getOwner());
    }

    private void updateChange() {
        BigDecimal received = parseMoney(receivedField.getText());
        BigDecimal value = (received != null && received.compareTo(total) >= 0)
                ? received.subtract(total)
                : BigDecimal.ZERO;
        changeValue.setText(String.format("₱%.2f", value));
        errorLabel.setText(" ");
    }

    /** Accepts "500", "1,250.50" or "₱500". Returns null if it isn't a valid peso amount. */
    private BigDecimal parseMoney(String text) {
        String cleaned = text.replace("₱", "").replace(",", "").trim();
        if (cleaned.isEmpty()) {
            return null;
        }
        try {
            BigDecimal value = new BigDecimal(cleaned);
            if (value.signum() < 0 || value.stripTrailingZeros().scale() > 2) {
                return null;
            }
            return value.setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void confirmPayment() {
        String method = (String) methodBox.getSelectedItem();
        BigDecimal received;
        String ref = "";

        if (CASH.equals(method)) {
            received = parseMoney(receivedField.getText());
            if (received == null) {
                errorLabel.setText("Enter a valid amount received.");
                receivedField.requestFocusInWindow();
                return;
            }
            if (received.compareTo(total) < 0) {
                errorLabel.setText("Amount received is less than the total due.");
                receivedField.requestFocusInWindow();
                return;
            }
        } else {
            ref = referenceField.getText().trim();
            if (ref.isEmpty()) {
                errorLabel.setText("Enter the " + referenceLabel.getText() + ".");
                referenceField.requestFocusInWindow();
                return;
            }
            received = total;   // non-cash payments are charged exactly
        }

        paymentMethod = method;
        reference = ref;
        amountReceived = received;
        change = received.subtract(total);
        paid = true;
        dispose();
    }

    // ---------- results ----------

    public boolean isPaid()           { return paid; }
    public String getPaymentMethod()  { return paymentMethod; }
    public String getReference()      { return reference; }
    public double getAmountReceived() { return amountReceived.doubleValue(); }
    public double getChange()         { return change.doubleValue(); }

    /** Plain-text receipt, ready for a JOptionPane message. */
    public String getReceipt() {
        StringBuilder receipt = new StringBuilder();
        receipt.append("Order #").append(orderId)
                .append("  |  Table ").append(tableNumber).append("\n");
        receipt.append("Payment method: ").append(paymentMethod).append("\n");
        if (!reference.isEmpty()) {
            receipt.append("Reference: ").append(reference).append("\n");
        }
        receipt.append(String.format("Total: ₱%.2f\n", total));
        receipt.append(String.format("Received: ₱%.2f\n", amountReceived));
        receipt.append(String.format("Change: ₱%.2f", change));
        return receipt.toString();
    }
}