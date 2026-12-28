package com.eventpulse.ui.component;

import com.eventpulse.ui.Theme;
import com.eventpulse.ui.Ui;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Reusable gallery of workspace background choices: None, the bundled
 * animated school-event GIFs, the last custom artwork and a "Choose image/GIF"
 * tile. Clicking a tile applies the choice immediately and persists it.
 *
 * <p>Embedded in admin Settings, the student profile and the modal picker
 * opened from the header's Background chip. Thumbnails are decoded once and
 * cached; custom artwork uses the same pure-Java GIF decoder as the workspace
 * background layer.</p>
 */
public class BackgroundGallery extends JPanel {

    private static final int COLUMNS = 3;
    private static final int ROWS = 2;
    private static final int TILE_HEIGHT = 142;
    private static final Map<String, BufferedImage> THUMBNAILS = new ConcurrentHashMap<>();

    private final Component dialogParent;
    private final Runnable settingsListener = () -> {
        if (SwingUtilities.isEventDispatchThread()) {
            refresh();
        } else {
            SwingUtilities.invokeLater(this::refresh);
        }
    };
    private boolean listening;

    public BackgroundGallery(Component dialogParent) {
        this.dialogParent = dialogParent;
        setOpaque(false);
        setLayout(new GridLayout(ROWS, COLUMNS, 12, 12));
        refresh();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        if (!listening) {
            BackgroundSettings.addListener(settingsListener);
            listening = true;
        }
        refresh();
    }

    @Override
    public void removeNotify() {
        if (listening) {
            BackgroundSettings.removeListener(settingsListener);
            listening = false;
        }
        super.removeNotify();
    }

    /** Rebuilds the tiles from the current saved selection. */
    public void refresh() {
        removeAll();
        List<Entry> entries = new ArrayList<>();
        entries.add(new Entry(BackgroundChoice.none(), "None", "Aurora backdrop",
                "Clean EventPulse aurora backdrop", null, false, false,
                () -> applyChoice(BackgroundChoice.none())));

        for (BackgroundPreset preset : BackgroundPreset.values()) {
            if (preset.isNone()) {
                continue;
            }
            BackgroundChoice choice = BackgroundChoice.preset(preset);
            entries.add(new Entry(choice, preset.label(), "Animated GIF", preset.description(),
                    loadPresetThumb(preset), presetGif(preset), false, () -> applyChoice(choice)));
        }

        BackgroundChoice lastCustom = BackgroundSettings.lastCustom();
        if (lastCustom != null) {
            String label = shorten(lastCustom.displayName(), 20);
            entries.add(new Entry(lastCustom, "Custom artwork", label,
                    "Your artwork: " + lastCustom.displayName(), loadCustomThumb(lastCustom),
                    lastCustom.isGif(), false, () -> applyChoice(lastCustom)));
        }

        entries.add(new Entry(null, "Choose image/GIF\u2026", "Your .gif, .png or .jpg", null,
                null, false, true, this::chooseCustom));

        BackgroundChoice current = BackgroundSettings.current();
        for (Entry entry : entries) {
            boolean selected = entry.choice != null && entry.choice.equals(current);
            add(new BackgroundTile(entry, selected));
        }
        int slots = Math.max(COLUMNS * ROWS, ((entries.size() + COLUMNS - 1) / COLUMNS) * COLUMNS);
        for (int i = entries.size(); i < slots; i++) {
            JPanel filler = new JPanel();
            filler.setOpaque(false);
            add(filler);
        }
        revalidate();
        repaint();
    }

    private boolean presetGif(BackgroundPreset preset) {
        String asset = preset.assetPath();
        return asset != null && asset.toLowerCase(java.util.Locale.ROOT).endsWith(".gif");
    }

    private void applyChoice(BackgroundChoice choice) {
        BackgroundSettings.save(choice);
        ToastHost.success(this, "Background: " + choice.displayName());
    }

    private void chooseCustom() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choose a background GIF or image");
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.setFileFilter(new FileNameExtensionFilter(
                "Animated GIF or image (*.gif, *.png, *.jpg, *.jpeg)", "gif", "png", "jpg", "jpeg"));
        Path pictures = Path.of(System.getProperty("user.home", "."), "Pictures");
        chooser.setCurrentDirectory((Files.isDirectory(pictures)
                ? pictures : Path.of(System.getProperty("user.dir", "."))).toFile());
        if (chooser.showOpenDialog(dialogParent) != JFileChooser.APPROVE_OPTION
                || chooser.getSelectedFile() == null) {
            return;
        }
        Path source = chooser.getSelectedFile().toPath();
        try {
            BackgroundChoice installed = BackgroundSettings.installCustom(source);
            BackgroundSettings.save(installed);
            refresh();
            ToastHost.success(this, "Custom background applied.");
        } catch (Exception ex) {
            String message = ex.getMessage();
            JOptionPane.showMessageDialog(dialogParent,
                    message == null || message.isBlank() ? "Could not use that image." : message,
                    "Could not use that image", JOptionPane.WARNING_MESSAGE);
        }
    }

    private static BufferedImage loadPresetThumb(BackgroundPreset preset) {
        String key = "preset:" + preset.id();
        BufferedImage cached = THUMBNAILS.get(key);
        if (cached != null) {
            return cached;
        }
        BufferedImage loaded = null;
        try (InputStream in = AssetLoader.open(preset.assetPath())) {
            if (in != null) {
                loaded = ImageIO.read(in);
            }
        } catch (Exception ignored) {
            // A missing thumbnail simply shows the gradient placeholder.
        }
        if (loaded != null) {
            THUMBNAILS.put(key, loaded);
        }
        return loaded;
    }

    private static BufferedImage loadCustomThumb(BackgroundChoice choice) {
        Path file = choice.customFile();
        if (file == null) {
            return null;
        }
        String key;
        try {
            key = "custom:" + file + ":" + Files.getLastModifiedTime(file).toMillis()
                    + ":" + Files.size(file);
        } catch (Exception ignored) {
            key = "custom:" + file;
        }
        BufferedImage cached = THUMBNAILS.get(key);
        if (cached != null) {
            return cached;
        }
        BufferedImage loaded = null;
        try {
            if (Files.isRegularFile(file)) {
                loaded = ImageIO.read(file.toFile());
            }
        } catch (Exception ignored) {
            // Fall back to the placeholder thumbnail.
        }
        if (loaded != null) {
            THUMBNAILS.put(key, loaded);
        }
        return loaded;
    }

    private static String shorten(String value, int max) {
        if (value == null) {
            return "";
        }
        if (value.length() <= max) {
            return value;
        }
        return value.substring(0, Math.max(0, max - 1)) + "\u2026";
    }

    private record Entry(BackgroundChoice choice, String title, String subtitle, String tooltip,
                         BufferedImage image, boolean gif, boolean plus, Runnable action) {
    }

    private static final class BackgroundTile extends RoundedPanel {

        private final Entry entry;
        private final boolean selected;

        private BackgroundTile(Entry entry, boolean selected) {
            super(new BorderLayout(0, 7));
            this.entry = entry;
            this.selected = selected;

            setArc(16);
            setFillColor(selected ? Theme.ACCENT_LIGHT : Theme.CARD_INNER);
            setOutlineColor(selected ? Theme.accent().primary() : Theme.BORDER);
            setBorder(BorderFactory.createEmptyBorder(9, 9, 9, 9));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText(entry.tooltip);
            getAccessibleContext().setAccessibleName(entry.title + " background");

            ThumbView thumb = new ThumbView(entry.image, entry.plus, selected && !entry.plus, entry.gif);
            thumb.setPreferredSize(new Dimension(150, 82));
            add(thumb, BorderLayout.CENTER);

            JPanel text = new JPanel();
            text.setOpaque(false);
            text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
            JLabel title = Ui.label(entry.title, 11, Font.BOLD,
                    selected ? Theme.ACCENT_DARK : Theme.TEXT);
            title.setAlignmentX(Component.LEFT_ALIGNMENT);
            JLabel subtitle = Ui.label(shorten(entry.subtitle, 26), 9, Font.PLAIN, Theme.MUTED);
            subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
            text.add(title);
            text.add(Box.createVerticalStrut(1));
            text.add(subtitle);
            add(text, BorderLayout.SOUTH);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    if (!selected) {
                        setOutlineColor(Theme.accent().primary());
                        repaint();
                    }
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    if (!selected) {
                        setOutlineColor(Theme.BORDER);
                        repaint();
                    }
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    if (entry.action != null) {
                        entry.action.run();
                    }
                }
            });
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(180, TILE_HEIGHT);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (selected && getWidth() > 4 && getHeight() > 4) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(Theme.accent().primary());
                    g2.setStroke(new BasicStroke(2f));
                    g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 16, 16);
                } finally {
                    g2.dispose();
                }
            }
        }
    }

    private static final class ThumbView extends JPanel {

        private final BufferedImage image;
        private final boolean plus;
        private final boolean selected;
        private final boolean gif;

        private ThumbView(BufferedImage image, boolean plus, boolean selected, boolean gif) {
            this.image = image;
            this.plus = plus;
            this.selected = selected;
            this.gif = gif;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            int width = getWidth();
            int height = getHeight();
            if (width <= 0 || height <= 0) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                RoundRectangle2D shape = new RoundRectangle2D.Float(0, 0, width, height, 12, 12);
                Shape clip = g2.getClip();
                g2.clip(shape);
                if (plus) {
                    paintPlusPlaceholder(g2, width, height);
                } else if (image != null) {
                    BackgroundLayer.paintCover(g2, image, width, height);
                    g2.setPaint(new GradientPaint(0, height * 0.55f, new Color(5, 8, 24, 0),
                            0, height, new Color(5, 8, 24, 90)));
                    g2.fillRect(0, 0, width, height);
                } else {
                    paintAuroraPlaceholder(g2, width, height);
                }
                g2.setClip(clip);

                g2.setColor(Theme.alpha(Color.WHITE, 55));
                g2.draw(shape);

                if (selected) {
                    int diameter = 20;
                    int bx = 6;
                    int by = 6;
                    g2.setColor(Theme.accent().primary());
                    g2.fillOval(bx, by, diameter, diameter);
                    g2.setColor(Color.WHITE);
                    g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawLine(bx + 5, by + 10, bx + 9, by + 14);
                    g2.drawLine(bx + 9, by + 14, bx + 15, by + 7);
                }
                if (gif && !plus) {
                    g2.setFont(Theme.font(Font.BOLD, 8));
                    FontMetrics fm = g2.getFontMetrics();
                    String tag = "GIF";
                    int tagW = fm.stringWidth(tag) + 12;
                    int tagH = 16;
                    int tx = width - tagW - 6;
                    int ty = 6;
                    g2.setColor(new Color(5, 8, 24, 185));
                    g2.fillRoundRect(tx, ty, tagW, tagH, 10, 10);
                    g2.setColor(Color.WHITE);
                    g2.drawString(tag, tx + 6, ty + 12);
                }
            } finally {
                g2.dispose();
            }
        }

        private static void paintPlusPlaceholder(Graphics2D g2, int width, int height) {
            g2.setPaint(new GradientPaint(0, 0, Theme.NAVY, width, height, Theme.ACCENT_DARK));
            g2.fillRect(0, 0, width, height);
            g2.setPaint(new GradientPaint(0, 0, new Color(41, 217, 208, 70),
                    width, height, new Color(121, 102, 245, 40)));
            g2.fillRect(0, 0, width, height);
            int diameter = 32;
            int cx = width / 2;
            int cy = height / 2;
            g2.setColor(Theme.alpha(Color.WHITE, 38));
            g2.fillOval(cx - diameter / 2, cy - diameter / 2, diameter, diameter);
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(cx - 7, cy, cx + 7, cy);
            g2.drawLine(cx, cy - 7, cx, cy + 7);
        }

        private static void paintAuroraPlaceholder(Graphics2D g2, int width, int height) {
            g2.setPaint(new GradientPaint(0, 0, Theme.NAVY, width, height, Theme.INDIGO));
            g2.fillRect(0, 0, width, height);
            g2.setPaint(new RadialGradientPaint(new Point2D.Float(width * 0.18f, height * 0.05f),
                    Math.max(20f, width * 0.62f), new float[]{0f, 1f},
                    new Color[]{Theme.alpha(Theme.VIOLET, 140), Theme.alpha(Theme.VIOLET, 0)}));
            g2.fillRect(0, 0, width, height);
            g2.setPaint(new RadialGradientPaint(new Point2D.Float(width * 0.92f, height * 0.96f),
                    Math.max(20f, width * 0.58f), new float[]{0f, 1f},
                    new Color[]{Theme.alpha(Theme.CYAN, 110), Theme.alpha(Theme.CYAN, 0)}));
            g2.fillRect(0, 0, width, height);
            g2.setColor(Theme.alpha(Theme.SLATE, 26));
            for (int x = 0; x < width; x += 18) {
                g2.drawLine(x, 0, x, height);
            }
            for (int y = 0; y < height; y += 18) {
                g2.drawLine(0, y, width, y);
            }
        }
    }
}
