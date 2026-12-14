package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.TableModelEvent;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import models.FoodItem;
import models.Order;
import models.Staff;
import services.Authentication;
import services.FileService;
import services.MenuService;
import services.OrderService;

/**
 * Screen ng employee
 */
public class StaffView extends JPanel {
    // date format
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter PAID_DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // Data ng mg table.
    private final DefaultTableModel orderModel = createModel(
            new Class<?>[]{Integer.class, String.class, Integer.class,
                String.class, Double.class, Object.class},
            "Order", "Created", "Table", "Items", "Total", "Status"
    );
    // Available (column 4) lang ang puwedeng i-click sa menu table
    private static final int AVAILABLE_COLUMN = 4;
    private final DefaultTableModel menuModel = createModel(
            new Class<?>[]{Integer.class, String.class, String.class,
                Double.class, Boolean.class},
            AVAILABLE_COLUMN,
            "ID", "Name", "Description", "Price", "Available"
    );
    private final DefaultTableModel employeeModel = createModel(
            new Class<?>[]{Object.class, Object.class, Object.class},
            "ID", "Name", "Username"
    );
    private final DefaultTableModel paidLogModel = createModel(
            new Class<?>[]{String.class, Integer.class, Integer.class,
                String.class, Double.class, String.class, String.class},
            "Paid At", "Order", "Table", "Items", "Total", "Payment Method", "Receipt"
    );
    // tables na makikita sa screen
    private final JTable orderTable = new JTable(orderModel);
    private final JTable menuTable = new JTable(menuModel);
    private final JTable employeeTable = new JTable(employeeModel);
    private final JTable paidLogTable = new JTable(paidLogModel);
    // message line sa ilalim ng screen
    private final JLabel messageLabel = DesignHelper.createLabel(
            "",
            DesignHelper.normalFont(),
            DesignHelper.LIGHT_BROWN
    );
    // action ng back button na galing sa mainframe lods
    private final Runnable backAction;
    private final Runnable tablesChangedAction;

    // buong screen
    public StaffView(Runnable backAction) {
        this(backAction, () -> { });
    }

    public StaffView(Runnable backAction, Runnable tablesChangedAction) {
        this.backAction = backAction;
        this.tablesChangedAction = tablesChangedAction;
        // Title sa taas, tabs sa gitna, message sa baba
        setLayout(new BorderLayout(12, 12));
        setBackground(DesignHelper.BG);
        setBorder(new EmptyBorder(20, 24, 20, 24));

        add(createHeader(), BorderLayout.NORTH);

        // tatlong tab
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Orders", createOrdersTab());
        tabs.addTab("Paid Logs", createPaidLogsTab());
        tabs.addTab("Menu", createMenuTab());
        tabs.addTab("Employees", createEmployeesTab());
        add(tabs, BorderLayout.CENTER);
        add(messageLabel, BorderLayout.SOUTH);

        // sine-save agad kapag nilagyan/tinanggalan ng check ang Available
        menuModel.addTableModelListener(this::onMenuModelChanged);

        // ma lload unang data
        refreshMenu();
        refreshEmployees();
        refreshOrders();
        refreshPaidLogs();
    }

    // nire-reload orders ng table 
    void refreshOrders() {
        // buburahin unang row
        orderModel.setRowCount(0);
        try {
            // row sa table para sa order
            for (Order order : new OrderService().getOrders()) {
                orderModel.addRow(new Object[]{
                    order.getId(),
                    DATE_FORMAT.format(order.getCreatedAt()),
                    order.getTableNumber(),
                    summarizeItems(order),
                    order.getTotal(),
                    order.getStatus()
                });
            }
            fitOrderRowHeights();
            showMessage(orderModel.getRowCount() + " order(s) loaded.", false);
        } catch (RuntimeException e) {
            // error message
            showMessage("Could not load orders: " + e.getMessage(), true);
        }
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(DesignHelper.createLabel(
                "Employee Management",
                DesignHelper.titleFont(),
                DesignHelper.BROWN
        ), BorderLayout.WEST);

        JButton backButton = DesignHelper.createButton("Back to Home");
        // action galing sa mainframe
        backButton.addActionListener(e -> backAction.run());
        header.add(backButton, BorderLayout.EAST);
        return header;
    }

    // orders tab
    private JPanel createOrdersTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(new EmptyBorder(10, 4, 4, 4));
        configureTable(orderTable);
        setUpItemsColumn();

        JButton refreshButton = DesignHelper.createButton("Refresh Orders");
        refreshButton.addActionListener(e -> refreshOrders());
        JButton updateStatusButton = DesignHelper.createButton("Update Status");
        updateStatusButton.addActionListener(e -> updateSelectedOrderStatus());
        JButton finishButton = DesignHelper.createButton("Pay & Finish Order");
        // payment window
        finishButton.addActionListener(e -> finishSelectedOrder());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.add(refreshButton);
        actions.add(updateStatusButton);
        actions.add(finishButton);
        panel.add(actions, BorderLayout.NORTH);
        panel.add(new JScrollPane(orderTable), BorderLayout.CENTER);
        return panel;
    }

    // paid orders and their saved receipts
    private JPanel createPaidLogsTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(new EmptyBorder(10, 4, 4, 4));
        configureTable(paidLogTable);

        // Receipt is stored in the model and opened with the View Receipt button.
        paidLogTable.getColumnModel().getColumn(6).setMinWidth(0);
        paidLogTable.getColumnModel().getColumn(6).setMaxWidth(0);
        paidLogTable.getColumnModel().getColumn(6).setPreferredWidth(0);

        JButton refreshButton = DesignHelper.createButton("Refresh Paid Logs");
        refreshButton.addActionListener(e -> refreshPaidLogs());
        JButton receiptButton = DesignHelper.createButton("View Receipt");
        receiptButton.addActionListener(e -> viewSelectedPaidReceipt());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.add(refreshButton);
        actions.add(receiptButton);
        panel.add(actions, BorderLayout.NORTH);
        panel.add(new JScrollPane(paidLogTable), BorderLayout.CENTER);
        return panel;
    }

    // menu tab
    private JPanel createMenuTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(new EmptyBorder(10, 4, 4, 4));
        configureTable(menuTable);
        setUpDescriptionColumn();   

        JButton refreshButton = DesignHelper.createButton("Refresh Menu");
        refreshButton.addActionListener(e -> refreshMenu());
        JButton addButton = DesignHelper.createButton("Add Menu Item (Manager)");
        addButton.addActionListener(e -> addMenuItem());
        JButton removeButton = DesignHelper.createButton("Remove Selected Item (Manager)");
        removeButton.addActionListener(e -> removeSelectedMenuItem());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.add(refreshButton);
        actions.add(addButton);
        actions.add(removeButton);
        actions.add(DesignHelper.createLabel(
                "Tick or untick Available to show or hide an item for customers.",
                DesignHelper.smallFont(),
                DesignHelper.LIGHT_BROWN
        ));
        panel.add(actions, BorderLayout.NORTH);
        panel.add(new JScrollPane(menuTable), BorderLayout.CENTER);
        return panel;
    }
            // employee tab
    private JPanel createEmployeesTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(new EmptyBorder(10, 4, 4, 4));
        configureTable(employeeTable);

        JButton refreshButton = DesignHelper.createButton("Refresh Employees");
        refreshButton.addActionListener(e -> refreshEmployees());
        JButton addButton = DesignHelper.createButton("Add Employee (Manager)");
        addButton.addActionListener(e -> addEmployee());
        JButton deleteButton = DesignHelper.createButton("Delete Employee (Manager)");
        deleteButton.addActionListener(e -> deleteSelectedEmployee());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.add(refreshButton);
        actions.add(addButton);
        actions.add(deleteButton);
        panel.add(actions, BorderLayout.NORTH);
        panel.add(new JScrollPane(employeeTable), BorderLayout.CENTER);
        return panel;
    }

    // same look ng mga table
    private static final int ITEMS_COLUMN = 3;

private void setUpItemsColumn() {
    orderTable.getColumnModel().getColumn(ITEMS_COLUMN).setCellRenderer(new WrapRenderer());
    // ayusin ulit ang taas ng rows kapag nag-resize o nag-sort
    orderTable.addComponentListener(new ComponentAdapter() {
        @Override
        public void componentResized(ComponentEvent e) {
            fitOrderRowHeights();
        }
    });
    orderTable.getRowSorter().addRowSorterListener(e -> fitOrderRowHeights());
}

// itatas ang row para kasya yung buong Items text
private void fitOrderRowHeights() {
    int viewColumn = orderTable.convertColumnIndexToView(ITEMS_COLUMN);
    if (viewColumn < 0 || orderTable.getColumnModel().getColumn(viewColumn).getWidth() < 40) {
        return;
    }
    for (int row = 0; row < orderTable.getRowCount(); row++) {
        Component cell = orderTable.prepareRenderer(
                orderTable.getCellRenderer(row, viewColumn), row, viewColumn
        );
        int height = Math.max(26, cell.getPreferredSize().height + 6);
        if (orderTable.getRowHeight(row) != height) {
            orderTable.setRowHeight(row, height);
        }
    }
}
    private void setUpDescriptionColumn() {
    final int descriptionColumn = 2;
    menuTable.getColumnModel().getColumn(descriptionColumn)
            .setCellRenderer(new DescriptionRenderer());

    menuTable.addComponentListener(new ComponentAdapter() {
        @Override
        public void componentResized(ComponentEvent e) {
            fitMenuRowHeights();
        }
    });

    menuTable.getRowSorter().addRowSorterListener(e -> fitMenuRowHeights());
}

private void fitMenuRowHeights() {
    final int descriptionColumn = menuTable.convertColumnIndexToView(2);
    if (descriptionColumn < 0
            || menuTable.getColumnModel().getColumn(descriptionColumn).getWidth() < 40) {
        return;
    }

    for (int row = 0; row < menuTable.getRowCount(); row++) {
        Component cell = menuTable.prepareRenderer(
                menuTable.getCellRenderer(row, descriptionColumn), row, descriptionColumn
        );
        int height = Math.max(26, cell.getPreferredSize().height + 6);
        if (menuTable.getRowHeight(row) != height) {
            menuTable.setRowHeight(row, height);
        }
    }
}

    private void configureTable(JTable table) {
    table.setRowHeight(26);
    table.setFillsViewportHeight(true);
    table.setAutoCreateRowSorter(true);
    table.setSelectionBackground(DesignHelper.GOLD);
    table.setSelectionForeground(DesignHelper.DARK_BROWN);

    // center ang text, per column
    DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
    centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
    PesoRenderer pesoRenderer = new PesoRenderer();

    for (int i = 0; i < table.getColumnCount(); i++) {
        Class<?> type = table.getColumnClass(i);
        if (type == Double.class) {
            // peso columns keep their own renderer
            table.getColumnModel().getColumn(i).setCellRenderer(pesoRenderer);
        } else if (type != Boolean.class) {
            // everything else gets centered (checkbox column is left alone)
            table.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
        }
    }
}

    /**
     * babayaran order, aalisin na kasi tapos na
     * pag mali isang step, babalik sa dati
     */
    private void finishSelectedOrder() {
        int selectedRow = orderTable.getSelectedRow();
        if (selectedRow < 0) {
            showMessage("Select an order to pay for and finish.", true);
            return;
        }

        // data row
        int modelRow = orderTable.convertRowIndexToModel(selectedRow);
        int orderId = (Integer) orderModel.getValueAt(modelRow, 0);

        OrderService orderService;
        Order selectedOrder = null;
        try {
            // find orders gamit yung id
            orderService = new OrderService();
            for (Order order : orderService.getOrders()) {
                if (order.getId() == orderId) {
                    selectedOrder = order;
                    break;
                }
            }
        } catch (RuntimeException e) {
            showMessage("Could not load the order: " + e.getMessage(), true);
            return;
        }
        if (selectedOrder == null) {
            refreshOrders();
            showMessage("The selected order no longer exists.", true);
            return;
        }

        if (!"Served".equalsIgnoreCase(selectedOrder.getStatus())) {
            showMessage("Payment is only allowed when the order status is Served.", true);
            return;
        }

        // hihingi bayad
        PaymentDialog payment = new PaymentDialog(
                SwingUtilities.getWindowAncestor(this),
                orderId,
                selectedOrder.getTableNumber(),
                selectedOrder.getTotal()
        );
        // mag wait siya bago mawala dialog
        payment.setVisible(true);
        // canceled
        if (!payment.isPaid()) {
            showMessage("Payment cancelled. Order #" + orderId + " is still open.", false);
            return;
        }

        FileService fileService = new FileService();
        LocalDateTime paidAt = LocalDateTime.now();
        String paidAtValue = paidAt.toString();
        String itemsSummary = summarizeItems(selectedOrder);
        String receipt = "PAMANA RESTAURANT\n"
                + "================================\n"
                + payment.getReceipt()
                + "\nItems: " + itemsSummary
                + "\nOrder created: " + DATE_FORMAT.format(selectedOrder.getCreatedAt())
                + "\nPaid at: " + PAID_DATE_FORMAT.format(paidAt);

        boolean paidLogSaved = false;
        boolean tableReleased = false;
        try {
            // Save the complete receipt before removing the active order.
            fileService.addPaidLog(
                    orderId,
                    paidAtValue,
                    selectedOrder.getTableNumber(),
                    itemsSummary,
                    selectedOrder.getTotal(),
                    payment.getPaymentMethod(),
                    receipt
            );
            paidLogSaved = true;

            tableReleased = fileService.setTableOccupied(
                    selectedOrder.getTableNumber(), false
            );
            if (!orderService.deleteOrder(orderId)) {
                throw new IllegalStateException("The selected order no longer exists.");
            }
        } catch (RuntimeException e) {
            // Restore the table and remove the log if closing the order fails.
            if (tableReleased) {
                try {
                    fileService.setTableOccupied(selectedOrder.getTableNumber(), true);
                } catch (RuntimeException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                tablesChangedAction.run();
            }
            if (paidLogSaved) {
                try {
                    fileService.removePaidLog(orderId, paidAtValue);
                } catch (RuntimeException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
            }

            String message = e.getMessage();
            if (e.getSuppressed().length > 0) {
                message += "\nA rollback operation could not be completed.";
            }
            showMessage("Could not finish the order: " + message, true);
            return;
        }

        refreshOrders();
        refreshPaidLogs();
        tablesChangedAction.run();
        showMessage("Order #" + orderId + " was paid, saved to Paid Logs, and closed.", false);

        JTextArea receiptArea = new JTextArea(receipt, 16, 42);
        receiptArea.setEditable(false);
        receiptArea.setLineWrap(true);
        receiptArea.setWrapStyleWord(true);
        receiptArea.setFont(new java.awt.Font(java.awt.Font.MONOSPACED, java.awt.Font.PLAIN, 13));
        JOptionPane.showMessageDialog(
                this,
                new JScrollPane(receiptArea),
                "Payment Receipt",
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    // reload paid order history and keep each full receipt in the hidden model column
    private void refreshPaidLogs() {
        paidLogModel.setRowCount(0);
        try {
            for (String[] log : new FileService().loadPaidLogs()) {
                LocalDateTime paidAt = LocalDateTime.parse(log[1]);
                paidLogModel.insertRow(0, new Object[]{
                    PAID_DATE_FORMAT.format(paidAt),
                    Integer.parseInt(log[0]),
                    Integer.parseInt(log[2]),
                    log[3],
                    Double.parseDouble(log[4]),
                    log[5],
                    log[6]
                });
            }
            showMessage(paidLogModel.getRowCount() + " paid order(s) loaded.", false);
        } catch (RuntimeException e) {
            showMessage("Could not load paid logs: " + e.getMessage(), true);
        }
    }

    // open the receipt saved with the selected paid order
    private void viewSelectedPaidReceipt() {
        int selectedRow = paidLogTable.getSelectedRow();
        if (selectedRow < 0) {
            showMessage("Select a paid order to view its receipt.", true);
            return;
        }

        int modelRow = paidLogTable.convertRowIndexToModel(selectedRow);
        String receipt = (String) paidLogModel.getValueAt(modelRow, 6);
        JTextArea receiptArea = new JTextArea(receipt, 16, 42);
        receiptArea.setEditable(false);
        receiptArea.setLineWrap(true);
        receiptArea.setWrapStyleWord(true);
        receiptArea.setFont(new java.awt.Font(java.awt.Font.MONOSPACED, java.awt.Font.PLAIN, 13));
        JOptionPane.showMessageDialog(
                this,
                new JScrollPane(receiptArea),
                "Payment Receipt - Order #" + paidLogModel.getValueAt(modelRow, 1),
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    // mga status na puwedeng piliin ng employee
    private static final String[] ORDER_STATUSES = {
        "not ready", "Pending", "Preparing", "Ready", "Served"
    };

    private void updateSelectedOrderStatus() {
        int selectedRow = orderTable.getSelectedRow();
        if (selectedRow < 0) {
            showMessage("Select an order to update its status.", true);
            return;
        }

        int modelRow = orderTable.convertRowIndexToModel(selectedRow);
        int orderId = (Integer) orderModel.getValueAt(modelRow, 0);

        try {
            OrderService orderService = new OrderService();
            Order selectedOrder = null;

            for (Order order : orderService.getOrders()) {
                if (order.getId() == orderId) {
                    selectedOrder = order;
                    break;
                }
            }

            if (selectedOrder == null) {
                refreshOrders();
                showMessage("The selected order no longer exists.", true);
                return;
            }

            // dropdown ng status, naka-select na yung current
            String currentStatus = selectedOrder.getStatus();
            JComboBox<String> statusBox = new JComboBox<>(ORDER_STATUSES);
            statusBox.setFont(DesignHelper.normalFont());
            for (String status : ORDER_STATUSES) {
                if (status.equalsIgnoreCase(currentStatus)) {
                    statusBox.setSelectedItem(status);
                    break;
                }
            }

            int result = JOptionPane.showConfirmDialog(
                    this,
                    new Object[]{
                        "Order #" + orderId + "  |  Table " + selectedOrder.getTableNumber(),
                        "Select the new status:",
                        statusBox
                    },
                    "Update Order Status",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE
            );
            if (result != JOptionPane.OK_OPTION) {
                return;
            }

            String nextStatus = (String) statusBox.getSelectedItem();
            if (nextStatus.equalsIgnoreCase(currentStatus)) {
                showMessage("Order #" + orderId + " is already " + nextStatus + ".", false);
                return;
            }

            selectedOrder.setStatus(nextStatus);
            orderService.updateRecord(selectedOrder);
            refreshOrders();
            showMessage("Order #" + orderId + " status updated to " + nextStatus + ".", false);

        } catch (RuntimeException e) {
            showMessage("Could not update order status: " + e.getMessage(), true);
        }
    }

        // reload menu table
    private void refreshMenu() {
        menuModel.setRowCount(0);
        try {
            for (FoodItem item : new MenuService().getMenu()) {
                menuModel.addRow(new Object[]{
                    item.getId(),
                    item.getName(),
                    item.getDescription(),
                    item.getPrice(),
                    item.isAvailable()
                });
            }
            showMessage(menuModel.getRowCount() + " menu item(s) loaded.", false);
        } catch (RuntimeException e) {
            showMessage("Could not load the menu: " + e.getMessage(), true);
        }
    }

    // true habang binabalik yung check dahil hindi na-save
    private boolean revertingAvailability = false;

    // tinatawag kapag may nagbago sa menu table
    private void onMenuModelChanged(TableModelEvent e) {
        if (revertingAvailability
                || e.getType() != TableModelEvent.UPDATE
                || e.getColumn() != AVAILABLE_COLUMN
                || e.getFirstRow() < 0) {
            return;
        }

        int row = e.getFirstRow();
        int itemId = (Integer) menuModel.getValueAt(row, 0);
        String itemName = (String) menuModel.getValueAt(row, 1);
        boolean available = (Boolean) menuModel.getValueAt(row, AVAILABLE_COLUMN);

        try {
            saveAvailability(itemId, available);
            showMessage(available
                    ? itemName + " is now available to customers."
                    : itemName + " is now hidden from customers.", false);
        } catch (RuntimeException ex) {
            // hindi na-save, ibalik yung dating check
            revertingAvailability = true;
            try {
                menuModel.setValueAt(!available, row, AVAILABLE_COLUMN);
            } finally {
                revertingAvailability = false;
            }
            showMessage("Could not update availability: " + ex.getMessage(), true);
        }
    }

    // i-save sa menu.txt yung bagong availability
    private void saveAvailability(int itemId, boolean available) {
        MenuService menuService = new MenuService();
        for (FoodItem item : menuService.getMenu()) {
            if (item.getId() == itemId) {
                item.setAvailable(available);
                menuService.updateRecord(item);
                return;
            }
        }
        throw new IllegalArgumentException("The menu item no longer exists.");
    }

    // dagdag ng bagong menu item
    private void addMenuItem() {
        // manager lang ang puwedeng magdagdag
        if (!requireManager()) {
            return;
        }

        JTextField nameField = new JTextField(22);
        JTextArea descriptionArea = new JTextArea(3, 22);
        JTextField priceField = new JTextField(22);
        JCheckBox availableBox = new JCheckBox("Available", true);

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Name:"));
        form.add(nameField);
        form.add(new JLabel("Description:"));
        form.add(new JScrollPane(descriptionArea));
        form.add(new JLabel("Price:"));
        form.add(priceField);
        form.add(new JLabel("Availability:"));
        form.add(availableBox);

        int result = JOptionPane.showConfirmDialog(
                this, form, "Add Menu Item", JOptionPane.OK_CANCEL_OPTION
        );
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            String name = nameField.getText().trim();
            String description = descriptionArea.getText().trim();
            double price = Double.parseDouble(priceField.getText().trim());
            // if valid ang lahat ng field
            if (name.isEmpty() || description.isEmpty() || !Double.isFinite(price) || price < 0) {
                throw new IllegalArgumentException("Enter a name, description, and valid non-negative price.");
            }

            // save bagong item
            new MenuService().addMenuItem(
                    new FoodItem(name, description, price, availableBox.isSelected())
            );
            refreshMenu();
            showMessage("Menu item added to menu.txt.", false);
        } catch (RuntimeException e) {
            showMessage("Could not add menu item: " + e.getMessage(), true);
        }
    }

    // buburahin menu item if sigurado ba sha
    private void removeSelectedMenuItem() {
        int selectedRow = menuTable.getSelectedRow();
        if (selectedRow < 0) {
            showMessage("Select a menu item to remove.", true);
            return;
        }

        // gagawing data row yung napiling row
        int modelRow = menuTable.convertRowIndexToModel(selectedRow);
        int itemId = (Integer) menuModel.getValueAt(modelRow, 0);
        String itemName = (String) menuModel.getValueAt(modelRow, 1);
        int result = JOptionPane.showConfirmDialog(
                this,
                "Remove \"" + itemName + "\" from the menu?",
                "Remove Menu Item",
                JOptionPane.YES_NO_OPTION
        );
        if (result != JOptionPane.YES_OPTION) {
            return;
        }

        // manager lang ang puwedeng magtanggal
        if (!requireManager()) {
            return;
        }

        try {
            if (new MenuService().deleteMenuItem(itemId)) {
                refreshMenu();
                showMessage(itemName + " was removed from menu.txt.", false);
            } else {
                showMessage("The selected menu item no longer exists.", true);
            }
        } catch (RuntimeException e) {
            showMessage("Could not remove the menu item: " + e.getMessage(), true);
        }
    }

    //reload ang employee table
    private void refreshEmployees() {
        employeeModel.setRowCount(0);
        try {
            for (Staff staff : new Authentication().getStaffAccounts()) {
                employeeModel.addRow(new Object[]{
                    staff.getId(),
                    staff.getName(),
                    staff.getUsername()
                });
            }
            showMessage(employeeModel.getRowCount() + " employee account(s) loaded.", false);
        } catch (RuntimeException e) {
            showMessage("Could not load employee accounts: " + e.getMessage(), true);
        }
    }

    // tanggalin ang employee (manager lang)
    private void deleteSelectedEmployee() {
        int selectedRow = employeeTable.getSelectedRow();
        if (selectedRow < 0) {
            showMessage("Select an employee to delete.", true);
            return;
        }

        int modelRow = employeeTable.convertRowIndexToModel(selectedRow);
        String employeeId = String.valueOf(employeeModel.getValueAt(modelRow, 0));
        String employeeName = String.valueOf(employeeModel.getValueAt(modelRow, 1));
        String username = String.valueOf(employeeModel.getValueAt(modelRow, 2));

        int result = JOptionPane.showConfirmDialog(
                this,
                "Delete " + employeeName + " (" + username + ")?\n"
                        + "This employee will no longer be able to sign in.",
                "Delete Employee",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (result != JOptionPane.YES_OPTION) {
            return;
        }

        // manager lang ang puwedeng magtanggal
        if (!requireManager()) {
            return;
        }

        try {
            new Authentication().removeStaff(employeeId);
            refreshEmployees();
            showMessage(employeeName + " was removed from accounts.txt.", false);
        } catch (RuntimeException e) {
            showMessage("Could not delete employee: " + e.getMessage(), true);
        }
    }

    // add employee
    private void addEmployee() {
        Authentication authentication;
        try {
            authentication = new Authentication();
        } catch (RuntimeException e) {
            showMessage("Could not load employee accounts: " + e.getMessage(), true);
            return;
        }

        // titigil if mali pass
        if (!authorizeManager(authentication)) {
            return;
        }

        JTextField idField = new JTextField(20);
        JTextField nameField = new JTextField(20);
        JTextField usernameField = new JTextField(20);
        JPasswordField passwordField = new JPasswordField(20);
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Employee ID:"));
        form.add(idField);
        form.add(new JLabel("Name:"));
        form.add(nameField);
        form.add(new JLabel("Username:"));
        form.add(usernameField);
        form.add(new JLabel("Password:"));
        form.add(passwordField);

        int result = JOptionPane.showConfirmDialog(
                this, form, "Add Employee Account", JOptionPane.OK_CANCEL_OPTION
        );
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        // store pass para di mawala
        char[] password = passwordField.getPassword();
        try {
            String id = idField.getText().trim();
            String name = nameField.getText().trim();
            String username = usernameField.getText().trim();
            if (id.isEmpty() || name.isEmpty() || username.isEmpty() || password.length == 0) {
                throw new IllegalArgumentException("Complete every employee account field.");
            }
            authentication.addStaff(new Staff(name, id, username, new String(password)));
            refreshEmployees();
            showMessage("Employee account saved to accounts.txt.", false);
        } catch (RuntimeException e) {
            showMessage("Could not add employee: " + e.getMessage(), true);
        } finally {
            // buburahin pass
            Arrays.fill(password, '\0');
            passwordField.setText("");
        }
    }
    // hihingi ng manager password bago ituloy ang action
    private boolean requireManager() {
        try {
            return authorizeManager(new Authentication());
        } catch (RuntimeException e) {
            showMessage("Could not verify manager access: " + e.getMessage(), true);
            return false;
        }
    }

        // chinicheck password
    private boolean authorizeManager(Authentication authentication) {
        // wala pang password? gawa ka muna bago
        if (!authentication.hasManagerPassword()) {
            return setInitialManagerPassword(authentication);
        }

        JPasswordField passwordField = new JPasswordField(20);
        int result = JOptionPane.showConfirmDialog(
                this,
                new Object[]{"Enter the manager password:", passwordField},
                "Manager Authorization",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );
        if (result != JOptionPane.OK_OPTION) {
            return false;
        }

        char[] password = passwordField.getPassword();
        try {
            if (!authentication.validateManagerPassword(password)) {
                showMessage("Manager password is incorrect.", true);
                return false;
            }
            return true;
        } catch (RuntimeException e) {
            showMessage("Could not verify manager password: " + e.getMessage(), true);
            return false;
        } finally {
            Arrays.fill(password, '\0');
            passwordField.setText("");
        }
    }

    // setup ng manager pass
    private boolean setInitialManagerPassword(Authentication authentication) {
        JPasswordField passwordField = new JPasswordField(20);
        JPasswordField confirmationField = new JPasswordField(20);
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Create manager password (8+ characters):"));
        form.add(passwordField);
        form.add(new JLabel("Confirm manager password:"));
        form.add(confirmationField);

        int result = JOptionPane.showConfirmDialog(
                this, form, "Set Up Manager Password", JOptionPane.OK_CANCEL_OPTION
        );
        if (result != JOptionPane.OK_OPTION) {
            return false;
        }

        char[] password = passwordField.getPassword();
        char[] confirmation = confirmationField.getPassword();
        try {
            // same password na ilalagay authenticate
            if (!Arrays.equals(password, confirmation)) {
                showMessage("The manager passwords do not match.", true);
                return false;
            }
            authentication.setManagerPassword(password);
            showMessage("Manager password set. Continue to create the employee account.", false);
            return true;
        } catch (RuntimeException e) {
            showMessage("Could not set manager password: " + e.getMessage(), true);
            return false;
        } finally {
            Arrays.fill(password, '\0');
            Arrays.fill(confirmation, '\0');
            passwordField.setText("");
            confirmationField.setText("");
        }
    }

    // texts ng mga adobo, rice....
    private String summarizeItems(Order order) {
        Map<String, Integer> quantities = new LinkedHashMap<>();
        for (FoodItem item : order.getItems()) {
            quantities.put(item.getName(), quantities.getOrDefault(item.getName(), 0) + 1);
        }

        StringBuilder summary = new StringBuilder();
        for (Map.Entry<String, Integer> entry : quantities.entrySet()) {
            if (summary.length() > 0) {
                summary.append(", ");
            }
            summary.append(entry.getKey()).append(" x").append(entry.getValue());
        }
        return summary.toString();
    }

    // message, red if error
    private void showMessage(String message, boolean error) {
        messageLabel.setForeground(error ? new Color(160, 45, 35) : DesignHelper.LIGHT_BROWN);
        messageLabel.setText(message);
    }

    //  read-only na table model 
    private static DefaultTableModel createModel(Class<?>[] types, String... columns) {
        return createModel(types, -1, columns);
    }

    // may isang column na puwedeng i-edit (-1 = wala)
    private static DefaultTableModel createModel(Class<?>[] types, int editableColumn, String... columns) {
        return new DefaultTableModel(columns, 0) {
            // bawal iedit mga cell, maliban sa editableColumn
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == editableColumn;
            }

            // type of column
            @Override
            public Class<?> getColumnClass(int column) {
                return types[column];
            }
        };
    }
    
    private static class DescriptionRenderer extends javax.swing.JTextPane
        implements javax.swing.table.TableCellRenderer {
    DescriptionRenderer() {
        setEditable(false);
        setFocusable(false);
        setOpaque(true);
        setBorder(new EmptyBorder(2, 4, 2, 4));
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value,
            boolean isSelected, boolean hasFocus, int row, int column) {
        setText(value == null ? "" : value.toString());
        setFont(table.getFont());
        setForeground(isSelected ? table.getSelectionForeground() : table.getForeground());
        setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());

        javax.swing.text.SimpleAttributeSet attributes =
                new javax.swing.text.SimpleAttributeSet();
        javax.swing.text.StyleConstants.setAlignment(
                attributes, javax.swing.text.StyleConstants.ALIGN_CENTER
        );
        getStyledDocument().setParagraphAttributes(
                0, getDocument().getLength(), attributes, false
        );

        setSize(table.getColumnModel().getColumn(column).getWidth(), Short.MAX_VALUE);
        return this;
    }
}


    // naka-center at naka-wrap na text (isang item kada line)
private static class WrapRenderer extends javax.swing.JTextPane
        implements javax.swing.table.TableCellRenderer {

    WrapRenderer() {
        setEditable(false);
        setFocusable(false);
        setOpaque(true);
        setBorder(new EmptyBorder(2, 4, 2, 4));
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value,
            boolean isSelected, boolean hasFocus, int row, int column) {

        String items = value == null ? "" : value.toString().replace(", ", "\n");
        setText(items);
        setFont(table.getFont());
        setForeground(isSelected ? table.getSelectionForeground() : table.getForeground());
        setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());

        javax.swing.text.SimpleAttributeSet attributes =
                new javax.swing.text.SimpleAttributeSet();

        javax.swing.text.StyleConstants.setAlignment(
                attributes, javax.swing.text.StyleConstants.ALIGN_CENTER
        );

        getStyledDocument().setParagraphAttributes(
                0, getDocument().getLength(), attributes, false
        );

        setSize(table.getColumnModel().getColumn(column).getWidth(), Short.MAX_VALUE);

        return this;
    }
}

    // peso currency
    private static class PesoRenderer extends DefaultTableCellRenderer {
        PesoRenderer() {
            setHorizontalAlignment(SwingConstants.CENTER);
        }

        // cell text
        @Override
        protected void setValue(Object value) {
            setText(value instanceof Number
                    ? String.format("₱%.2f", ((Number) value).doubleValue())
                    : "");
        }
    }
}