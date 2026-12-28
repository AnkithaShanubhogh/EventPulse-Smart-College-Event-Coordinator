package com.eventpulse.ui.panel;

import com.eventpulse.AppContext;
import com.eventpulse.model.Event;
import com.eventpulse.model.EventStatus;
import com.eventpulse.model.Registration;
import com.eventpulse.security.AccessControl;
import com.eventpulse.ui.Refreshable;
import com.eventpulse.ui.Theme;
import com.eventpulse.ui.Ui;
import com.eventpulse.ui.component.CardPanel;
import com.eventpulse.ui.component.Chip;
import com.eventpulse.ui.component.Confetti;
import com.eventpulse.ui.component.EventDetailsDialog;
import com.eventpulse.ui.component.GlowButton;
import com.eventpulse.ui.component.RoundedPanel;
import com.eventpulse.ui.component.ToastHost;
import com.eventpulse.ui.component.WrapLayout;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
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
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Interactive month view of the event programme. Every day cell reacts to hover
 * and shows colour-coded event chips; selecting a day reveals clickable event
 * pills in the agenda strip that open full event details and portal actions.
 */
public class EventCalendarPanel extends JPanel implements Refreshable {

    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
    private static final int WEEKS = 6;

    private final AppContext context;
    private final Consumer<String> navigate;

    private final JLabel monthLabel = Ui.label(" ", 18, Font.BOLD, Theme.TEXT);
    private final JLabel detailHeading = Ui.label("Select a day to see its events.", 12, Font.BOLD, Theme.TEXT);
    private final JPanel detailPills = new JPanel(new WrapLayout(FlowLayout.LEFT, 8, 6));
    private final JPanel grid = new JPanel(new GridLayout(WEEKS, 7, 8, 8));
    private final List<DayCell> cells = new ArrayList<>();

    private final Chip allFilter = new Chip("All", Theme.ACCENT_DARK, Theme.ACCENT_LIGHT);
    private final Chip upcomingFilter = new Chip("Upcoming", Theme.VIOLET, Theme.ACCENT_LIGHT);
    private final Chip completedFilter = new Chip("Completed", Theme.NEUTRAL, Theme.NEUTRAL_BG);
    private final Chip cancelledFilter = new Chip("Cancelled", Theme.DANGER, Theme.DANGER_BG);

    private EventStatus statusFilter;
    private YearMonth month = YearMonth.now();
    private LocalDate selected;

    public EventCalendarPanel(AppContext context) {
        this(context, null);
    }

    public EventCalendarPanel(AppContext context, Consumer<String> navigate) {
        this.context = context;
        this.navigate = navigate;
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

        JPanel legend = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        legend.setOpaque(false);
        allFilter.setOnClick(() -> setStatusFilter(null));
        upcomingFilter.setOnClick(() -> setStatusFilter(EventStatus.UPCOMING));
        completedFilter.setOnClick(() -> setStatusFilter(EventStatus.COMPLETED));
        cancelledFilter.setOnClick(() -> setStatusFilter(EventStatus.CANCELLED));
        syncFilterChips();
        legend.add(allFilter);
        legend.add(upcomingFilter);
        legend.add(completedFilter);
        legend.add(cancelledFilter);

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
        RoundedPanel card = new RoundedPanel(new BorderLayout(12, 4));
        card.setArc(16);
        card.setFillColor(Theme.CARD);
        card.setOutlineColor(Theme.BORDER);
        card.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        detailPills.setOpaque(false);
        card.add(detailHeading, BorderLayout.NORTH);
        card.add(detailPills, BorderLayout.CENTER);
        return card;
    }

    private void setStatusFilter(EventStatus filter) {
        statusFilter = filter;
        syncFilterChips();
        rebuild();
    }

    private void syncFilterChips() {
        allFilter.setSelected(statusFilter == null);
        upcomingFilter.setSelected(statusFilter == EventStatus.UPCOMING);
        completedFilter.setSelected(statusFilter == EventStatus.COMPLETED);
        cancelledFilter.setSelected(statusFilter == EventStatus.CANCELLED);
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
                if (statusFilter != null && event.getStatus() != statusFilter) {
                    continue;
                }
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
        detailPills.removeAll();
        if (date == null) {
            detailHeading.setText("Select a day to inspect its events and take quick actions.");
            detailPills.revalidate();
            detailPills.repaint();
            return;
        }
        String heading = date.format(DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy", Locale.ENGLISH));
        if (events.isEmpty()) {
            detailHeading.setText(heading + "  \u00b7  no events scheduled");
            detailPills.revalidate();
            detailPills.repaint();
            return;
        }
        detailHeading.setText(heading + "  \u00b7  click an event to view details");
        for (Event event : events) {
            int count = context.registrationService == null ? 0
                    : context.registrationService.confirmedCount(event.getEventId());
            int left = Math.max(0, event.getCapacity() - count);
            String label = event.getEventName() + "  \u2022  " + event.getVenue()
                    + (event.getStatus() == EventStatus.UPCOMING ? "  (" + left + " left)" : "");
            Color fg = statusColour(event.getStatus());
            Color bg = switch (event.getStatus()) {
                case UPCOMING -> Theme.ACCENT_LIGHT;
                case COMPLETED -> Theme.NEUTRAL_BG;
                case CANCELLED -> Theme.DANGER_BG;
            };
            Chip pill = new Chip(label, fg, bg);
            pill.setOnClick(() -> openEvent(event, count));
            detailPills.add(pill);
        }
        detailPills.revalidate();
        detailPills.repaint();
    }

    private void openEvent(Event event, int registered) {
        boolean isStudent = AccessControl.current() != null && AccessControl.current().isStudent();
        boolean alreadyRegistered = false;
        List<EventDetailsDialog.Action> actions = new ArrayList<>();
        if (isStudent) {
            String studentId = AccessControl.current().accountId();
            Set<String> mine = context.registrationService.registrationsForStudent(studentId).stream()
                    .filter(Registration::isConfirmed)
                    .map(Registration::getEventId)
                    .collect(Collectors.toSet());
            alreadyRegistered = mine.contains(event.getEventId());
            if (alreadyRegistered && navigate != null) {
                actions.add(new EventDetailsDialog.Action("View my registration",
                        GlowButton.Style.PRIMARY, () -> navigate.accept("registrations")));
            } else if (!alreadyRegistered && event.getStatus() == EventStatus.UPCOMING
                    && registered < event.getCapacity()) {
                actions.add(new EventDetailsDialog.Action("Reserve my seat",
                        GlowButton.Style.PRIMARY, () -> registerStudent(event)));
            }
        } else if (navigate != null) {
            actions.add(new EventDetailsDialog.Action("Manage in Events",
                    GlowButton.Style.PRIMARY, () -> navigate.accept("events")));
            actions.add(new EventDetailsDialog.Action("Mark attendance",
                    GlowButton.Style.SECONDARY, () -> navigate.accept("attendance")));
        }
        EventDetailsDialog.show(this, event, registered, alreadyRegistered, actions);
    }

    private void registerStudent(Event event) {
        int choice = JOptionPane.showConfirmDialog(this,
                "Reserve your seat for \"" + event.getEventName() + "\"?",
                "Confirm registration", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            context.registrationService.registerForStudent(
                    AccessControl.current().accountId(), event.getEventId());
            ToastHost.success(this, "You are registered for \"" + event.getEventName() + "\".");
            Confetti.burst(this);
            rebuild();
        } catch (Exception ex) {
            ToastHost.error(this, ex.getMessage());
        }
    }

    private static Color statusColour(EventStatus status) {
        return switch (status) {
            case UPCOMING -> Theme.VIOLET;
            case COMPLETED -> Theme.NEUTRAL;
            case CANCELLED -> Theme.DANGER;
        };
    }

    /** One rounded day tile with hover highlight, date and event chips. */
    private final class DayCell extends RoundedPanel {

        private final LocalDate date;
        private final boolean inMonth;
        private final boolean today;
        private boolean selected;
        private boolean hovered;

        private DayCell(LocalDate date, List<Event> events, boolean inMonth,
                        boolean today, boolean selected) {
            super();
            this.date = date;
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

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    applyColours();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    applyColours();
                }
            });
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
                setFillColor(Theme.alpha(Theme.CARD_SOLID, Theme.isDark() ? 72 : 88));
                setOutlineColor(hovered ? Theme.BORDER : null);
            } else if (selected) {
                setFillColor(Theme.isDark() ? Theme.alpha(Theme.VIOLET, 80) : Theme.ACCENT_LIGHT);
                setOutlineColor(Theme.VIOLET);
            } else if (today) {
                setFillColor(Theme.isDark() ? Theme.alpha(Theme.CYAN, 44)
                        : Theme.alpha(new Color(0xE6FBF9), 190));
                setOutlineColor(hovered ? Theme.CYAN : Theme.alpha(Theme.CYAN, 170));
            } else {
                setFillColor(hovered ? Theme.CARD_HOVER : Theme.CARD_INNER);
                setOutlineColor(hovered ? Theme.alpha(Theme.VIOLET, 150) : Theme.BORDER);
            }
        }

    }

    private static String shorten(String text, int max) {
        String value = text == null ? "" : text.trim();
        return value.length() <= max ? value : value.substring(0, Math.max(0, max - 1)) + "\u2026";
    }
}
