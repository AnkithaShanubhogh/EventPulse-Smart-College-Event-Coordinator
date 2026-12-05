package com.eventpulse.ui.panel;

import com.eventpulse.AppContext;
import com.eventpulse.model.Event;
import com.eventpulse.model.EventStatus;
import com.eventpulse.ui.Refreshable;
import com.eventpulse.ui.Theme;
import com.eventpulse.ui.Ui;
import com.eventpulse.ui.component.CardPanel;
import com.eventpulse.ui.component.RoundedPanel;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Read-only month view of the event programme. Every day cell shows its events
 * as tiny colour-coded chips, today is highlighted, and selecting a day reveals
 * its full list beneath the grid. Works for both the admin and student portals
 * because it only reads the event catalogue.
 */
public class EventCalendarPanel extends JPanel implements Refreshable {

    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
    private static final int WEEKS = 6;

    private final AppContext context;

    private final JLabel monthLabel = Ui.label(" ", 18, Font.BOLD, Theme.TEXT);
    private final JLabel detail = Ui.label(" ", 12, Font.PLAIN, Theme.MUTED);
    private final JPanel grid = new JPanel(new GridLayout(WEEKS, 7, 8, 8));
    private final List<DayCell> cells = new ArrayList<>();

    private YearMonth month = YearMonth.now();
    private LocalDate selected;

    public EventCalendarPanel(AppContext context) {
        this.context = context;
        setOpaque(false);
        setLayout(new BorderLayout(0, 10));
        setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));

        add(buildMonthCard(), BorderLayout.CENTER);
        add(buildDetailCard(), BorderLayout.SOUTH);
    }

    private JPanel buildMonthCard() {
        CardPanel card = new CardPanel("Calendar");
        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);

        JPanel toolbar = new JPanel(new BorderLayout(10, 0));
        toolbar.setOpaque(false);

        JButton prev = Ui.secondary("\u2039 Prev");
        JButton today = Ui.secondary("Today");
        JButton next = Ui.secondary("Next \u203a");
        prev.addActionListener(e -> shift(-1));
        next.addActionListener(e -> shift(1));
        today.addActionListener(e -> {
            month = YearMonth.now();
            selected = LocalDate.now();
            rebuild();
        });

        JPanel nav = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        nav.setOpaque(false);
        nav.add(prev);
        nav.add(today);
        nav.add(next);

        monthLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel legend = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        legend.setOpaque(false);
        legend.add(dot(Theme.VIOLET, "Upcoming"));
        legend.add(dot(Theme.DANGER, "Cancelled"));
        legend.add(dot(Theme.NEUTRAL, "Completed"));

        toolbar.add(nav, BorderLayout.WEST);
        toolbar.add(monthLabel, BorderLayout.CENTER);
        toolbar.add(legend, BorderLayout.EAST);
        content.add(toolbar, BorderLayout.NORTH);

        JPanel calendar = new JPanel(new BorderLayout(0, 8));
        calendar.setOpaque(false);

        JPanel weekdays = new JPanel(new GridLayout(1, 7, 8, 0));
        weekdays.setOpaque(false);
        for (DayOfWeek day : DayOfWeek.values()) {
            JLabel label = Ui.label(day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).toUpperCase(Locale.ROOT),
                    10, Font.BOLD, Theme.FAINT);
            label.setHorizontalAlignment(SwingConstants.CENTER);
            weekdays.add(label);
        }

        grid.setOpaque(false);
        calendar.add(weekdays, BorderLayout.NORTH);
        calendar.add(grid, BorderLayout.CENTER);
        content.add(calendar, BorderLayout.CENTER);

        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildDetailCard() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(10, 0));
        card.setArc(16);
        card.setFillColor(Theme.CARD);
        card.setOutlineColor(Theme.BORDER);
        card.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        detail.setText("Select a day to see its events.");
        card.add(detail, BorderLayout.CENTER);
        return card;
    }

    private JPanel dot(Color color, String text) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        row.setOpaque(false);
        JLabel marker = Ui.label("\u25CF", 10, Font.BOLD, color);
        row.add(marker);
        row.add(Ui.label(text, 10, Font.PLAIN, Theme.MUTED));
        return row;
    }

    private void shift(int months) {
        month = month.plusMonths(months);
        selected = null;
        rebuild();
    }

    @Override
    public void onShow() {
        rebuild();
    }

    private void rebuild() {
        monthLabel.setText(month.atDay(1).format(MONTH));

        Map<LocalDate, List<Event>> byDate = new HashMap<>();
        try {
            for (Event event : context.eventService.listEvents()) {
                byDate.computeIfAbsent(event.getEventDate(), key -> new ArrayList<>()).add(event);
            }
        } catch (Exception ignored) {
            // An empty calendar is preferable to a blocking dialog here.
        }
        for (List<Event> events : byDate.values()) {
            events.sort(Comparator.comparing(Event::getEventName, String.CASE_INSENSITIVE_ORDER));
        }

        LocalDate firstOfMonth = month.atDay(1);
        int offset = firstOfMonth.getDayOfWeek().getValue() - 1;
        LocalDate start = firstOfMonth.minusDays(offset);
        LocalDate today = LocalDate.now();

        grid.removeAll();
        cells.clear();
        for (int index = 0; index < WEEKS * 7; index++) {
            LocalDate date = start.plusDays(index);
            List<Event> events = byDate.getOrDefault(date, List.of());
            DayCell cell = new DayCell(date, events, YearMonth.from(date).equals(month),
                    date.equals(today), date.equals(selected));
            cell.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    selected = date;
                    cells.forEach(DayCell::refreshSelection);
                    updateDetail(date, events);
                }
            });
            cells.add(cell);
            grid.add(cell);
        }
        updateDetail(selected, selected == null ? List.of() : byDate.getOrDefault(selected, List.of()));
        grid.revalidate();
        grid.repaint();
    }

    private void updateDetail(LocalDate date, List<Event> events) {
        if (date == null) {
            detail.setText("Select a day to see its events.");
            return;
        }
        String heading = date.format(DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy", Locale.ENGLISH));
        if (events.isEmpty()) {
            detail.setText("<html><b>" + heading + "</b> \u00b7 no events scheduled</html>");
            return;
        }
        StringBuilder html = new StringBuilder("<html><b>").append(heading).append("</b>");
        for (Event event : events) {
            html.append("&nbsp;&nbsp;\u25CF&nbsp;<b>").append(escape(event.getEventName())).append("</b>")
                    .append(" &middot; ").append(escape(event.getVenue()))
                    .append(" &middot; ").append(event.getStatus().label());
        }
        html.append("</html>");
        detail.setText(html.toString());
    }

    private static String escape(String text) {
        return text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static Color statusColour(EventStatus status) {
        return switch (status) {
            case UPCOMING -> Theme.VIOLET;
            case COMPLETED -> Theme.NEUTRAL;
            case CANCELLED -> Theme.DANGER;
        };
    }

    /** One rounded day tile with the date and up to a few event chips. */
    private final class DayCell extends RoundedPanel {

        private final LocalDate date;
        private final List<Event> events;
        private final boolean inMonth;
        private final boolean today;
        private boolean selected;

        private DayCell(LocalDate date, List<Event> events, boolean inMonth,
                        boolean today, boolean selected) {
            super();
            this.date = date;
            this.events = events;
            this.inMonth = inMonth;
            this.today = today;
            this.selected = selected;

            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(BorderFactory.createEmptyBorder(7, 8, 7, 8));
            setArc(14);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(90, 74));

            JPanel head = new JPanel(new BorderLayout());
            head.setOpaque(false);
            JLabel number = Ui.label(String.valueOf(date.getDayOfMonth()),
                    today ? 14 : 13, Font.BOLD,
                    !inMonth ? Theme.FAINT : (today ? Theme.ACCENT_DARK : Theme.TEXT));
            head.add(number, BorderLayout.WEST);
            if (!events.isEmpty()) {
                head.add(Ui.label(events.size() + "", 9, Font.BOLD, statusColour(events.get(0).getStatus())),
                        BorderLayout.EAST);
            }
            head.setAlignmentX(Component.LEFT_ALIGNMENT);
            add(head);
            add(Box.createVerticalStrut(4));

            int shown = Math.min(2, events.size());
            for (int i = 0; i < shown; i++) {
                Event event = events.get(i);
                JLabel chip = Ui.label(shorten(event.getEventName(), 13), 9, Font.PLAIN,
                        statusColour(event.getStatus()));
                chip.setAlignmentX(Component.LEFT_ALIGNMENT);
                add(chip);
            }
            if (events.size() > shown) {
                JLabel more = Ui.label("+" + (events.size() - shown) + " more", 9, Font.BOLD, Theme.MUTED);
                more.setAlignmentX(Component.LEFT_ALIGNMENT);
                add(more);
            }
            applyColours();
        }

        private void refreshSelection() {
            boolean nowSelected = date.equals(EventCalendarPanel.this.selected);
            if (nowSelected != selected) {
                selected = nowSelected;
                applyColours();
                repaint();
            }
        }

        private void applyColours() {
            if (!inMonth) {
                setFillColor(Theme.isDark() ? Theme.alpha(Theme.CARD, 90) : new Color(0xFAFBFF));
                setOutlineColor(null);
            } else if (selected) {
                setFillColor(Theme.isDark() ? Theme.alpha(Theme.VIOLET, 48) : Theme.ACCENT_LIGHT);
                setOutlineColor(Theme.VIOLET);
            } else if (today) {
                setFillColor(Theme.isDark() ? Theme.alpha(Theme.CYAN, 26) : new Color(0xE6FBF9));
                setOutlineColor(Theme.alpha(Theme.CYAN, 170));
            } else {
                setFillColor(Theme.CARD);
                setOutlineColor(Theme.BORDER);
            }
        }

    }

    private static String shorten(String text, int max) {
        String value = text == null ? "" : text.trim();
        return value.length() <= max ? value : value.substring(0, Math.max(0, max - 1)) + "\u2026";
    }
}
