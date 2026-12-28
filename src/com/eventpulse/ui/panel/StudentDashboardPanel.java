package com.eventpulse.ui.panel;

import com.eventpulse.AppContext;
import com.eventpulse.model.Event;
import com.eventpulse.model.EventStatus;
import com.eventpulse.model.Registration;
import com.eventpulse.model.Student;
import com.eventpulse.security.AccessControl;
import com.eventpulse.service.dto.ParticipantRow;
import com.eventpulse.service.dto.StudentOverview;
import com.eventpulse.ui.Refreshable;
import com.eventpulse.ui.Theme;
import com.eventpulse.ui.Ui;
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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** Personal landing page for a signed-in student. */
public class StudentDashboardPanel extends JPanel implements Refreshable {

    private final AppContext context;
    private final Consumer<String> navigate;

    private final JLabel greeting = Ui.label("Welcome back", 22, Font.BOLD, Color.WHITE);
    private final JLabel identity = Ui.label(" ", 12, Font.PLAIN, new Color(0xCBD5E1));
    private final Chip usnChip = new Chip(" ", Color.WHITE, Theme.alpha(Theme.VIOLET, 150));

    private final StatCard registrationsCard = new StatCard("My registrations", Theme.VIOLET);
    private final StatCard upcomingCard = new StatCard("Upcoming", new Color(0x0EA5E9));
    private final StatCard presentCard = new StatCard("Present", Theme.SUCCESS);
    private final StatCard rateCard = new StatCard("Attendance", Theme.WARNING);

    private final DonutChart donut = new DonutChart();
    private final Chip presentChip = new Chip("Present 0", Theme.SUCCESS, Theme.SUCCESS_BG);
    private final Chip absentChip = new Chip("Absent 0", Theme.DANGER, Theme.DANGER_BG);
    private final Chip unmarkedChip = new Chip("Unmarked 0", Theme.WARNING, Theme.WARNING_BG);

    private final SimpleTableModel upcomingModel = new SimpleTableModel(
            new String[]{"Event", "Date", "Venue", "My status"},
            new Class<?>[]{String.class, LocalDate.class, String.class, String.class});
    private final JTable upcomingTable = new JTable(upcomingModel);
    private final JLabel upcomingNote = Ui.label(" ", 12, Font.PLAIN, Theme.MUTED);
    private final JPanel timeline = new JPanel();
    private final JLabel timelineEmpty = Ui.label("No activity yet.", 12, Font.PLAIN, Theme.MUTED);

    public StudentDashboardPanel(AppContext context, Consumer<String> navigate) {
        this.context = context;
        this.navigate = navigate;

        setOpaque(false);
        setLayout(new BorderLayout(0, 16));
        setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(buildHero());
        top.add(Box.createVerticalStrut(16));
        top.add(buildStats());
        add(top, BorderLayout.NORTH);

        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.weighty = 1;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.gridx = 0;
        gbc.weightx = 0.6;
        gbc.insets = new Insets(0, 0, 0, 16);
        body.add(buildUpcomingCard(), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.4;
        gbc.insets = new Insets(0, 0, 0, 0);
        body.add(buildSideCard(), gbc);

        add(body, BorderLayout.CENTER);
    }

    private RoundedPanel buildHero() {
        RoundedPanel hero = new RoundedPanel(new BorderLayout(16, 0));
        hero.setGradient(Theme.NAVY, Theme.INDIGO);
        hero.setOutlineColor(null);
        hero.setShadow(true);
        hero.setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));
        hero.setPreferredSize(new Dimension(10, 132));
        hero.setMaximumSize(new Dimension(Integer.MAX_VALUE, 132));

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        greeting.setAlignmentX(Component.LEFT_ALIGNMENT);
        identity.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel hint = Ui.label("Explore events, keep track of your seats and watch your participation grow.",
                12, Font.PLAIN, Theme.SIDEBAR_TEXT);
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel chipRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        chipRow.setOpaque(false);
        chipRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        chipRow.add(usnChip);

        text.add(greeting);
        text.add(Box.createVerticalStrut(3));
        text.add(identity);
        text.add(Box.createVerticalStrut(7));
        text.add(chipRow);
        text.add(Box.createVerticalStrut(5));
        text.add(hint);

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.Y_AXIS));
        JButton explore = Ui.cyan("Explore events");
        explore.setAlignmentX(Component.RIGHT_ALIGNMENT);
        explore.setMaximumSize(new Dimension(170, 40));
        explore.addActionListener(e -> navigate.accept("explore"));
        JButton mine = Ui.secondary("My registrations");
        mine.setAlignmentX(Component.RIGHT_ALIGNMENT);
        mine.setMaximumSize(new Dimension(170, 40));
        mine.addActionListener(e -> navigate.accept("registrations"));

        actions.add(Box.createVerticalGlue());
        actions.add(explore);
        actions.add(Box.createVerticalStrut(8));
        actions.add(mine);
        actions.add(Box.createVerticalGlue());

        Hero3DPanel pulse3d = new Hero3DPanel(true);
        pulse3d.setPreferredSize(new Dimension(170, 112));

        hero.add(text, BorderLayout.WEST);
        hero.add(pulse3d, BorderLayout.CENTER);
        hero.add(actions, BorderLayout.EAST);
        return hero;
    }

    private JPanel buildStats() {
        registrationsCard.setOnClick(() -> navigate.accept("registrations"));
        upcomingCard.setOnClick(() -> navigate.accept("explore"));
        presentCard.setOnClick(() -> navigate.accept("attendance"));
        rateCard.setOnClick(() -> navigate.accept("attendance"));
        presentChip.setOnClick(() -> navigate.accept("attendance"));
        absentChip.setOnClick(() -> navigate.accept("attendance"));
        unmarkedChip.setOnClick(() -> navigate.accept("attendance"));

        JPanel stats = new JPanel(new GridLayout(1, 4, 16, 0));
        stats.setOpaque(false);
        stats.add(registrationsCard);
        stats.add(upcomingCard);
        stats.add(presentCard);
        stats.add(rateCard);
        return stats;
    }

    private CardPanel buildUpcomingCard() {
        CardPanel card = new CardPanel("My upcoming events");
        Ui.styleTable(upcomingTable);
        upcomingTable.getColumnModel().getColumn(1).setCellRenderer(Ui.dateRenderer());
        upcomingTable.getColumnModel().getColumn(0).setPreferredWidth(220);
        upcomingTable.getColumnModel().getColumn(2).setPreferredWidth(160);
        upcomingTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && upcomingTable.getSelectedRow() >= 0) {
                    navigate.accept("registrations");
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

    private JPanel buildSideCard() {
        JPanel column = new JPanel();
        column.setOpaque(false);
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        column.add(buildAttendanceCard());
        column.add(Box.createVerticalStrut(16));
        column.add(buildActivityCard());
        return column;
    }

    private CardPanel buildAttendanceCard() {
        CardPanel card = new CardPanel("My attendance");
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 260));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel content = new JPanel(new BorderLayout(12, 0));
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

    private CardPanel buildActivityCard() {
        CardPanel card = new CardPanel("Recent activity");
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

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

    @Override
    public void onShow() {
        String studentId = AccessControl.current().accountId();
        Student student = context.studentService.requireById(studentId);
        StudentOverview overview = context.reportService.studentOverview(studentId);
        welcome(student);
        updateStats(overview);
        loadUpcoming(studentId);
        loadTimeline(studentId);
    }

    private void welcome(Student student) {
        greeting.setText(dailyGreeting() + ", " + firstName(student.getName()) + ".");
        identity.setText(student.getDepartment() + "  |  Semester " + student.getSemester()
                + "  |  " + (student.getEmail().isBlank() ? "No email on file" : student.getEmail()));
        usnChip.setText("USN " + student.getUsn());
    }

    private static String dailyGreeting() {
        int hour = java.time.LocalTime.now().getHour();
        if (hour < 12) {
            return "Good morning";
        }
        if (hour < 17) {
            return "Good afternoon";
        }
        return "Good evening";
    }

    private void updateStats(StudentOverview overview) {
        registrationsCard.setValue(String.valueOf(overview.confirmedRegistrations()));
        registrationsCard.setFootnote("Confirmed seats");
        upcomingCard.setValue(String.valueOf(overview.upcomingRegistrations()));
        upcomingCard.setFootnote("Events still ahead");
        presentCard.setValue(String.valueOf(overview.present()));
        presentCard.setFootnote(overview.absent() + " absent");
        rateCard.setValue(Ui.percent(overview.attendanceRate()));
        rateCard.setFootnote("Present of marked events");

        donut.setData(new int[]{overview.present(), overview.absent(), overview.unmarked()},
                new Color[]{Theme.SUCCESS, Theme.DANGER, Theme.WARNING},
                Ui.percent(overview.attendanceRate()), "attendance");
        presentChip.setText("Present " + overview.present());
        absentChip.setText("Absent " + overview.absent());
        unmarkedChip.setText("Unmarked " + overview.unmarked());
    }

    private void loadUpcoming(String studentId) {
        Map<String, Event> eventById = context.eventService.listEvents().stream()
                .collect(Collectors.toMap(Event::getEventId, e -> e, (a, b) -> a));
        LocalDate today = LocalDate.now();
        List<Registration> upcoming = context.registrationService.registrationsForStudent(studentId).stream()
                .filter(Registration::isConfirmed)
                .filter(r -> {
                    Event event = eventById.get(r.getEventId());
                    return event != null && event.getStatus() == EventStatus.UPCOMING
                            && !event.getEventDate().isBefore(today);
                })
                .sorted(Comparator.comparing(r -> eventById.get(r.getEventId()).getEventDate()))
                .limit(6)
                .toList();

        List<Object[]> rows = new ArrayList<>();
        for (Registration registration : upcoming) {
            Event event = eventById.get(registration.getEventId());
            rows.add(new Object[]{event.getEventName(), event.getEventDate(), event.getVenue(),
                    "Confirmed"});
        }
        upcomingModel.setRows(rows);
        upcomingNote.setText(upcoming.isEmpty()
                ? "No upcoming registrations. Explore events to reserve your next seat."
                : upcoming.size() + " upcoming event(s) on your calendar.");
    }

    private void loadTimeline(String studentId) {
        timeline.removeAll();
        List<ParticipantRow> history = context.attendanceService.forStudent(studentId);
        List<ParticipantRow> recent = history.stream()
                .sorted(Comparator.comparing(ParticipantRow::registrationDate,
                        Comparator.nullsLast(Comparator.naturalOrder())).reversed())
                .limit(5)
                .toList();

        timelineEmpty.setVisible(recent.isEmpty());
        if (recent.isEmpty()) {
            timeline.revalidate();
            timeline.repaint();
            return;
        }

        for (ParticipantRow row : recent) {
            Color tone = row.attendanceStatus().name().equals("PRESENT") ? Theme.SUCCESS
                    : row.attendanceStatus().name().equals("ABSENT") ? Theme.DANGER : Theme.VIOLET;
            String target = row.attendanceStatus().name().equals("UNMARKED")
                    ? "registrations" : "attendance";
            RoundedPanel entry = new RoundedPanel(new BorderLayout(10, 0));
            entry.setFillColor(Theme.CARD_INNER);
            entry.setOutlineColor(null);
            entry.setArc(10);
            entry.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
            entry.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            entry.setAlignmentX(Component.LEFT_ALIGNMENT);
            entry.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));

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
            text.add(Ui.label(row.eventName(), 12, Font.BOLD, Theme.TEXT));
            text.add(Ui.label(row.attendanceStatus().label() + "  |  "
                    + DateUtil.display(row.registrationDate()), 11, Font.PLAIN, Theme.MUTED));

            entry.add(dotWrap, BorderLayout.WEST);
            entry.add(text, BorderLayout.CENTER);
            entry.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    entry.setFillColor(Theme.CARD_HOVER);
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    entry.setFillColor(Theme.CARD_INNER);
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    navigate.accept(target);
                }
            });
            timeline.add(entry);
            timeline.add(Box.createVerticalStrut(4));
        }
        timeline.revalidate();
        timeline.repaint();
    }

    private static String firstName(String name) {
        String value = name == null ? "" : name.trim();
        int space = value.indexOf(' ');
        return space > 0 ? value.substring(0, space) : value;
    }
}
