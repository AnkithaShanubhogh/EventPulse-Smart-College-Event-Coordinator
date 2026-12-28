package com.eventpulse.ui.component;

import com.eventpulse.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JWindow;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.IllegalComponentStateException;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;

/**
 * Lightweight slide-in notifications. They float above the workspace without
 * blocking clicks, stack upwards from the bottom-right corner and fade away on
 * their own. Used for success feedback so screens no longer interrupt with a
 * modal dialog after every save.
 */
public final class ToastHost {

    public enum Kind {
        SUCCESS("\u2713"), ERROR("!"), INFO("i");

        private final String glyph;

        Kind(String glyph) {
            this.glyph = glyph;
        }
    }

    private static final int WIDTH = 372;
    private static final int HEIGHT = 64;
    private static final int GAP = 10;
    private static final int MARGIN = 24;
    private static final List<JWindow> ACTIVE = new ArrayList<>();

    private ToastHost() {
    }

    public static void success(Component anchor, String message) {
        show(anchor, message, Kind.SUCCESS);
    }

    public static void error(Component anchor, String message) {
        show(anchor, message, Kind.ERROR);
    }

    public static void info(Component anchor, String message) {
        show(anchor, message, Kind.INFO);
    }

    public static void show(Component anchor, String message, Kind kind) {
        if (message == null || message.isBlank()) {
            return;
        }
        Runnable task = () -> {
            Window owner = anchor instanceof Window window
                    ? window
                    : SwingUtilities.getWindowAncestor(anchor);
            if (owner == null || !owner.isShowing()) {
                return;
            }
            spawn(owner, message, kind);
        };
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            SwingUtilities.invokeLater(task);
        }
    }

    private static void spawn(Window owner, String message, Kind kind) {
        JWindow window = new JWindow(owner);
        try {
            window.setBackground(new Color(0, 0, 0, 0));
        } catch (RuntimeException ex) {
            window.setBackground(Theme.CARD_SOLID);
        }
        ToastCard card = new ToastCard(message, kind);
        window.setContentPane(card);
        window.setSize(WIDTH, HEIGHT);
        ACTIVE.add(window);
        reposition(owner);
        window.setVisible(true);
        try {
            window.setOpacity(0f);
        } catch (RuntimeException ignored) {
            // Older window managers may not support opacity; the slide still works.
        }

        long start = System.currentTimeMillis();
        boolean reduced = Motion.isReduced();
        Timer timer = new Timer(16, null);
        timer.addActionListener(e -> {
            if (!owner.isShowing()) {
                timer.stop();
                window.dispose();
                ACTIVE.remove(window);
                reposition(owner);
                return;
            }
            long elapsed = System.currentTimeMillis() - start;
            float alpha;
            int offset;
            if (elapsed < 200) {
                float t = elapsed / 200f;
                alpha = t;
                offset = reduced ? 0 : (int) ((1 - t) * 10);
            } else if (elapsed < 2500) {
                alpha = 1f;
                offset = 0;
            } else if (elapsed < 2800) {
                float t = (elapsed - 2500) / 300f;
                alpha = 1 - t;
                offset = reduced ? 0 : (int) (t * 8);
            } else {
                timer.stop();
                window.dispose();
                ACTIVE.remove(window);
                reposition(owner);
                return;
            }
            try {
                window.setOpacity(Math.max(0.02f, alpha));
            } catch (RuntimeException ignored) {
                // Opacity is best-effort.
            }
            card.setOffset(offset);
            window.repaint();
        });
        timer.start();
    }

    private static void reposition(Window owner) {
        Point origin;
        try {
            origin = owner.getLocationOnScreen();
        } catch (IllegalComponentStateException ex) {
            return;
        }
        int index = 0;
        for (JWindow window : ACTIVE) {
            int x = origin.x + owner.getWidth() - WIDTH - MARGIN;
            int y = origin.y + owner.getHeight() - MARGIN - HEIGHT - index * (HEIGHT + GAP);
            window.setLocation(x, y);
            index++;
        }
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static final class ToastCard extends JPanel {

        private final Kind kind;
        private int offset;

        private ToastCard(String message, Kind kind) {
            this.kind = kind;
            setOpaque(false);
            setLayout(new BorderLayout());
            setBorder(BorderFactory.createEmptyBorder(0, 56, 0, 20));

            JLabel label = new JLabel("<html><body style='width:" + (WIDTH - 116) + "px'>"
                    + escape(message) + "</body></html>");
            label.setFont(Theme.font(java.awt.Font.PLAIN, 12));
            label.setForeground(Theme.TEXT);
            label.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));
            add(label, BorderLayout.CENTER);
        }

        private void setOffset(int offset) {
            this.offset = offset;
        }

        private Color accent() {
            return switch (kind) {
                case SUCCESS -> Theme.SUCCESS;
                case ERROR -> Theme.DANGER;
                case INFO -> Theme.INFO;
            };
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(0, offset);
            int w = getWidth();
            int h = getHeight() - 8;
            int arc = 18;

            g2.setColor(Theme.alpha(Theme.SHADOW, Theme.isDark() ? 90 : 30));
            g2.fillRoundRect(3, 5, w - 6, h - 4, arc, arc);

            g2.setColor(Theme.CARD_SOLID);
            g2.fillRoundRect(0, 0, w - 4, h, arc, arc);
            g2.setColor(Theme.BORDER_STRONG);
            g2.drawRoundRect(0, 0, w - 5, h - 1, arc, arc);

            Color accent = accent();
            g2.setColor(accent);
            g2.fillRoundRect(0, 14, 5, h - 28, 5, 5);

            int size = 28;
            int cx = 16;
            int cy = (h - size) / 2;
            g2.setColor(Theme.alpha(accent, Theme.isDark() ? 60 : 34));
            g2.fillRoundRect(cx, cy, size, size, size, size);
            g2.setColor(accent);
            g2.setFont(Theme.font(java.awt.Font.BOLD, 14));
            int glyphWidth = g2.getFontMetrics().stringWidth(kind.glyph);
            g2.drawString(kind.glyph, cx + (size - glyphWidth) / 2, cy + size / 2 + 5);

            g2.dispose();
            super.paintComponent(g);
        }
    }
}
