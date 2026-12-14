package gui;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import models.FoodItem;
import models.Order;
import models.Table;
import services.MenuService;
import services.OrderService;
import services.FileService;

/** Displays the customer menu, shopping cart, table selection, and checkout. */
public class CustomerView extends JPanel {

    // dito nilalagay yung menu, cart, at mga table
    private List<FoodItem> menuItems = new ArrayList<>();
    private List<FoodItem> cartItems = new ArrayList<>();
    private List<Table> tables = new ArrayList<>();

    // mga panel na paglalagyan ng menu at cart
    private JPanel menuGrid, cartListPanel;

    // mga text field at label na ginagamit sa screen
    private JTextField searchField;
    private JLabel totalLabel, cartCountLabel;
    private JLabel tableInfoLabel, menuCountLabel;

    // dropdown para sa category at table selection
    private JComboBox<String> categoryBox;
    private JComboBox<Table> tableBox;
    private Table selectedTable;
    private boolean updatingTableBox;

    // action kapag pinindot yung Back to Home
    private Runnable backAction;

    // dito nilalagay kung may error sa pag-load ng menu o tables
    private String menuLoadError;
    private String tableLoadError;

    // setup ng buong customer screen
    public CustomerView(Runnable backAction) {
        this.backAction = backAction;

        // kunin muna yung menu at table information
        loadMenu();
        loadTables();

        setLayout(new BorderLayout());
        setBackground(DesignHelper.BG);

        // ilagay yung header at main content
        add(createHeader(), BorderLayout.NORTH);
        add(createMainContent(), BorderLayout.CENTER);

        // ipakita yung menu at initial cart
        refreshMenu();
        updateCart();
    }

    // kunin yung food menu mula sa menu.txt
    private void loadMenu() {
        menuItems.clear();
        menuLoadError = null;

        try {
            List<FoodItem> loaded = new MenuService().getMenu();

            if (loaded != null && !loaded.isEmpty()) {
                menuItems.addAll(loaded);
            } else {
                menuLoadError = "menu.txt is empty.";
            }

        } catch (RuntimeException e) {
            menuLoadError = e.getMessage();
        }
    }

    // kunin yung listahan ng tables mula sa tables.txt
    private void loadTables() {
        try {
            tables = new FileService().loadTables();
            tableLoadError = null;

        } catch (RuntimeException e) {
            tables.clear();
            tableLoadError = e.getMessage();
        }
    }

    // irefresh yung menu at tables
    void refreshData() {
        loadMenu();
        refreshTables();
        refreshMenu();
    }

    // irefresh yung listahan ng tables
    void refreshTables() {
        loadTables();

        if (tableBox != null) {
            updatingTableBox = true;
            tableBox.removeAllItems();
            selectedTable = null;

            // ilagay lahat ng tables sa dropdown
            for (Table table : tables) {
                tableBox.addItem(table);

                if (!table.isOccupied() && selectedTable == null) {
                    selectedTable = table;
                }
            }

            // piliin yung unang available na table
            tableBox.setSelectedItem(selectedTable);
            updatingTableBox = false;

            updateTableInfo();
            tableBox.repaint();
        }
    }

    // gumawa ng header
    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(DesignHelper.BROWN);
        header.setBorder(new EmptyBorder(18, 25, 18, 25));

        JPanel brandPanel = new JPanel();
        brandPanel.setLayout(new BoxLayout(
                brandPanel, BoxLayout.Y_AXIS
        ));
        brandPanel.setBackground(DesignHelper.BROWN);

        // pangalan ng restaurant
        brandPanel.add(DesignHelper.createLabel(
                "PAMANA RESTAURANT",
                DesignHelper.titleFont(),
                DesignHelper.GOLD
        ));

        brandPanel.add(Box.createVerticalStrut(5));

        // short description ng restaurant
        brandPanel.add(DesignHelper.createLabel(
                "A Taste of Filipino Heritage",
                DesignHelper.normalFont(),
                DesignHelper.CREAM
        ));

        JPanel actions = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 8, 0)
        );
        actions.setOpaque(false);

        JButton refreshButton = DesignHelper.createButton(
                "Refresh Menu & Tables"
        );
        refreshButton.addActionListener(e -> refreshData());

        // button para bumalik sa home screen
        JButton backButton = DesignHelper.createButton("Back to Home");

        backButton.addActionListener(e -> {
            if (backAction != null) {
                backAction.run();
            }
        });

        actions.add(refreshButton);
        actions.add(backButton);

        header.add(brandPanel, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);

        return header;
    }

    // pinagsasama yung menu panel at cart panel
    private JPanel createMainContent() {
        JPanel main = new JPanel(new BorderLayout(15, 15));
        main.setBackground(DesignHelper.BG);
        main.setBorder(new EmptyBorder(15, 15, 15, 15));

        main.add(createMenuPanel(), BorderLayout.CENTER);
        main.add(createCartPanel(), BorderLayout.EAST);

        return main;
    }

    // gumawa ng panel kung saan makikita yung menu
    private JPanel createMenuPanel() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBackground(DesignHelper.BG);

        // dito nakalagay yung title, table selection, search, at category
        JPanel topPanel = new JPanel();
        topPanel.setLayout(new BoxLayout(
                topPanel, BoxLayout.Y_AXIS
        ));
        topPanel.setBackground(DesignHelper.BG);

        JLabel menuTitle = DesignHelper.createLabel(
                "Our Menu",
                DesignHelper.titleFont(),
                DesignHelper.BROWN
        );

        JLabel subtitle = DesignHelper.createLabel(
                "Choose your favorite Filipino dishes.",
                DesignHelper.normalFont(),
                DesignHelper.LIGHT_BROWN
        );

        menuTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        topPanel.add(menuTitle);
        topPanel.add(Box.createVerticalStrut(5));
        topPanel.add(subtitle);
        topPanel.add(Box.createVerticalStrut(15));

        // dito pipili kung saang table uupo yung customer
        JLabel tableLabel = DesignHelper.createLabel(
                "Select Table:",
                DesignHelper.headingFont(),
                DesignHelper.BROWN
        );

        tableBox = new JComboBox<>();
        tableBox.setFont(DesignHelper.normalFont());

        // mas malapad para mabasa ang buong table information
        tableBox.setPreferredSize(new Dimension(390, 40));
        tableBox.setMinimumSize(new Dimension(390, 40));
        tableBox.setMaximumSize(new Dimension(390, 40));

        tableBox.setRenderer(new TableRenderer());

        // label para sa details ng napiling table
        tableInfoLabel = DesignHelper.createLabel(
                "",
                DesignHelper.normalFont(),
                DesignHelper.LIGHT_BROWN
        );

        JPanel tablePanel = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 10, 0)
        );
        tablePanel.setBackground(DesignHelper.BG);
        tablePanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        tablePanel.add(tableLabel);
        tablePanel.add(tableBox);

        topPanel.add(tablePanel);
        topPanel.add(Box.createVerticalStrut(5));

        tableInfoLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        topPanel.add(tableInfoLabel);
        topPanel.add(Box.createVerticalStrut(15));

        // ilagay lahat ng tables sa dropdown
        updatingTableBox = true;

        for (Table table : tables) {
            tableBox.addItem(table);

            if (!table.isOccupied() && selectedTable == null) {
                selectedTable = table;
            }
        }

        tableBox.setSelectedItem(selectedTable);
        updatingTableBox = false;

        // iupdate yung selected table kapag may pinili
        tableBox.addActionListener(e -> {
            if (updatingTableBox) {
                return;
            }

            Object selectedItem = tableBox.getSelectedItem();

            if (selectedItem instanceof Table) {
                Table table = (Table) selectedItem;

                // hindi pwedeng pumili ng occupied na table
                if (table.isOccupied()) {
                    JOptionPane.showMessageDialog(
                            this,
                            "This table is occupied. Please select another table.",
                            "Table Selection",
                            JOptionPane.WARNING_MESSAGE
                    );

                    updatingTableBox = true;
                    tableBox.setSelectedItem(selectedTable);
                    updatingTableBox = false;
                    return;
                }

                selectedTable = table;
                updateTableInfo();
            }
        });

        // search field
        searchField = new JTextField();
        searchField.setFont(DesignHelper.normalFont());
        searchField.setBorder(new CompoundBorder(
                DesignHelper.roundedBorder(DesignHelper.GOLD),
                new EmptyBorder(10, 12, 10, 12)
        ));
        searchField.setToolTipText("Search menu");

        // search button
        JButton searchButton = new JButton("🔍");
        searchButton.setFont(new Font("SansSerif", Font.PLAIN, 16));
        searchButton.setToolTipText("Search menu");
        searchButton.setFocusPainted(false);
        searchButton.setCursor(
                Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        );
        searchButton.setBackground(DesignHelper.CREAM);
        searchButton.setForeground(DesignHelper.BROWN);
        searchButton.setBorder(new CompoundBorder(
                DesignHelper.roundedBorder(DesignHelper.GOLD),
                new EmptyBorder(6, 10, 6, 10)
        ));
        searchButton.addActionListener(e -> refreshMenu());

        JPanel searchInputPanel = new JPanel(
                new BorderLayout(5, 0)
        );
        searchInputPanel.setBackground(DesignHelper.BG);
        searchInputPanel.add(searchField, BorderLayout.CENTER);
        searchInputPanel.add(searchButton, BorderLayout.EAST);

        // mga pagpipilian para ma-filter yung menu
        categoryBox = new JComboBox<>(new String[]{
                "All", "Ulam", "Rice", "Juice",
                "Soft Drinks", "Desserts"
        });

        categoryBox.setFont(DesignHelper.normalFont());

        // fixed yung lapad para hindi lumaki kapag nagpapalit ng category
        Dimension categorySize = new Dimension(130, 38);
        categoryBox.setPreferredSize(categorySize);
        categoryBox.setMinimumSize(categorySize);
        categoryBox.setMaximumSize(categorySize);

        JPanel searchPanel = new JPanel(
                new BorderLayout(10, 10)
        );
        searchPanel.setBackground(DesignHelper.BG);
        searchPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        searchPanel.add(searchInputPanel, BorderLayout.CENTER);
        searchPanel.add(categoryBox, BorderLayout.EAST);

        topPanel.add(searchPanel);
        topPanel.add(Box.createVerticalStrut(10));

        // bilang ng menu items na kasalukuyang nakikita
        menuCountLabel = DesignHelper.createLabel(
                "0 menu items displayed",
                DesignHelper.normalFont(),
                DesignHelper.LIGHT_BROWN
        );

        JPanel countPanel = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 0, 0)
        );
        countPanel.setBackground(DesignHelper.BG);
        countPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        countPanel.add(menuCountLabel);

        topPanel.add(countPanel);

        // dito ilalagay yung food cards
        menuGrid = new MenuGridPanel();
        menuGrid.setBackground(DesignHelper.BG);
        menuGrid.setBorder(new EmptyBorder(5, 5, 5, 5));

        // lagyan ng scroll para makita pa rin yung ibang menu items
        JScrollPane scrollPane = new JScrollPane(menuGrid);
        scrollPane.setBorder(null);
        scrollPane.setHorizontalScrollBarPolicy(
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
        );
        scrollPane.setVerticalScrollBarPolicy(
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED
        );
        scrollPane.getViewport().setBackground(DesignHelper.BG);
        scrollPane.getVerticalScrollBar().setUnitIncrement(18);

        // ayusin yung bilang ng columns kapag nagbago ang lapad ng screen
        scrollPane.getViewport().addComponentListener(
                new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                updateMenuColumns(scrollPane.getViewport().getWidth());
            }
        });

        panel.add(topPanel, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);

        // irefresh yung menu habang nagta-type sa search field
        searchField.getDocument().addDocumentListener(
                new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                refreshMenu();
            }

            public void removeUpdate(DocumentEvent e) {
                refreshMenu();
            }

            public void changedUpdate(DocumentEvent e) {
                refreshMenu();
            }
        });

        // irefresh din yung menu kapag nagpalit ng category
        categoryBox.addActionListener(e -> refreshMenu());

        updateTableInfo();

        return panel;
    }

    // automatic na ina-adjust yung columns base sa lapad ng menu
    private void updateMenuColumns(int width) {
        if (menuGrid == null || width <= 0) {
            return;
        }

        int minimumCardWidth = 185;
        int gap = 10;

        int columns = (width + gap) / (minimumCardWidth + gap);

        // hanggang apat na cards lang bawat row
        columns = Math.max(1, Math.min(4, columns));

        GridLayout layout = (GridLayout) menuGrid.getLayout();

        if (layout.getColumns() != columns) {
            layout.setColumns(columns);
            menuGrid.revalidate();
            menuGrid.repaint();
        }
    }

    // panel na sumusunod sa lapad ng scroll area
    private class MenuGridPanel extends JPanel implements Scrollable {

        public MenuGridPanel() {
            setLayout(new GridLayout(0, 4, 10, 12));
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return new Dimension(700, 400);
        }

        @Override
        public int getScrollableUnitIncrement(
                Rectangle visibleRect,
                int orientation,
                int direction) {
            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(
                Rectangle visibleRect,
                int orientation,
                int direction) {
            return Math.max(18, visibleRect.height - 18);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    // ipakita yung details ng napiling table
    private void updateTableInfo() {
        if (tableInfoLabel == null) {
            return;
        }

        // ipakita ito kapag walang table na available
        if (selectedTable == null) {
            tableInfoLabel.setText(
                    tableLoadError == null
                    ? "No available tables."
                    : "Unable to load tables: " + tableLoadError
            );
        } else {
            // ipakita yung number, capacity, at status ng table
            tableInfoLabel.setText(
                    "Selected Table " + selectedTable.getTableNumber()
                    + " | Capacity: " + selectedTable.getCapacity()
                    + " persons | Available"
            );
        }
    }

    // renderer para makita ang status at drawing ng table sa dropdown
    private class TableRenderer extends JLabel
            implements ListCellRenderer<Table> {

        public TableRenderer() {
            setOpaque(true);
            setBorder(new EmptyBorder(8, 10, 8, 10));
        }

        @Override
        public Component getListCellRendererComponent(
                JList<? extends Table> list,
                Table table,
                int index,
                boolean isSelected,
                boolean cellHasFocus) {

            if (table != null) {
                String status = table.isOccupied()
                        ? "OCCUPIED"
                        : "AVAILABLE";

                setText(
                        "Table " + table.getTableNumber()
                        + "     |     " + table.getCapacity() + " seats"
                        + "     |     " + status
                );

                setIcon(new TableChairIcon(
                        table.getCapacity(), table.isOccupied()
                ));

            } else {
                setText("No tables available");
                setIcon(null);
            }

            setFont(DesignHelper.normalFont());

            // panatilihin ang hover at selected effect
            if (isSelected) {
                setBackground(DesignHelper.GOLD);
            } else {
                setBackground(DesignHelper.CREAM);
            }

            setForeground(DesignHelper.BROWN);

            return this;
        }
    }

    // drawing ng table at chairs base sa capacity
    private class TableChairIcon implements Icon {

        private int seats;
        private boolean occupied;

        public TableChairIcon(int seats, boolean occupied) {
            this.seats = Math.max(0, seats);
            this.occupied = occupied;
        }

        @Override
        public int getIconWidth() {
            return 68;
        }

        @Override
        public int getIconHeight() {
            return 68;
        }

        @Override
        public void paintIcon(
                Component component,
                Graphics graphics,
                int x,
                int y) {

            Graphics2D g2 = (Graphics2D) graphics.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            int centerX = x + 34;
            int centerY = y + 34;

            // kulay ng table base sa status nito
            g2.setColor(occupied
                    ? DesignHelper.DARK_BROWN
                    : DesignHelper.LIGHT_BROWN);

            // laki ng table base sa bilang ng seats
            int tableWidth;
            int tableHeight;

            if (seats <= 1) {
                tableWidth = 18;
                tableHeight = 18;
            } else if (seats <= 2) {
                tableWidth = 23;
                tableHeight = 20;
            } else if (seats <= 4) {
                tableWidth = 27;
                tableHeight = 25;
            } else if (seats <= 6) {
                tableWidth = 34;
                tableHeight = 25;
            } else {
                tableWidth = 38;
                tableHeight = 28;
            }

            // drawing ng table
            g2.fillRoundRect(
                    centerX - tableWidth / 2,
                    centerY - tableHeight / 2,
                    tableWidth,
                    tableHeight,
                    5,
                    5
            );

            // kulay ng mga upuan
            // dark brown para visible pa rin kahit naka-hover
            g2.setColor(DesignHelper.DARK_BROWN);

            // iguhit ang eksaktong bilang ng chairs base sa capacity
            if (seats == 1) {
                drawChair(g2, centerX, centerY - 21);
            } else if (seats == 2) {
                drawChair(g2, centerX, centerY - 21);
                drawChair(g2, centerX, centerY + 21);
            } else if (seats == 4) {
                drawChair(g2, centerX, centerY - 21);
                drawChair(g2, centerX + 21, centerY);
                drawChair(g2, centerX, centerY + 21);
                drawChair(g2, centerX - 21, centerY);
            } else if (seats == 6) {
                drawChair(g2, centerX - 13, centerY - 22);
                drawChair(g2, centerX + 13, centerY - 22);
                drawChair(g2, centerX + 22, centerY);
                drawChair(g2, centerX + 13, centerY + 22);
                drawChair(g2, centerX - 13, centerY + 22);
                drawChair(g2, centerX - 22, centerY);
            } else if (seats >= 8) {
                drawChair(g2, centerX - 13, centerY - 23);
                drawChair(g2, centerX + 13, centerY - 23);
                drawChair(g2, centerX + 23, centerY - 13);
                drawChair(g2, centerX + 23, centerY + 13);
                drawChair(g2, centerX + 13, centerY + 23);
                drawChair(g2, centerX - 13, centerY + 23);
                drawChair(g2, centerX - 23, centerY + 13);
                drawChair(g2, centerX - 23, centerY - 13);
            }

            g2.dispose();
        }

        // gumawa ng isang chair
        private void drawChair(Graphics2D g2, int x, int y) {
            g2.fillRoundRect(
                    x - 4,
                    y - 4,
                    8,
                    8,
                    2,
                    2
            );
        }
    }

    // gumawa ng cart panel sa kanang side
    private JPanel createCartPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(DesignHelper.CREAM);
        panel.setBorder(new CompoundBorder(
                DesignHelper.roundedBorder(DesignHelper.GOLD),
                new EmptyBorder(18, 18, 18, 18)
        ));
        panel.setPreferredSize(new Dimension(350, 0));

        // header ng cart at bilang ng items
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(
                header, BoxLayout.Y_AXIS
        ));
        header.setBackground(DesignHelper.CREAM);

        header.add(DesignHelper.createLabel(
                "Your Cart",
                DesignHelper.titleFont(),
                DesignHelper.BROWN
        ));

        cartCountLabel = DesignHelper.createLabel(
                "0 item(s)",
                DesignHelper.normalFont(),
                DesignHelper.LIGHT_BROWN
        );

        header.add(Box.createVerticalStrut(5));
        header.add(cartCountLabel);

        // dito ipapakita yung mga pagkaing nasa cart
        cartListPanel = new JPanel();
        cartListPanel.setLayout(new BoxLayout(
                cartListPanel, BoxLayout.Y_AXIS
        ));
        cartListPanel.setBackground(DesignHelper.CREAM);

        JScrollPane cartScroll = new JScrollPane(cartListPanel);
        cartScroll.setBorder(null);
        cartScroll.setHorizontalScrollBarPolicy(
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
        );
        cartScroll.setVerticalScrollBarPolicy(
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED
        );
        cartScroll.getViewport().setBackground(DesignHelper.CREAM);
        cartScroll.getVerticalScrollBar().setUnitIncrement(12);

        // dito nakalagay yung total at cart buttons
        JPanel bottom = new JPanel();
        bottom.setLayout(new BoxLayout(
                bottom, BoxLayout.Y_AXIS
        ));
        bottom.setBackground(DesignHelper.CREAM);

        totalLabel = DesignHelper.createLabel(
                "Total: ₱0.00",
                DesignHelper.headingFont(),
                DesignHelper.BROWN
        );

        JButton clearButton = DesignHelper.createButton("Clear Cart");
        JButton checkoutButton = DesignHelper.createButton("Checkout");

        // alisin lahat ng items kapag pinindot ang clear cart
        clearButton.addActionListener(e -> {
            cartItems.clear();
            updateCart();
        });

        // ipakita yung order summary kapag nag-checkout
        checkoutButton.addActionListener(e -> checkout());

        bottom.add(totalLabel);
        bottom.add(Box.createVerticalStrut(15));
        bottom.add(clearButton);
        bottom.add(Box.createVerticalStrut(10));
        bottom.add(checkoutButton);

        panel.add(header, BorderLayout.NORTH);
        panel.add(cartScroll, BorderLayout.CENTER);
        panel.add(bottom, BorderLayout.SOUTH);

        return panel;
    }

    // ipakita yung mga pagkain base sa search at category
    private void refreshMenu() {
        if (menuGrid == null || searchField == null) {
            return;
        }

        // linisin muna yung dating menu cards
        menuGrid.removeAll();

        // ibalik sa grid layout bago maglagay ng cards
        menuGrid.setLayout(new GridLayout(
                0,
                getMenuColumnCount(),
                10,
                12
        ));

        // ipakita ang message kapag walang menu na na-load
        if (menuItems.isEmpty()) {
            showMenuMessage(
                    menuLoadError == null
                    ? "No menu items found."
                    : "Unable to load menu: " + menuLoadError
            );

            menuCountLabel.setText("0 menu items displayed");
            menuGrid.revalidate();
            menuGrid.repaint();
            return;
        }

        // kunin yung hinahanap na text at napiling category
        String search = searchField.getText().trim().toLowerCase();
        String category = (String) categoryBox.getSelectedItem();

        int count = 0;

        // icheck isa-isa kung pasok yung pagkain sa search at category
        for (FoodItem item : menuItems) {
            if (item == null || !item.isAvailable()) {
                continue;
            }

            String name = item.getName() == null
                    ? "" : item.getName();

            String description = item.getDescription() == null
                    ? "" : item.getDescription();

            if (!(name + " " + description)
                    .toLowerCase().contains(search)
                    || !matchesCategory(item, category)) {
                continue;
            }

            // gumawa ng food card para sa bawat pasok na item
            menuGrid.add(new FoodPanel(
                    name,
                    description,
                    item.getPrice(),
                    () -> addToCart(item)
            ));

            count++;
        }

        // iupdate yung bilang ng menu items na ipinapakita
        menuCountLabel.setText(
                count + " menu items displayed"
        );

        // magpakita ng message kapag walang nakita
        if (count == 0) {
            showMenuMessage("No matching menu items found.");
            return;
        }

        menuGrid.revalidate();
        menuGrid.repaint();
    }

    // kunin yung bilang ng columns base sa lapad ng menu
    private int getMenuColumnCount() {
        int width = menuGrid.getWidth();

        if (width <= 0) {
            return 4;
        }

        int columns = (width + 10) / 195;

        return Math.max(1, Math.min(4, columns));
    }

    // magpakita ng message sa menu area
    private void showMenuMessage(String message) {
        menuGrid.setLayout(new BorderLayout());

        JLabel label = new JLabel(message);
        label.setForeground(DesignHelper.BROWN);
        label.setBorder(new EmptyBorder(10, 5, 10, 5));

        menuGrid.add(label, BorderLayout.NORTH);
        menuGrid.revalidate();
        menuGrid.repaint();
    }

    // icheck kung kabilang yung pagkain sa napiling category
    private boolean matchesCategory(
            FoodItem item, String category) {

        if (category == null || category.equals("All")) {
            return true;
        }

        String name = item.getName().toLowerCase();

        switch (category) {
            case "Rice":
                return name.contains("rice");

            case "Juice":
                return name.contains("juice");

            case "Soft Drinks":
                return name.contains("coke")
                        || name.contains("cola")
                        || name.contains("sprite")
                        || name.contains("royal")
                        || name.contains("mountain dew")
                        || name.contains("pepsi")
                        || name.contains("iced tea");

            case "Desserts":
                return name.contains("halo")
                        || name.contains("leche flan")
                        || name.contains("maja")
                        || name.contains("turon")
                        || name.contains("banana cue")
                        || name.contains("ube")
                        || name.contains("puto")
                        || name.contains("kutsinta")
                        || name.contains("mango float")
                        || name.contains("gulaman");

            // yung mga hindi kasama sa ibang category ay ituturing na ulam
            case "Ulam":
                return !matchesCategory(item, "Rice")
                        && !matchesCategory(item, "Juice")
                        && !matchesCategory(item, "Soft Drinks")
                        && !matchesCategory(item, "Desserts");

            default:
                return true;
        }
    }

    // idagdag yung napiling pagkain sa cart
    private void addToCart(FoodItem item) {
        if (item != null) {
            cartItems.add(item);
            updateCart();
        }
    }

    // iupdate yung laman, quantity, at total ng cart
    private void updateCart() {
        if (cartListPanel == null) {
            return;
        }

        // alisin muna yung dating laman ng cart display
        cartListPanel.removeAll();

        // gamitin yung ID para malaman kung ilang beses naidagdag ang item
        Map<Integer, Integer> quantities = new LinkedHashMap<>();
        Map<Integer, FoodItem> uniqueItems = new LinkedHashMap<>();

        for (FoodItem item : cartItems) {
            int id = item.getId();

            uniqueItems.put(id, item);
            quantities.put(
                    id,
                    quantities.getOrDefault(id, 0) + 1
            );
        }

        double total = 0;

        // ipakita ito kapag wala pang laman yung cart
        if (cartItems.isEmpty()) {
            JLabel emptyLabel = DesignHelper.createLabel(
                    "Your cart is empty.",
                    DesignHelper.normalFont(),
                    DesignHelper.LIGHT_BROWN
            );

            emptyLabel.setBorder(
                    new EmptyBorder(15, 5, 15, 5)
            );
            cartListPanel.add(emptyLabel);
        }

        // ipakita yung bawat unique item at quantity
        for (FoodItem item : uniqueItems.values()) {
            int id = item.getId();
            int quantity = quantities.get(id);

            // kunin yung subtotal ng item at idagdag sa total
            double subtotal = item.getPrice() * quantity;
            total += subtotal;

            JPanel itemPanel = new JPanel(
                    new BorderLayout(10, 5)
            );
            itemPanel.setBackground(DesignHelper.CREAM);
            itemPanel.setBorder(new CompoundBorder(
                    new MatteBorder(
                            0, 0, 1, 0, DesignHelper.GOLD
                    ),
                    new EmptyBorder(10, 5, 10, 5)
            ));

            itemPanel.setPreferredSize(
                    new Dimension(300, 65)
            );
            itemPanel.setMinimumSize(
                    new Dimension(250, 65)
            );
            itemPanel.setMaximumSize(
                    new Dimension(Integer.MAX_VALUE, 65)
            );

            // ipakita yung pangalan, quantity, at price
            JPanel details = new JPanel();
            details.setLayout(new BoxLayout(
                    details, BoxLayout.Y_AXIS
            ));
            details.setBackground(DesignHelper.CREAM);

            details.add(DesignHelper.createLabel(
                    item.getName() + " x" + quantity,
                    DesignHelper.normalFont(),
                    DesignHelper.BROWN
            ));

            details.add(Box.createVerticalStrut(4));

            details.add(DesignHelper.createLabel(
                    String.format(
                            "₱%.2f each | Subtotal: ₱%.2f",
                            item.getPrice(), subtotal
                    ),
                    DesignHelper.smallFont(),
                    DesignHelper.LIGHT_BROWN
            ));

            // button para alisin yung item sa cart
            JButton removeButton = new JButton("Remove");
            removeButton.setFont(DesignHelper.smallFont());
            removeButton.setForeground(DesignHelper.BROWN);
            removeButton.setBackground(DesignHelper.CREAM);
            removeButton.setFocusPainted(false);
            removeButton.setCursor(
                    Cursor.getPredefinedCursor(
                            Cursor.HAND_CURSOR
                    )
            );
            removeButton.setPreferredSize(
                    new Dimension(82, 30)
            );
            removeButton.setMinimumSize(
                    new Dimension(82, 30)
            );
            removeButton.setMaximumSize(
                    new Dimension(82, 30)
            );

            // alisin lahat ng kaparehong item kapag pinindot
            removeButton.addActionListener(e -> {
                cartItems.removeIf(
                        cartItem -> cartItem.getId() == id
                );
                updateCart();
            });

            itemPanel.add(details, BorderLayout.CENTER);
            itemPanel.add(removeButton, BorderLayout.EAST);

            cartListPanel.add(itemPanel);
        }

        // iupdate yung bilang ng items at total price
        cartCountLabel.setText(
                cartItems.size() + " item(s)"
        );

        totalLabel.setText(
                String.format("Total: ₱%.2f", total)
        );

        cartListPanel.revalidate();
        cartListPanel.repaint();
    }

    // i-check yung cart at ipakita yung order summary
    private void checkout() {

        // hindi makakapag-checkout kapag walang laman yung cart
        if (cartItems.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Your cart is empty.",
                    "Cart",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        // kunin yung napiling table
        Table selectedTable = this.selectedTable;

        // kailangan munang pumili ng table
        if (selectedTable == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please select a table first.",
                    "Table Selection",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        // hindi pwedeng gamitin yung occupied na table
        if (selectedTable.isOccupied()) {
            JOptionPane.showMessageDialog(
                    this,
                    "This table is occupied. Please select another table.",
                    "Table Selection",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        try {
            OrderService orderService = new OrderService();

            Order order = orderService.createOrder(
                    selectedTable.getTableNumber(),
                    new ArrayList<>(cartItems)
            );

            try {
                if (!new FileService().setTableOccupied(
                        selectedTable.getTableNumber(), true
                )) {
                    throw new IllegalStateException(
                            "The selected table was already taken."
                    );
                }

            } catch (RuntimeException e) {
                try {
                    orderService.deleteOrder(order.getId());
                } catch (RuntimeException rollbackError) {
                    e.addSuppressed(rollbackError);
                }

                throw e;
            }

            selectedTable.setOccupied(true);

            for (Table table : tables) {
                if (table.getTableNumber()
                        == selectedTable.getTableNumber()) {
                    table.setOccupied(true);
                    break;
                }
            }

            refreshTables();
            cartItems.clear();
            updateCart();

            JOptionPane.showMessageDialog(
                    this,
                    "Order #" + order.getId() + " saved successfully.\n\n"
                    + "Table: " + selectedTable.getTableNumber()
                    + "\nItems: " + order.getItems().size()
                    + "\nTotal: ₱" + String.format("%.2f", order.getTotal()),
                    "Pamana Restaurant",
                    JOptionPane.INFORMATION_MESSAGE
            );

        } catch (RuntimeException e) {
            String message = e.getMessage();

            if (message == null || message.isEmpty()) {
                message = "Please check your order and try again.";
            }

            if (e.getSuppressed().length > 0) {
                message += "\nThe saved order could not be rolled back.";
            }

            JOptionPane.showMessageDialog(
                    this,
                    "The order could not be completed: " + message,
                    "Checkout Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }
}