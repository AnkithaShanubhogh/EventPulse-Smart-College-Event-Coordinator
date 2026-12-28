package com.eventpulse.ui.panel;

import com.eventpulse.service.ReportService;
import com.eventpulse.service.dto.DashboardStats;
import com.eventpulse.service.dto.EventSummary;
import com.eventpulse.service.dto.ParticipantRow;
import com.eventpulse.service.dto.TimelineEntry;
import com.eventpulse.ui.Refreshable;
import com.eventpulse.ui.Theme;
import com.eventpulse.ui.Ui;
import com.eventpulse.ui.component.ActivityChart;
import com.eventpulse.ui.component.CardPanel;
import com.eventpulse.ui.component.Chip;
import com.eventpulse.ui.component.DonutChart;
import com.eventpulse.ui.component.Hero3DPanel;
import com.eventpulse.ui.component.RoundedPanel;
import com.eventpulse.ui.component.SimpleTableModel;
import com.eventpulse.ui.component.StatCard;
import com.eventpulse.util.DateUtil;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Command centre: headline metrics, charts, upcoming events and live activity. */
public class DashboardPanel extends JPanel implements Refreshable {

    private final ReportService reports;
    private final Consumer<String> navigate;

    private final StatCard eventsCard = new StatCard("Total events", Theme.ACCENT);
    private final StatCard registrationsCard = new StatCard("Registrations", new Color(0x0EA5E9));
    private final StatCard seatsCard = new StatCard("Seats available", Theme.SUCCESS);
    private final StatCard attendanceCard = new StatCard("Attendance", Theme.WARNING);

    private final ActivityChart activityChart = new ActivityChart();
    private final DonutChart donut = new DonutChart();
    private final Chip presentChip = new Chip("Present 0", Theme.SUCCESS, Theme.SUCCESS_BG);
    private final Chip absentChip = new Chip("Absent 0", Theme.DANGER, Theme.DANGER_BG);
    private final Chip unmarkedChip = new Chip("Unmarked 0", Theme.WARNING, Theme.WARNING_BG);
    private final JLabel chartCaption = Ui.label(" ", 12, Font.PLAIN, Theme.MUTED);

    private final SimpleTableModel upcomingModel = new SimpleTableModel(
            new String[]{"Event", "Date", "Venue", "Seats left"},
            new Class<?>[]{String.class, LocalDate.class, String.class, Integer.class});
    private final JTable upcomingTable = new JTable(upcomingModel);
    private final JLabel upcomingNote = Ui.label(" ", 12, Font.PLAIN, Theme.MUTED);

    private final SimpleTableModel recentModel = new SimpleTableModel(
            new String[]{"Student", "Event", "Registered on"},
            new Class<?>[]{String.class, String.class, LocalDate.class});
    private final JTable recentTable = new JTable(recentModel);
    private final JLabel recentNote = Ui.label(" ", 12, Font.PLAIN, Theme.MUTED);

    private final JPanel timeline = new JPanel();
    private final JLabel timelineEmpty = Ui.label("No activity recorded yet.", 12, Font.PLAIN, Theme.MUTED);

    public DashboardPanel(ReportService reports, Consumer<String> navigate) {
        this.reports = reports;
        this.navigate = navigate;

        setOpaque(false);
        setLayout(new BorderLayout(0, 16));
        setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));

        eventsCard.setOnClick(() -> navigate.accept("events"));
        registrationsCard.setOnClick(() -> navigate.accept("participants"));
        seatsCard.setOnClick(() -> navigate.accept("register"));
        attendanceCard.setOnClick(() -> navigate.accept("attendance"));

        presentChip.setOnClick(() -> navigate.accept("attendance"));
        absentChip.setOnClick(() -> navigate.accept("attendance"));
        unmarkedChip.setOnClick(() -> navigate.accept("attendance"));

        JPanel stats = new JPanel(new GridLayout(1, 4, 16, 0));
        stats.setOpaque(false);
        stats.add(eventsCard);
        stats.add(registrationsCard);
        stats.add(seatsCard);
        stats.add(attendanceCard);
        add(stats, BorderLayout.NORTH);

        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1;

        addRow(body, gbc, 0, buildActivityCard(), 0.63, buildDonutCard(), 0.37);
        addRow(body, gbc, 1, buildUpcomingCard(), 0.63, buildQuickCard(navigate), 0.37);
        addRow(body, gbc, 2, buildRecentCard(), 0.63, buildTimelineCard(), 0.37);

        add(Ui.transparentScroll(body), BorderLayout.CENTER);
    }

    private void addRow(JPanel body, GridBagConstraints gbc, int row, JPanel left, double leftWeight,
                        JPanel right, double rightWeight) {
        gbc.gridy = row;
        gbc.gridx = 0;
        gbc.weightx = leftWeight;
        gbc.insets = new Insets(row == 0 ? 0 : 16, 0, 0, 16);
        body.add(left, gbc);

        gbc.gridx = 1;
        gbc.weightx = rightWeight;
        gbc.insets = new Insets(row == 0 ? 0 : 16, 0, 0, 0);
        body.add(right, gbc);
    }

    private CardPanel buildActivityCard() {
        CardPanel card = new CardPanel("Registration activity");
        card.setPreferredSize(new Dimension(10, 228));

        activityChart.setPreferredSize(new Dimension(10, 150));
        JPanel content = new JPanel(new BorderLayout(0, 6));
        content.setOpaque(false);
        content.add(activityChart, BorderLayout.CENTER);
        content.add(chartCaption, BorderLayout.SOUTH);
        chartCaption.setText("Confirmed registrations over the last 7 days");

        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private CardPanel buildDonutCard() {
        CardPanel card = new CardPanel("Attendance analytics");
        card.setPreferredSize(new Dimension(10, 228));

        JPanel content = new JPanel(new BorderLayout(8, 0));
        content.setOpaque(false);
        donut.setPreferredSize(new Dimension(170, 170));
        content.add(donut, BorderLayout.WEST);

        JPanel chips = new JPanel();
        chips.setOpaque(false);
        chips.setLayout(new BoxLayout(chips, BoxLayout.Y_AXIS));
        presentChip.setAlignmentX(Component.LEFT_ALIGNMENT);
        absentChip.setAlignmentX(Component.LEFT_ALIGNMENT);
        unmarkedChip.setAlignmentX(Component.LEFT_ALIGNMENT);
        chips.add(Box.createVerticalGlue());
        chips.add(presentChip);
        chips.add(Box.createVerticalStrut(6));
        chips.add(absentChip);
        chips.add(Box.createVerticalStrut(6));
        chips.add(unmarkedChip);
        chips.add(Box.createVerticalGlue());
        content.add(chips, BorderLayout.CENTER);

        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private CardPanel buildUpcomingCard() {
        CardPanel card = new CardPanel("Upcoming events");
        card.setPreferredSize(new Dimension(10, 248));

        Ui.styleTable(upcomingTable);
        upcomingTable.getColumnModel().getColumn(1).setCellRenderer(Ui.dateRenderer());
        upcomingTable.getColumnModel().getColumn(3).setCellRenderer(Ui.rightRenderer());
        upcomingTable.getColumnModel().getColumn(0).setPreferredWidth(220);
        upcomingTable.getColumnModel().getColumn(2).setPreferredWidth(170);
        upcomingTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && upcomingTable.getSelectedRow() >= 0) {
                    navigate.accept("events");
                }
            }
        });

        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setOpaque(false);
        content.add(Ui.scroll(upcomingTable), BorderLayout.CENTER);
        content.add(upcomingNote, BorderLayout.SOUTH);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private CardPanel buildRecentCard() {
        CardPanel card = new CardPanel("Recent registrations");
        card.setPreferredSize(new Dimension(10, 248));

        Ui.styleTable(recentTable);
        recentTable.getColumnModel().getColumn(2).setCellRenderer(Ui.dateRenderer());
        recentTable.getColumnModel().getColumn(0).setPreferredWidth(160);
        recentTable.getColumnModel().getColumn(1).setPreferredWidth(220);
        recentTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && recentTable.getSelectedRow() >= 0) {
                    navigate.accept("participants");
                }
            }
        });

        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setOpaque(false);
        content.add(Ui.scroll(recentTable), BorderLayout.CENTER);
        content.add(recentNote, BorderLayout.SOUTH);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private CardPanel buildQuickCard(Consumer<String> navigate) {
        CardPanel card = new CardPanel("Quick actions & 3D pulse");
        card.setPreferredSize(new Dimension(10, 248));

        JPanel content = new JPanel(new BorderLayout(12, 0));
        content.setOpaque(false);

        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        buttons.setLayout(new BoxLayout(buttons, BoxLayout.Y_AXIS));

        buttons.add(actionButton("Create event", () -> navigate.accept("events"), true));
        buttons.add(Box.createVerticalStrut(7));
        buttons.add(actionButton("Register student", () -> navigate.accept("register"), false));
        buttons.add(Box.createVerticalStrut(7));
        buttons.add(actionButton("Mark attendance", () -> navigate.accept("attendance"), false));
        buttons.add(Box.createVerticalStrut(7));
        buttons.add(actionButton("Open reports", () -> navigate.accept("reports"), false));
        buttons.add(Box.createVerticalGlue());

        RoundedPanel holoCard = new RoundedPanel(new BorderLayout(0, 2));
        holoCard.setGradient(Theme.NAVY, Theme.INDIGO);
        holoCard.setOutlineColor(Theme.alpha(Theme.VIOLET, 120));
        holoCard.setArc(16);
        holoCard.setPreferredSize(new Dimension(142, 170));
        holoCard.setBorder(BorderFactory.createEmptyBorder(6, 6, 8, 6));
        Hero3DPanel pulse3d = new Hero3DPanel(true);
        JLabel caption = Ui.label("DRAG 3D CORE", 9, Font.BOLD, Theme.SIDEBAR_MUTED);
        caption.setHorizontalAlignment(SwingConstants.CENTER);
        holoCard.add(pulse3d, BorderLayout.CENTER);
        holoCard.add(caption, BorderLayout.SOUTH);

        content.add(buttons, BorderLayout.CENTER);
        content.add(holoCard, BorderLayout.EAST);

        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private CardPanel buildTimelineCard() {
        CardPanel card = new CardPanel("Activity timeline");
        card.setPreferredSize(new Dimension(10, 248));

        timeline.setOpaque(false);
        timeline.setLayout(new BoxLayout(timeline, BoxLayout.Y_AXIS));

        JPanel content = new JPanel(new BorderLayout());
        content.setOpaque(false);
        content.add(timeline, BorderLayout.NORTH);
        content.add(timelineEmpty, BorderLayout.CENTER);
        timelineEmpty.setBorder(BorderFactory.createEmptyBorder(6, 2, 0, 0));
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JButton actionButton(String text, Runnable action, boolean primary) {
        JButton button = primary ? Ui.primary(text) : Ui.secondary(text);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.addActionListener(e -> action.run());
        return button;
    }

    @Override
    public void onShow() {
        DashboardStats stats = reports.dashboard();

        eventsCard.setValue(String.valueOf(stats.totalEvents()));
        eventsCard.setFootnote("Across all statuses");
        registrationsCard.setValue(String.valueOf(stats.confirmedRegistrations()));
        registrationsCard.setFootnote("Confirmed, active events");
        seatsCard.setValue(String.valueOf(stats.availableSeats()));
        seatsCard.setFootnote("of " + stats.totalCapacity() + " total seats");
        attendanceCard.setValue(Ui.percent(stats.attendanceRate()));
        attendanceCard.setFootnote(stats.presentCount() + " present, " + stats.absentCount() + " absent");

        presentChip.setText("Present " + stats.presentCount());
        absentChip.setText("Absent " + stats.absentCount());
        unmarkedChip.setText("Unmarked " + stats.unmarkedCount());
        donut.setData(new int[]{stats.presentCount(), stats.absentCount(), stats.unmarkedCount()},
                new Color[]{Theme.SUCCESS, Theme.DANGER, Theme.WARNING},
                Ui.percent(stats.attendanceRate()), "attendance");

        int[] activity = reports.registrationActivity(7);
        String[] labels = new String[activity.length];
        LocalDate start = LocalDate.now().minusDays(activity.length - 1L);
        DateTimeFormatter format = DateTimeFormatter.ofPattern("EEE", Locale.ROOT);
        for (int i = 0; i < activity.length; i++) {
            labels[i] = start.plusDays(i).format(format);
        }
        activityChart.setData(activity, labels);
        int weekTotal = java.util.Arrays.stream(activity).sum();
        chartCaption.setText("Confirmed registrations over the last 7 days  |  " + weekTotal + " total");

        List<EventSummary> upcoming = reports.upcomingSummaries(6);
        List<Object[]> rows = new ArrayList<>();
        for (EventSummary summary : upcoming) {
            rows.add(new Object[]{
                    summary.event().getEventName(),
                    summary.event().getEventDate(),
                    summary.event().getVenue(),
                    summary.available()
            });
        }
        upcomingModel.setRows(rows);
        upcomingNote.setText(upcoming.isEmpty()
                ? "No upcoming events. Create one to get started."
                : String.format(Locale.ROOT, "%d upcoming event(s). Open Events to manage details.",
                upcoming.size()));

        List<ParticipantRow> recent = reports.recentRegistrations(6);
        List<Object[]> recentRows = new ArrayList<>();
        for (ParticipantRow row : recent) {
            recentRows.add(new Object[]{row.studentName(), row.eventName(), row.registrationDate()});
        }
        recentModel.setRows(recentRows);
        recentNote.setText(recent.isEmpty()
                ? "No confirmed registrations yet."
                : "Newest " + recent.size() + " confirmed registration(s).");

        loadTimeline(reports.recentActivity(6));
    }

    private void loadTimeline(List<TimelineEntry> entries) {
        timeline.removeAll();
        timelineEmpty.setVisible(entries.isEmpty());
        for (TimelineEntry entry : entries) {
            Color tone = switch (entry.tone()) {
                case "green" -> Theme.SUCCESS;
                case "red" -> Theme.DANGER;
                default -> Theme.VIOLET;
            };
            String target = switch (entry.tone()) {
                case "green" -> "attendance";
                case "red" -> "events";
                default -> "participants";
            };
            RoundedPanel row = new RoundedPanel(new BorderLayout(10, 0));
            row.setFillColor(Theme.CARD_INNER);
            row.setOutlineColor(null);
            row.setArc(10);
            row.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
            row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));

            RoundedPanel dot = new RoundedPanel();
            dot.setFillColor(tone);
            dot.setOutlineColor(null);
            dot.setArc(999);
            dot.setPreferredSize(new Dimension(9, 9));
            dot.setMaximumSize(new Dimension(9, 9));
            JPanel dotWrap = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 5));
            dotWrap.setOpaque(false);
            dotWrap.add(dot);

            JPanel text = new JPanel();
            text.setOpaque(false);
            text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
            text.add(Ui.label(entry.title(), 12, Font.BOLD, Theme.TEXT));
            text.add(Ui.label(shorten(entry.detail(), 60)
                    + (entry.date() == null ? "" : "  |  " + DateUtil.display(entry.date())),
                    11, Font.PLAIN, Theme.MUTED));

            row.add(dotWrap, BorderLayout.WEST);
            row.add(text, BorderLayout.CENTER);
            row.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    row.setFillColor(Theme.CARD_HOVER);
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    row.setFillColor(Theme.CARD_INNER);
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    navigate.accept(target);
                }
            });
            timeline.add(row);
            timeline.add(Box.createVerticalStrut(4));
        }
        timeline.revalidate();
        timeline.repaint();
    }

    private static String shorten(String text, int max) {
        String value = text == null ? "" : text.trim();
        return value.length() <= max ? value : value.substring(0, Math.max(0, max - 1)) + "\u2026";
    }
}
