package gui;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import javax.imageio.ImageIO;

/** Displays a menu item with its image, details, and add-to-cart action. */
public class FoodPanel extends JPanel {
    private static final Map<String, File> FOOD_IMAGE_FILES = new HashMap<>();
    private static final Map<String, BufferedImage> IMAGE_CACHE = new HashMap<>();
    private static boolean imageIndexLoaded;

    // dito naka-save yung pangalan, description, at presyo ng pagkain
    private String foodName;
    private String description;
    private double price;

    // ito yung gagawa ng card para sa bawat pagkain
    public FoodPanel(String foodName, String description,
                     double price, Runnable addAction) {

        this.foodName = foodName;
        this.description = description;
        this.price = price;

        // ayusin yung itsura at laki ng food card
        setLayout(new BorderLayout(8, 10));
        setBackground(DesignHelper.WHITE);
        setBorder(createCardBorder(DesignHelper.GOLD));
        setPreferredSize(new Dimension(250, 390));
        setMinimumSize(new Dimension(190, 390));

        // dito ilalagay yung picture ng pagkain
        FoodImagePanel imagePanel = new FoodImagePanel();
        imagePanel.setPreferredSize(new Dimension(220, 180));
        imagePanel.setBackground(DesignHelper.CREAM);
        loadFoodImage(imagePanel);

        // dito ilalagay yung pangalan, description, at presyo
        JPanel detailsPanel = new JPanel();
        detailsPanel.setLayout(new BoxLayout(detailsPanel, BoxLayout.Y_AXIS));
        detailsPanel.setBackground(DesignHelper.WHITE);

        // ipakita yung pangalan ng pagkain
        JLabel nameLabel = DesignHelper.createLabel(
                foodName,
                DesignHelper.headingFont(),
                DesignHelper.BROWN
        );

        nameLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        nameLabel.setHorizontalAlignment(SwingConstants.CENTER);

        // ipakita yung maikling description ng pagkain
        JLabel descriptionLabel = new JLabel(
                "<html><div style='text-align:center; width:200px;'>"
                + description + "</div></html>"
        );

        descriptionLabel.setFont(DesignHelper.normalFont());
        descriptionLabel.setForeground(DesignHelper.LIGHT_BROWN);
        descriptionLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        descriptionLabel.setHorizontalAlignment(SwingConstants.CENTER);

        // ipakita yung presyo gamit ang peso sign
        JLabel priceLabel = DesignHelper.createLabel(
                String.format("₱%.2f", price),
                new Font("SansSerif", Font.BOLD, 17),
                DesignHelper.GOLD
        );

        priceLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        priceLabel.setHorizontalAlignment(SwingConstants.CENTER);

        // lagyan ng pagitan yung bawat detalye
        detailsPanel.add(Box.createVerticalStrut(5));
        detailsPanel.add(nameLabel);
        detailsPanel.add(Box.createVerticalStrut(10));
        detailsPanel.add(descriptionLabel);
        detailsPanel.add(Box.createVerticalStrut(14));
        detailsPanel.add(priceLabel);

        // button para maidagdag yung pagkain sa cart
        JButton addButton = DesignHelper.createButton("Add to Cart");
        addButton.addActionListener(e -> {
            if (addAction != null) {
                addAction.run();
            }
        });

        // ilagay yung image, details, at button sa card
        add(imagePanel, BorderLayout.NORTH);
        add(detailsPanel, BorderLayout.CENTER);
        add(addButton, BorderLayout.SOUTH);

        // palitan yung kulay ng card kapag tinapat yung mouse
        addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                setBackground(DesignHelper.CREAM);
                detailsPanel.setBackground(DesignHelper.CREAM);
                setBorder(createCardBorder(DesignHelper.LIGHT_BROWN));
            }

            // ibalik sa dating kulay kapag inalis yung mouse
            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                setBackground(DesignHelper.WHITE);
                detailsPanel.setBackground(DesignHelper.WHITE);
                setBorder(createCardBorder(DesignHelper.GOLD));
            }
        });
    }

    // gumawa ng border na may rounded corners
    private CompoundBorder createCardBorder(Color color) {
        return new CompoundBorder(
                DesignHelper.roundedBorder(color),
                new EmptyBorder(12, 12, 12, 12)
        );
    }

    // hanapin at ipakita yung picture ng pagkain
    private void loadFoodImage(FoodImagePanel imagePanel) {
        String imageKey = normalizeName(foodName);
        BufferedImage image;
        synchronized (FoodPanel.class) {
            if (!IMAGE_CACHE.containsKey(imageKey)) {
                File imageFile = findFoodImage(imageKey);
                BufferedImage loadedImage = null;

                if (imageFile != null) {
                    try {
                        loadedImage = ImageIO.read(imageFile);
                        if (loadedImage != null) {
                            System.out.println("Image loaded: " + imageFile.getAbsolutePath());
                        }
                    } catch (IOException e) {
                        System.out.println("Unable to load image: " + imageFile.getName());
                    }
                } else {
                    System.out.println("Image not found: " + foodName);
                }
                IMAGE_CACHE.put(imageKey, loadedImage);
            }
            image = IMAGE_CACHE.get(imageKey);
        }

        if (image != null) {
            imagePanel.setImage(image);
        }
    }

    // hanapin kung saang folder nakalagay yung picture
    private File findFoodImage(String targetName) {
        if (!imageIndexLoaded) {
            indexFoodImages();
        }
        return FOOD_IMAGE_FILES.get(targetName);
    }

    private static void indexFoodImages() {
        imageIndexLoaded = true;
        // kunin yung current folder ng project
        File currentFolder = new File(System.getProperty("user.dir"));

        // mga folder na pag hahanapan ng food images
        String[] folders = {
                "images",
                "src/images",
                "data/images",
                "CODERERS3/images",
                "CODERERS3/src/images",
                "CODERERS3/data/images",
                "CODERERS3-20261119T115735Z-1-001/CODERERS3/images"
        };

        // isa-isang tingnan kung may picture sa mga folder
        for (String folderName : folders) {
            File folder = new File(currentFolder, folderName);

            if (!folder.isDirectory()) {
                continue;
            }
            indexFolder(folder);
        }
    }

    private static void indexFolder(File folder) {
        if (folder == null || !folder.isDirectory()
                || !folder.canRead()) {
            return;
        }

        File[] files = folder.listFiles();

        if (files == null) {
            return;
        }

        for (File file : files) {
            if (file.isDirectory()) {
                indexFolder(file);
            } else if (file.isFile()
                    && file.getName().toLowerCase(Locale.ROOT).endsWith(".jpg")) {
                String fileName = file.getName();
                fileName = fileName.substring(0, fileName.length() - 4);
                FOOD_IMAGE_FILES.putIfAbsent(normalizeName(fileName), file);
            }
        }
    }

    // alisin yung spaces at special characters para madaling mag-match ang names
    private static String normalizeName(String name) {
        return name.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]", "");
    }

    // panel na ginagamit para ipakita yung food image
    /** Paints a menu image scaled inside its panel. */
    private static class FoodImagePanel extends JPanel {

        private BufferedImage image;

        // ilagay yung picture at i-refresh yung panel
        public void setImage(BufferedImage image) {
            this.image = image;
            repaint();
        }

        // dito mismo dinodrawing yung picture sa panel
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);

            // magpakita ng message kapag walang picture
            if (image == null) {
                g.setColor(DesignHelper.LIGHT_BROWN);
                g.setFont(DesignHelper.normalFont());

                FontMetrics fm = g.getFontMetrics();
                String message = "Image not found";

                g.drawString(
                        message,
                        (getWidth() - fm.stringWidth(message)) / 2,
                        (getHeight() + fm.getAscent()) / 2
                );

                return;
            }

            Graphics2D g2 = (Graphics2D) g.create();

            // gawing mas maayos at malinaw yung picture
            g2.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC
            );

            g2.setRenderingHint(
                    RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY
            );

            // kunin yung ratio ng picture at panel para maayos ang sukat
            double imageRatio = (double) image.getWidth() / image.getHeight();
            double panelRatio = (double) getWidth() / getHeight();

            int drawWidth = getWidth();
            int drawHeight = getHeight();

            // ayusin yung laki para magkasya yung picture sa panel
            if (imageRatio > panelRatio) {
                drawWidth = (int) (getHeight() * imageRatio);
            } else {
                drawHeight = (int) (getWidth() / imageRatio);
            }

            // i-center yung picture sa panel
            int x = (getWidth() - drawWidth) / 2;
            int y = (getHeight() - drawHeight) / 2;

            g2.drawImage(image, x, y, drawWidth, drawHeight, this);
            g2.dispose();
        }
    }

    // kunin yung pangalan ng pagkain
    public String getFoodName() {
        return foodName;
    }

    // kunin yung description ng pagkain
    public String getDescription() {
        return description;
    }

    // kunin yung presyo ng pagkain
    public double getPrice() {
        return price;
    }
}