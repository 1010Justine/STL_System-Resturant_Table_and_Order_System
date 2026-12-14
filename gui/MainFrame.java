package gui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

/** Hosts the welcome, customer, and employee screens in a card-based window. */
public class MainFrame extends JFrame {

    // mga kulay na ginagamit sa pamana restaurant
    private final Color BROWN = new Color(48, 37, 29);
    private final Color DARK_BROWN = new Color(35, 27, 22);
    private final Color GOLD = new Color(201, 166, 107);
    private final Color CREAM = new Color(245, 232, 213);
    private final Color LIGHT_BROWN = new Color(112, 85, 63);

    // ginagamit para makapagpalit ng screen
    private CardLayout cardLayout;
    private JPanel mainPanel;
    private StaffView staffView;
    private CustomerView customerView;
    private EmployeeLoginView employeeLoginView;

    public MainFrame() {

        setTitle("Pamana Restaurant");
        setSize(1100, 700);
        setMinimumSize(new Dimension(950, 600));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        // lalagyan ng lahat ng screen
        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);

        // idagdag yung welcome screen
        mainPanel.add(createWelcomePanel(), "WELCOME");

        employeeLoginView = new EmployeeLoginView(
                () -> cardLayout.show(mainPanel, "WELCOME"),
                this::showEmployeeManagement
        );
        mainPanel.add(employeeLoginView, "EMPLOYEE_LOGIN");

        add(mainPanel);

        // unang ipapakita kapag binuksan ang program
        cardLayout.show(mainPanel, "WELCOME");
    }

    // gumawa ng welcome screen ng restaurant
    private JPanel createWelcomePanel() {

        JPanel welcomePanel = new BackgroundPanel();
        welcomePanel.setLayout(new BorderLayout());

        // main content na nasa gitna ng screen
        JPanel centerPanel = new JPanel();
        centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.Y_AXIS));
        centerPanel.setOpaque(false);
        centerPanel.setBorder(new EmptyBorder(30, 40, 30, 40));

        // heading sa taas ng restaurant name
        JLabel headingLabel = new JLabel("RESTAURANT MANAGEMENT SYSTEM");
        headingLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        headingLabel.setForeground(GOLD);
        headingLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // pangalan ng restaurant
        JLabel nameLabel = new JLabel("PAMANA");
        nameLabel.setFont(new Font("Serif", Font.BOLD, 58));
        nameLabel.setForeground(CREAM);
        nameLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // text sa ilalim ng restaurant name
        JLabel restaurantLabel = new JLabel("RESTAURANT");
        restaurantLabel.setFont(new Font("Serif", Font.PLAIN, 22));
        restaurantLabel.setForeground(GOLD);
        restaurantLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // tagline ng restaurant
        JLabel taglineLabel = new JLabel("A Taste of Filipino Heritage");
        taglineLabel.setFont(new Font("Serif", Font.ITALIC, 18));
        taglineLabel.setForeground(CREAM);
        taglineLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // welcome message para sa mga gagamit
        JLabel welcomeLabel = new JLabel("Welcome to Pamana Restaurant");
        welcomeLabel.setFont(new Font("SansSerif", Font.PLAIN, 15));
        welcomeLabel.setForeground(CREAM);
        welcomeLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // mga button para makapili ng screen
        JButton customerButton = createStyledButton("CUSTOMER");
        JButton employeeButton = createStyledButton("EMPLOYEE");

        customerButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        employeeButton.setAlignmentX(Component.CENTER_ALIGNMENT);

        // pumunta sa customer screen kapag pinindot
        customerButton.addActionListener(e -> {
            showCustomer();
        });

        // pumunta sa employee screen kapag pinindot
        employeeButton.addActionListener(e -> {
            cardLayout.show(mainPanel, "EMPLOYEE_LOGIN");
        });

        // ayusin yung pagkakasunod-sunod at pagitan ng mga component
        centerPanel.add(Box.createVerticalGlue());
        centerPanel.add(headingLabel);
        centerPanel.add(Box.createVerticalStrut(18));
        centerPanel.add(nameLabel);
        centerPanel.add(Box.createVerticalStrut(2));
        centerPanel.add(restaurantLabel);
        centerPanel.add(Box.createVerticalStrut(15));
        centerPanel.add(taglineLabel);
        centerPanel.add(Box.createVerticalStrut(35));
        centerPanel.add(welcomeLabel);
        centerPanel.add(Box.createVerticalStrut(30));
        centerPanel.add(customerButton);
        centerPanel.add(Box.createVerticalStrut(15));
        centerPanel.add(employeeButton);
        centerPanel.add(Box.createVerticalGlue());

        welcomePanel.add(centerPanel, BorderLayout.CENTER);

        // text na makikita sa pinakababa ng screen
        JLabel footerLabel = new JLabel(
                "TRADITION  •  FLAVOR  •  FILIPINO HERITAGE",
                SwingConstants.CENTER
        );

        footerLabel.setFont(new Font("SansSerif", Font.BOLD, 11));
        footerLabel.setForeground(GOLD);
        footerLabel.setBorder(new EmptyBorder(15, 10, 20, 10));

        welcomePanel.add(footerLabel, BorderLayout.SOUTH);

        return welcomePanel;
    }

    private void showCustomer() {
        if (customerView == null) {
            customerView = new CustomerView(
                    () -> cardLayout.show(mainPanel, "WELCOME")
            );
            mainPanel.add(customerView, "CUSTOMER");
        } else {
            customerView.refreshData();
        }
        cardLayout.show(mainPanel, "CUSTOMER");
    }

    private void showEmployeeManagement() {
        if (staffView == null) {
            staffView = new StaffView(
                    () -> cardLayout.show(mainPanel, "WELCOME"),
                    this::refreshCustomerTables
            );
            mainPanel.add(staffView, "EMPLOYEE");
        } else {
            staffView.refreshOrders();
        }
        cardLayout.show(mainPanel, "EMPLOYEE");
    }

    private void refreshCustomerTables() {
        if (customerView != null) {
            customerView.refreshTables();
        }
    }

    // gumawa ng button na may sariling design at hover effect
    private JButton createStyledButton(String text) {

        JButton button = new JButton(text);

        button.setFont(new Font("SansSerif", Font.BOLD, 14));
        button.setForeground(CREAM);
        button.setBackground(LIGHT_BROWN);

        button.setPreferredSize(new Dimension(240, 52));
        button.setMinimumSize(new Dimension(240, 52));
        button.setMaximumSize(new Dimension(240, 52));

        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setOpaque(true);

        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(GOLD, 1),
                new EmptyBorder(12, 25, 12, 25)
        ));

        // palitan yung kulay kapag tinapat yung mouse sa button
        button.addMouseListener(new java.awt.event.MouseAdapter() {

            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                button.setBackground(GOLD);
                button.setForeground(DARK_BROWN);
                button.setCursor(new Cursor(Cursor.HAND_CURSOR));
            }

            // ibalik yung dating kulay kapag inalis yung mouse
            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                button.setBackground(LIGHT_BROWN);
                button.setForeground(CREAM);
                button.setCursor(new Cursor(Cursor.DEFAULT_CURSOR));
            }
        });

        return button;
    }

    // panel na may background design
    /** Paints the restaurant's shared decorative gradient background. */
    private class BackgroundPanel extends JPanel {

        @Override
        protected void paintComponent(Graphics g) {

            super.paintComponent(g);

            Graphics2D graphics = (Graphics2D) g.create();

            // gawing mas smooth yung mga design
            graphics.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            // gumawa ng gradient background gamit ang dalawang kulay
            GradientPaint gradient = new GradientPaint(
                    0, 0, DARK_BROWN,
                    getWidth(), getHeight(), BROWN
            );

            graphics.setPaint(gradient);
            graphics.fillRect(0, 0, getWidth(), getHeight());

            // mga bilog na dagdag design sa background
            graphics.setColor(new Color(201, 166, 107, 25));
            graphics.fillOval(getWidth() - 250, -100, 350, 350);

            graphics.setColor(new Color(201, 166, 107, 15));
            graphics.fillOval(-150, getHeight() - 220, 300, 300);

            // maliit na linya sa taas ng background
            graphics.setColor(new Color(201, 166, 107, 100));
            graphics.fillRect(getWidth() / 2 - 60, 0, 120, 2);

            graphics.dispose();
        }
    }

}