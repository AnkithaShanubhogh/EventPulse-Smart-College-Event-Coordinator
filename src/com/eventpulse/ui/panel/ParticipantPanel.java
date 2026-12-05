package com.eventpulse.ui.panel;

import com.eventpulse.model.Event;
import com.eventpulse.model.Student;
import com.eventpulse.service.EventService;
import com.eventpulse.service.ParticipantService;
import com.eventpulse.service.RegistrationService;
import com.eventpulse.service.StudentService;
import com.eventpulse.service.dto.ParticipantRow;
import com.eventpulse.ui.Refreshable;
import com.eventpulse.ui.Theme;
import com.eventpulse.ui.Ui;
import com.eventpulse.ui.component.CardPanel;
import com.eventpulse.ui.component.Chip;
import com.eventpulse.ui.component.FormGrid;
import com.eventpulse.ui.component.MessageLabel;
import com.eventpulse.ui.component.SimpleTableModel;
import com.eventpulse.ui.component.StatusRenderer;
import com.eventpulse.ui.component.ToastHost;
import com.eventpulse.util.DateUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Searchable participant list with detail and cancellation actions. */
public class ParticipantPanel extends JPanel implements Refreshable {

    private final ParticipantService participants;
    private final EventService events;
    private final RegistrationService registrations;
    private final StudentService students;

    private final JTextField searchField = Ui.field(18, "Search by name, USN or event...");
    private final JComboBox<ParticipantService.SearchField> fieldBox =
            Ui.combo(ParticipantService.SearchField.values());
    private final JComboBox<EventFilter> eventFilter = new JComboBox<>();
    private final JComboBox<String> statusFilter = new JComboBox<>(new String[]{
            "All registrations", "Confirmed", "Cancelled"});
    private final JComboBox<String> attendanceFilter = new JComboBox<>(new String[]{
            "All attendance", "Present", "Absent", "Unmarked"});

    private final SimpleTableModel model = new SimpleTableModel(
            new String[]{"Reg ID", "Name", "USN", "Department", "Semester", "Email",
                    "Event", "Registered on", "Status", "Attendance"},
            new Class<?>[]{String.class, String.class, String.class, String.class, Integer.class,
                    String.class, String.class, LocalDate.class, String.class, String.class});
    private final JTable table = new JTable(model);
    private final JLabel countLabel = Ui.label(" ", 12, Font.PLAIN, Theme.MUTED);
    private final MessageLabel message = new MessageLabel();

    private final Chip confirmedChip = new Chip("Confirmed 0", Theme.SUCCESS, Theme.SUCCESS_BG);
    private final Chip cancelledChip = new Chip("Cancelled 0", Theme.NEUTRAL, Theme.NEUTRAL_BG);
    private final Chip presentChip = new Chip("Present 0", Theme.ACCENT_DARK, Theme.ACCENT_LIGHT);
    private final Chip absentChip = new Chip("Absent 0", Theme.DANGER, Theme.DANGER_BG);
    private final Chip unmarkedChip = new Chip("Unmarked 0", Theme.WARNING, Theme.WARNING_BG);

    private List<ParticipantRow> current = new ArrayList<>();
    private boolean suppressFilterEvents;

    public ParticipantPanel(ParticipantService participants, EventService events,
                            RegistrationService registrations, StudentService students) {
        this.participants = participants;
        this.events = events;
        this.registrations = registrations;
        this.students = students;

        setOpaque(false);
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));

        CardPanel card = new CardPanel("Participants");
        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);
        content.add(buildToolbar(), BorderLayout.NORTH);
        content.add(Ui.scroll(table), BorderLayout.CENTER);
        content.add(buildFooter(), BorderLayout.SOUTH);
        card.add(content, BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                loadTable();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                loadTable();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                loadTable();
            }
        });
        fieldBox.addActionListener(e -> loadTable());
        statusFilter.addActionListener(e -> loadTable());
        attendanceFilter.addActionListener(e -> loadTable());
        eventFilter.addActionListener(e -> {
            if (!suppressFilterEvents) {
                loadTable();
            }
        });
    }

    private JPanel buildToolbar() {
        JPanel toolbar = new JPanel(new BorderLayout(8, 0));
        toolbar.setOpaque(false);
        toolbar.add(searchField, BorderLayout.CENTER);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filters.setOpaque(false);
        filters.add(fieldBox);
        filters.add(eventFilter);
        filters.add(statusFilter);
        filters.add(attendanceFilter);
        JButton refreshButton = Ui.secondary("Refresh");
        refreshButton.addActionListener(e -> {
            refreshFilters();
            loadTable();
        });
        filters.add(refreshButton);
        toolbar.add(filters, BorderLayout.EAST);
        return toolbar;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout(8, 6));
        footer.setOpaque(false);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton detailsButton = Ui.secondary("View details");
        detailsButton.addActionListener(e -> showDetails());
        JButton resetButton = Ui.secondary("Reset portal password");
        resetButton.addActionListener(e -> resetPortalPassword());
        JButton cancelButton = Ui.danger("Cancel registration");
        cancelButton.addActionListener(e -> cancelRegistration());
        actions.add(detailsButton);
        actions.add(resetButton);
        actions.add(cancelButton);

        footer.add(countLabel, BorderLayout.WEST);
        footer.add(actions, BorderLayout.EAST);
        footer.add(buildChips(), BorderLayout.NORTH);
        footer.add(message, BorderLayout.SOUTH);
        return footer;
    }

    private JPanel buildChips() {
        JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        chips.setOpaque(false);
        chips.add(confirmedChip);
        chips.add(cancelledChip);
        chips.add(presentChip);
        chips.add(absentChip);
        chips.add(unmarkedChip);
        return chips;
    }

    @Override
    public void onShow() {
        refreshFilters();
        loadTable();
    }

    private void refreshFilters() {
        String previous = selectedFilterId();
        suppressFilterEvents = true;
        try {
            eventFilter.removeAllItems();
            eventFilter.addItem(new EventFilter(null, "All events"));
            for (Event event : events.listEvents()) {
                eventFilter.addItem(new EventFilter(event.getEventId(), event.getEventName()));
            }
            if (previous != null) {
                for (int i = 0; i < eventFilter.getItemCount(); i++) {
                    if (previous.equals(eventFilter.getItemAt(i).id())) {
                        eventFilter.setSelectedIndex(i);
                        break;
                    }
                }
            }
        } finally {
            suppressFilterEvents = false;
        }
    }

    private void loadTable() {
        try {
            List<ParticipantRow> rows = participants.search(searchField.getText(),
                    (ParticipantService.SearchField) fieldBox.getSelectedItem());

            String eventId = selectedFilterId();
            if (eventId != null) {
                rows = rows.stream().filter(r -> r.eventId().equals(eventId)).toList();
            }

            String registrationScope = String.valueOf(statusFilter.getSelectedItem());
            if ("Confirmed".equals(registrationScope)) {
                rows = rows.stream().filter(ParticipantRow::isConfirmed).toList();
            } else if ("Cancelled".equals(registrationScope)) {
                rows = rows.stream().filter(r -> !r.isConfirmed()).toList();
            }

            String attendanceScope = String.valueOf(attendanceFilter.getSelectedItem());
            if (!"All attendance".equals(attendanceScope)) {
                String wanted = attendanceScope.toUpperCase(java.util.Locale.ROOT)
                        .replace("UNMARKED", "UNMARKED");
                rows = rows.stream()
                        .filter(r -> r.attendanceStatus().name().equals(wanted))
                        .toList();
            }

            current = new ArrayList<>(rows);
            int confirmed = 0;
            int cancelled = 0;
            int present = 0;
            int absent = 0;
            int unmarked = 0;
            for (ParticipantRow row : rows) {
                if (row.isConfirmed()) {
                    confirmed++;
                } else {
                    cancelled++;
                }
                switch (row.attendanceStatus()) {
                    case PRESENT -> present++;
                    case ABSENT -> absent++;
                    default -> unmarked++;
                }
            }
            confirmedChip.setText("Confirmed " + confirmed);
            cancelledChip.setText("Cancelled " + cancelled);
            presentChip.setText("Present " + present);
            absentChip.setText("Absent " + absent);
            unmarkedChip.setText("Unmarked " + unmarked);

            List<Object[]> data = new ArrayList<>();
            for (ParticipantRow row : rows) {
                data.add(new Object[]{
                        row.registrationId(),
                        row.studentName(),
                        row.usn(),
                        row.department(),
                        row.semester(),
                        row.email(),
                        row.eventName(),
                        row.registrationDate(),
                        row.registrationStatus().label(),
                        row.attendanceStatus().label()
                });
            }

            Ui.styleTable(table);
            int[] widths = {86, 150, 118, 100, 64, 190, 170, 110, 96, 96};
            for (int i = 0; i < widths.length && i < table.getColumnCount(); i++) {
                table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
            }
            table.getColumnModel().getColumn(7).setCellRenderer(Ui.dateRenderer());
            table.getColumnModel().getColumn(8).setCellRenderer(new StatusRenderer());
            table.getColumnModel().getColumn(9).setCellRenderer(new StatusRenderer());

            model.setRows(data);
            countLabel.setText(rows.size() + " record(s)");
        } catch (Exception ex) {
            message.error(ex.getMessage());
        }
    }

    private void showDetails() {
        ParticipantRow row = selectedRow();
        if (row == null) {
            message.error("Select a participant row first.");
            return;
        }

        StringBuilder details = new StringBuilder();
        details.append("Registration   : ").append(row.registrationId()).append('\n');
        details.append("Student        : ").append(row.studentName()).append(" (").append(row.usn()).append(")\n");
        details.append("Department     : ").append(row.department()).append(", Semester ").append(row.semester()).append('\n');
        details.append("Email          : ").append(row.email().isBlank() ? "-" : row.email()).append('\n');
        details.append('\n');
        details.append("Event          : ").append(row.eventName()).append('\n');
        details.append("Registered on  : ").append(DateUtil.display(row.registrationDate())).append('\n');
        details.append("Status         : ").append(row.registrationStatus().label()).append('\n');
        details.append("Attendance     : ").append(row.attendanceStatus().label());
        if (row.markedDate() != null) {
            details.append(" (marked ").append(DateUtil.display(row.markedDate())).append(')');
        }
        details.append('\n');

        JTextArea area = new JTextArea(details.toString());
        area.setEditable(false);
        area.setFont(Theme.font(Font.PLAIN, 13));
        area.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JScrollPane pane = new JScrollPane(area);
        pane.setPreferredSize(new Dimension(440, 290));
        JOptionPane.showMessageDialog(this, pane, "Participant details",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void cancelRegistration() {
        ParticipantRow row = selectedRow();
        if (row == null) {
            message.error("Select a participant row first.");
            return;
        }
        if (!row.isConfirmed()) {
            message.error("This registration is already cancelled.");
            return;
        }

        int choice = JOptionPane.showConfirmDialog(this,
                "Cancel the registration of " + row.studentName() + " for " + row.eventName() + "?\n"
                        + "Any attendance recorded for this registration will be removed.",
                "Cancel registration", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            registrations.cancelRegistration(row.registrationId());
            loadTable();
            message.success("Registration " + row.registrationId() + " cancelled. The seat is now free.");
            ToastHost.info(this, "Registration cancelled. The seat is now free.");
        } catch (Exception ex) {
            message.error(ex.getMessage());
        }
    }

    private void resetPortalPassword() {
        ParticipantRow row = selectedRow();
        if (row == null) {
            message.error("Select a participant row first.");
            return;
        }
        JPasswordField password = new JPasswordField(16);
        JPasswordField confirm = new JPasswordField(16);
        password.setEchoChar('\u2022');
        confirm.setEchoChar('\u2022');

        FormGrid grid = new FormGrid();
        grid.addRow("Student", Ui.label(row.studentName() + " (" + row.usn() + ")",
                13, Font.BOLD, Theme.TEXT));
        grid.addRow("New password", password);
        grid.addRow("Confirm", confirm);

        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);
        panel.add(grid, BorderLayout.NORTH);
        panel.add(Ui.label("The student can sign in to the portal with this new password.",
                11, Font.PLAIN, Theme.MUTED), BorderLayout.SOUTH);

        int choice = JOptionPane.showConfirmDialog(this, panel, "Reset portal password",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            if (!java.util.Arrays.equals(password.getPassword(), confirm.getPassword())) {
                message.error("Password and confirmation do not match.");
                return;
            }
            students.resetPassword(row.studentId(), password.getPassword());
            message.success("Portal password reset for " + row.studentName() + ".");
            ToastHost.success(this, "Portal password reset for " + row.studentName() + ".");
        } catch (Exception ex) {
            message.error(ex.getMessage());
        }
    }

    private ParticipantRow selectedRow() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int row = table.convertRowIndexToModel(viewRow);
        String registrationId = String.valueOf(model.getValueAt(row, 0));
        return current.stream()
                .filter(r -> r.registrationId().equals(registrationId))
                .findFirst()
                .orElse(null);
    }

    private String selectedFilterId() {
        EventFilter filter = (EventFilter) eventFilter.getSelectedItem();
        return filter == null ? null : filter.id();
    }

    private record EventFilter(String id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }
}
