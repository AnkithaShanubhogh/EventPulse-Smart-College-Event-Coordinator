package com.eventpulse.ui.panel;

import com.eventpulse.AppContext;
import com.eventpulse.model.Event;
import com.eventpulse.security.AccessControl;
import com.eventpulse.service.dto.ParticipantRow;
import com.eventpulse.service.dto.StudentOverview;
import com.eventpulse.ui.Refreshable;
import com.eventpulse.ui.Theme;
import com.eventpulse.ui.Ui;
import com.eventpulse.ui.component.CardPanel;
import com.eventpulse.ui.component.Chip;
import com.eventpulse.ui.component.DonutChart;
import com.eventpulse.ui.component.MessageLabel;
import com.eventpulse.ui.component.SimpleTableModel;
import com.eventpulse.ui.component.StatusRenderer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/** Read-only personal participation and attendance history for a student. */
public class MyAttendancePanel extends JPanel implements Refreshable {

    private final AppContext context;

    private final DonutChart donut = new DonutChart();
    private final Chip presentChip = new Chip("Present 0", Theme.SUCCESS, Theme.SUCCESS_BG);
    private final Chip absentChip = new Chip("Absent 0", Theme.DANGER, Theme.DANGER_BG);
    private final Chip unmarkedChip = new Chip("Unmarked 0", Theme.WARNING, Theme.WARNING_BG);
    private final JLabel rateLabel = Ui.label("0%", 26, Font.BOLD, Theme.TEXT);
    private final JLabel rateFootnote = Ui.label(" ", 12, Font.PLAIN, Theme.MUTED);

    private final JTextField searchField = Ui.field(18, "Search my events...");
    private final JComboBox<String> statusBox = new JComboBox<>(new String[]{
            "All", "Present", "Absent", "Unmarked"});
    private final JLabel countLabel = Ui.label(" ", 12, Font.PLAIN, Theme.MUTED);
    private final MessageLabel message = new MessageLabel();

    private final SimpleTableModel model = new SimpleTableModel(
            new String[]{"Event", "Event date", "Venue", "Registered on", "Attendance", "Marked on"},
            new Class<?>[]{String.class, LocalDate.class, String.class, LocalDate.class, String.class,
                    LocalDate.class});
    private final JTable table = new JTable(model);

    private List<ParticipantRow> history = new ArrayList<>();

    public MyAttendancePanel(AppContext context) {
        this.context = context;

        setOpaque(false);
        setLayout(new BorderLayout(0, 16));
        setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));

        JPanel top = new JPanel(new GridLayout(1, 2, 16, 0));
        top.setOpaque(false);
        top.setPreferredSize(new Dimension(10, 224));
        top.add(buildDonutCard());
        top.add(buildSummaryCard());
        add(top, BorderLayout.NORTH);

        add(buildTableCard(), BorderLayout.CENTER);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilter();
            }
        });
        statusBox.addActionListener(e -> applyFilter());
    }

    private CardPanel buildDonutCard() {
        CardPanel card = new CardPanel("Attendance breakdown");
        JPanel content = new JPanel(new BorderLayout(10, 0));
        content.setOpaque(false);
        donut.setPreferredSize(new Dimension(180, 180));
        content.add(donut, BorderLayout.WEST);

        JPanel chips = new JPanel();
        chips.setOpaque(false);
        chips.setLayout(new BoxLayout(chips, BoxLayout.Y_AXIS));
        presentChip.setAlignmentX(Component.LEFT_ALIGNMENT);
        absentChip.setAlignmentX(Component.LEFT_ALIGNMENT);
        unmarkedChip.setAlignmentX(Component.LEFT_ALIGNMENT);
        chips.add(Box.createVerticalGlue());
        chips.add(presentChip);
        chips.add(Box.createVerticalStrut(7));
        chips.add(absentChip);
        chips.add(Box.createVerticalStrut(7));
        chips.add(unmarkedChip);
        chips.add(Box.createVerticalGlue());
        content.add(chips, BorderLayout.CENTER);

        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private CardPanel buildSummaryCard() {
        CardPanel card = new CardPanel("Participation summary");
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JLabel caption = Ui.label("PRESENT RATE", 10, Font.BOLD, Theme.MUTED);
        caption.setAlignmentX(Component.LEFT_ALIGNMENT);
        rateLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        rateFootnote.setAlignmentX(Component.LEFT_ALIGNMENT);

        content.add(Box.createVerticalGlue());
        content.add(caption);
        content.add(Box.createVerticalStrut(4));
        content.add(rateLabel);
        content.add(Box.createVerticalStrut(4));
        content.add(rateFootnote);
        content.add(Box.createVerticalStrut(14));
        content.add(Ui.label("Attendance is marked by the event coordinator. "
                + "If a record looks wrong, contact the administrator.", 11, Font.PLAIN, Theme.MUTED));
        content.add(Box.createVerticalGlue());

        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private CardPanel buildTableCard() {
        CardPanel card = new CardPanel("My participation history");
        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);

        JPanel toolbar = new JPanel(new BorderLayout(8, 0));
        toolbar.setOpaque(false);
        toolbar.add(searchField, BorderLayout.CENTER);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filters.setOpaque(false);
        filters.add(statusBox);
        filters.add(countLabel);
        toolbar.add(filters, BorderLayout.EAST);
        content.add(toolbar, BorderLayout.NORTH);

        Ui.styleTable(table);
        int[] widths = {220, 110, 160, 112, 104, 112};
        for (int i = 0; i < widths.length && i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        table.getColumnModel().getColumn(1).setCellRenderer(Ui.dateRenderer());
        table.getColumnModel().getColumn(3).setCellRenderer(Ui.dateRenderer());
        table.getColumnModel().getColumn(4).setCellRenderer(new StatusRenderer());
        table.getColumnModel().getColumn(5).setCellRenderer(Ui.dateRenderer());
        content.add(Ui.scroll(table), BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(message, BorderLayout.WEST);
        content.add(footer, BorderLayout.SOUTH);

        card.add(content, BorderLayout.CENTER);
        return card;
    }

    @Override
    public void onShow() {
        message.clear();
        String studentId = AccessControl.current().accountId();
        try {
            history = context.attendanceService.forStudent(studentId);
            StudentOverview overview = context.reportService.studentOverview(studentId);
            donut.setData(new int[]{overview.present(), overview.absent(), overview.unmarked()},
                    new Color[]{Theme.SUCCESS, Theme.DANGER, Theme.WARNING},
                    Ui.percent(overview.attendanceRate()), "attendance");
            presentChip.setText("Present " + overview.present());
            absentChip.setText("Absent " + overview.absent());
            unmarkedChip.setText("Unmarked " + overview.unmarked());
            rateLabel.setText(Ui.percent(overview.attendanceRate()));
            rateFootnote.setText(overview.confirmedRegistrations() + " confirmed event(s)  |  "
                    + overview.present() + " present");
            applyFilter();
        } catch (Exception ex) {
            message.error(ex.getMessage());
        }
    }

    private void applyFilter() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
        String status = String.valueOf(statusBox.getSelectedItem());

        Map<String, Event> eventById = context.eventService.listEvents().stream()
                .collect(Collectors.toMap(Event::getEventId, e -> e, (a, b) -> a));
        List<Object[]> rows = new ArrayList<>();
        for (ParticipantRow row : history) {
            if (!"All".equals(status)
                    && !row.attendanceStatus().name().equals(status.toUpperCase(Locale.ROOT))) {
                continue;
            }
            if (!query.isEmpty() && !row.eventName().toLowerCase(Locale.ROOT).contains(query)) {
                continue;
            }
            Event event = eventById.get(row.eventId());
            rows.add(new Object[]{
                    row.eventName(),
                    event == null ? null : event.getEventDate(),
                    event == null ? "" : event.getVenue(),
                    row.registrationDate(),
                    row.attendanceStatus().label(),
                    row.markedDate()
            });
        }
        model.setRows(rows);
        countLabel.setText(rows.size() + " record(s)");
    }
}
