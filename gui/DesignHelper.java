package gui;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.*;
import javax.swing.border.*;

/** Centralizes shared colors, fonts, borders, and Swing component styling. */
public class DesignHelper {

    // mga kulay na ginagamit sa pamana restaurant
    public static final Color BROWN = new Color(48, 37, 29);
    public static final Color DARK_BROWN = new Color(35, 27, 22);
    public static final Color GOLD = new Color(201, 166, 107);
    public static final Color CREAM = new Color(245, 232, 213);
    public static final Color LIGHT_BROWN = new Color(112, 85, 63);
    public static final Color WHITE = Color.WHITE;
    public static final Color BG = new Color(250, 247, 242);

    // font na ginagamit para sa main title
    public static Font titleFont() {
        return new Font("Serif", Font.BOLD, 28);
    }

    // font para sa mga heading
    public static Font headingFont() {
        return new Font("SansSerif", Font.BOLD, 18);
    }

    // normal na font para sa mga text
    public static Font normalFont() {
        return new Font("SansSerif", Font.PLAIN, 14);
    }

    // font para sa mga button
    public static Font buttonFont() {
        return new Font("SansSerif", Font.BOLD, 14);
    }

    // mas maliit na font para sa ibang text
    public static Font smallFont() {
        return new Font("SansSerif", Font.PLAIN, 12);
    }

    // gumawa ng rounded border na puwedeng gamitin sa ibang panel
    public static Border roundedBorder(Color color) {
        return new LineBorder(color, 1, true);
    }

    // gumawa ng button na may sariling kulay at hover effect
    public static JButton createButton(String text) {

        JButton button = new JButton(text);

        button.setFont(buttonFont());
        button.setBackground(BROWN);
        button.setForeground(CREAM);
        button.setFocusPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setBorder(new EmptyBorder(12, 20, 12, 20));

        // palitan yung kulay kapag tinapat yung mouse sa button
        button.addMouseListener(new MouseAdapter() {

            @Override
            public void mouseEntered(MouseEvent e) {
                button.setBackground(GOLD);
                button.setForeground(DARK_BROWN);
            }

            // ibalik yung dating kulay kapag inalis yung mouse
            @Override
            public void mouseExited(MouseEvent e) {
                button.setBackground(BROWN);
                button.setForeground(CREAM);
            }
        });

        return button;
    }

    // gumawa ng simpleng panel na may napiling kulay
    public static JPanel createPanel(Color color) {

        JPanel panel = new JPanel();
        panel.setBackground(color);

        return panel;
    }

    // gumawa ng panel na may rounded border at dagdag na space sa loob
    public static JPanel createRoundedPanel(Color color) {

        JPanel panel = new JPanel();
        panel.setBackground(color);

        panel.setBorder(new CompoundBorder(
                roundedBorder(GOLD),
                new EmptyBorder(15, 15, 15, 15)
        ));

        return panel;
    }

    // gumawa ng label na may sariling text, font, at kulay
    public static JLabel createLabel(String text, Font font, Color color) {

        JLabel label = new JLabel(text);
        label.setFont(font);
        label.setForeground(color);

        return label;
    }
}