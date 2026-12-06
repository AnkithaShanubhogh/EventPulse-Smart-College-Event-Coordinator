package com.eventpulse.ui.panel;

import com.eventpulse.model.AttendanceStatus;
import com.eventpulse.model.Event;
import com.eventpulse.service.AttendanceService;
import com.eventpulse.service.EventService;
import com.eventpulse.service.dto.ParticipantRow;
import com.eventpulse.ui.Refreshable;
import com.eventpulse.ui.Theme;
import com.eventpulse.ui.Ui;
import com.eventpulse.ui.component.CardPanel;
import com.eventpulse.ui.component.Chip;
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
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Event roster with Present / Absent marking. Changes are staged locally so a
 * coordinator can review the whole register before committing it with one
 * confirmed save.
 */
public class AttendancePanel extends JPanel implements Refreshable {

    private final AttendanceService attendance;
    private final EventService events;

    private final JComboBox<EventOption> eventBox = new JComboBox<>();
    private final JTextField searchField = Ui.field(15, "Filter by student, USN or dept...");
    private final JButton presentButton = Ui.primary("Mark present");
    private final JButton absentButton = Ui.danger("Mark absent");
    private final JButton allPresentButton = Ui.secondary("Stage all present");
    private final JButton saveButton = Ui.primary("Save attendance");
    private final JButton discardButton = Ui.secondary("Discard changes");
    private final JButton refreshButton = Ui.secondary("Refresh");

    private final SimpleTableModel model = new SimpleTableModel(
            new String[]{"Reg ID", "USN", "Student", "Department", "Semester", "Registered on",
                    "Saved", "Pending", "Marked on"},
            new Class<?>[]{String.class, String.class, String.class, String.class, Integer.class,
                    LocalDate.class, String.class, String.class, LocalDate.class});
    private final JTable table = new JTable(model);

    private final Chip presentChip = new Chip("Present 0", Theme.SUCCESS, Theme.SUCCESS_BG);
    private final Chip absentChip = new Chip("Absent 0", Theme.DANGER, Theme.DANGER_BG);
    private final Chip unmarkedChip = new Chip("Unmarked 0", Theme.WARNING, Theme.WARNING_BG);
    private final Chip dirtyChip = new Chip("No pending changes", Theme.ACCENT_DARK, Theme.ACCENT_LIGHT);
    private final JLabel eventLabel = Ui.label(" ", 13, Font.PLAIN, Theme.MUTED);
    private final MessageLabel message = new MessageLabel();

    private List<ParticipantRow> current = new ArrayList<>();
    private final Map<String, AttendanceStatus> draft = new LinkedHashMap<>();
    private AttendanceStatus statusFilter;
    private boolean suppressEventEvents;

    public AttendancePanel(AttendanceService attendance, EventService events) {
        this.attendance = attendance;
        this.events = events;

        setOpaque(false);
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));

        CardPanel card = new CardPanel("Attendance register");
        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);
        content.add(buildToolbar(), BorderLayout.NORTH);
        content.add(Ui.scroll(table), BorderLayout.CENTER);
        content.add(buildFooter(), BorderLayout.SOUTH);
        card.add(content, BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);

        eventBox.addActionListener(e -> {
            if (!suppressEventEvents) {
                draft.clear();
                loadRoster();
            }
        });
        presentButton.addActionListener(e -> stageSelected(AttendanceStatus.PRESENT));
        absentButton.addActionListener(e -> stageSelected(AttendanceStatus.ABSENT));
        allPresentButton.addActionListener(e -> stageAllPresent());
        saveButton.addActionListener(e -> saveDraft());
        discardButton.addActionListener(e -> discardDraft());
        refreshButton.addActionListener(e -> {
            draft.clear();
            loadEvents();
            loadRoster();
        });
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                rebuildRows();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                rebuildRows();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                rebuildRows();
            }
        });
        presentChip.setOnClick(() -> toggleStatusFilter(AttendanceStatus.PRESENT));
        absentChip.setOnClick(() -> toggleStatusFilter(AttendanceStatus.ABSENT));
        unmarkedChip.setOnClick(() -> toggleStatusFilter(AttendanceStatus.UNMARKED));
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    toggleDoubleClickedRow();
                }
            }
        });

        applyTableRenderers();
        updateActionState();
    }

    private void applyTableRenderers() {
        Ui.styleTable(table);
        int[] widths = {86, 118, 168, 108, 66, 112, 92, 92, 108};
        for (int i = 0; i < widths.length && i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        table.getColumnModel().getColumn(5).setCellRenderer(Ui.dateRenderer());
        table.getColumnModel().getColumn(6).setCellRenderer(new StatusRenderer());
        table.getColumnModel().getColumn(7).setCellRenderer(new StatusRenderer());
        table.getColumnModel().getColumn(8).setCellRenderer(Ui.dateRenderer());
        table.setSelectionMode(javax.swing.ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
    }

    private JPanel buildToolbar() {
        JPanel toolbar = new JPanel(new BorderLayout(10, 6));
        toolbar.setOpaque(false);

        JPanel selector = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        selector.setOpaque(false);
        selector.add(Ui.label("Event", 13, Font.BOLD, Theme.TEXT));
        eventBox.setPreferredSize(new Dimension(300, 30));
        selector.add(eventBox);
        searchField.setPreferredSize(new Dimension(210, 30));
        selector.add(searchField);

        JPanel chips = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        chips.setOpaque(false);
        chips.add(presentChip);
        chips.add(absentChip);
        chips.add(unmarkedChip);

        toolbar.add(selector, BorderLayout.WEST);
        toolbar.add(chips, BorderLayout.EAST);
        toolbar.add(eventLabel, BorderLayout.SOUTH);
        return toolbar;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout(8, 8));
        footer.setOpaque(false);

        JPanel status = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        status.setOpaque(false);
        status.add(dirtyChip);
        status.add(Ui.label("Double-click a row to toggle Present/Absent. Save to apply.",
                12, Font.PLAIN, Theme.MUTED));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(presentButton);
        actions.add(absentButton);
        actions.add(allPresentButton);
        actions.add(discardButton);
        actions.add(saveButton);
        actions.add(refreshButton);

        footer.add(status, BorderLayout.NORTH);
        footer.add(actions, BorderLayout.EAST);
        footer.add(message, BorderLayout.SOUTH);
        return footer;
    }

    @Override
    public void onShow() {
        draft.clear();
        loadEvents();
        loadRoster();
    }

    private void loadEvents() {
        String previous = selectedEventId();
        suppressEventEvents = true;
        try {
            eventBox.removeAllItems();
            for (Event event : events.listEvents()) {
                eventBox.addItem(new EventOption(event.getEventId(),
                        event.getEventName() + "   |   " + DateUtil.display(event.getEventDate())
                                + "   |   " + event.getStatus().label()));
            }
            if (previous != null) {
                for (int i = 0; i < eventBox.getItemCount(); i++) {
                    if (previous.equals(eventBox.getItemAt(i).id())) {
                        eventBox.setSelectedIndex(i);
                        break;
                    }
                }
            }
        } finally {
            suppressEventEvents = false;
        }
    }

    private void loadRoster() {
        message.clear();
        String eventId = selectedEventId();
        if (eventId == null) {
            current = new ArrayList<>();
            model.setRows(new ArrayList<>());
            eventLabel.setText("No events available yet. Create an event first.");
            updateChips(List.of());
            updateActionState();
            return;
        }

        try {
            current = new ArrayList<>(attendance.roster(eventId));
            rebuildRows();
            updateChips(current);

            Event event = events.listEvents().stream()
                    .filter(e -> e.getEventId().equals(eventId))
                    .findFirst().orElse(null);
            eventLabel.setText(current.size() + " confirmed participant(s)"
                    + (event == null ? "." : "  |  Venue: " + event.getVenue()
                    + "  |  Capacity: " + event.getCapacity()));
        } catch (Exception ex) {
            message.error(ex.getMessage());
        }
        updateActionState();
    }

    private void rebuildRows() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
        List<Object[]> rows = new ArrayList<>();
        for (ParticipantRow row : current) {
            if (!query.isEmpty()) {
                String hay = (row.studentName() + " " + row.usn() + " " + row.department()
                        + " " + row.registrationId()).toLowerCase(Locale.ROOT);
                if (!hay.contains(query)) {
                    continue;
                }
            }
            if (statusFilter != null && effectiveStatus(row) != statusFilter) {
                continue;
            }
            AttendanceStatus pending = draft.get(row.registrationId());
            rows.add(new Object[]{
                    row.registrationId(),
                    row.usn(),
                    row.studentName(),
                    row.department(),
                    row.semester(),
                    row.registrationDate(),
                    row.attendanceStatus().label(),
                    pending == null ? "\u2014" : pending.label() + " \u25CF",
                    row.markedDate()
            });
        }
        model.setRows(rows);
        updateChips(current);
    }

    private void toggleStatusFilter(AttendanceStatus target) {
        statusFilter = statusFilter == target ? null : target;
        presentChip.setSelected(statusFilter == AttendanceStatus.PRESENT);
        absentChip.setSelected(statusFilter == AttendanceStatus.ABSENT);
        unmarkedChip.setSelected(statusFilter == AttendanceStatus.UNMARKED);
        rebuildRows();
    }

    private void toggleDoubleClickedRow() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return;
        }
        int rowIndex = table.convertRowIndexToModel(viewRow);
        String registrationId = String.valueOf(model.getValueAt(rowIndex, 0));
        ParticipantRow row = findRow(registrationId);
        if (row == null) {
            return;
        }
        AttendanceStatus next = effectiveStatus(row) == AttendanceStatus.PRESENT
                ? AttendanceStatus.ABSENT
                : AttendanceStatus.PRESENT;
        if (row.attendanceStatus() == next) {
            draft.remove(registrationId);
        } else {
            draft.put(registrationId, next);
        }
        rebuildRows();
        updateActionState();
        message.info(row.studentName() + " staged as " + next.label().toLowerCase(Locale.ROOT) + ".");
    }

    private void updateChips(List<ParticipantRow> rows) {
        int present = 0;
        int absent = 0;
        for (ParticipantRow row : rows) {
            AttendanceStatus status = effectiveStatus(row);
            if (status == AttendanceStatus.PRESENT) {
                present++;
            } else if (status == AttendanceStatus.ABSENT) {
                absent++;
            }
        }
        presentChip.setText("Present " + present);
        absentChip.setText("Absent " + absent);
        unmarkedChip.setText("Unmarked " + Math.max(0, rows.size() - present - absent));
        dirtyChip.setText(draft.isEmpty() ? "No pending changes" : draft.size() + " pending change(s)");
    }

    private AttendanceStatus effectiveStatus(ParticipantRow row) {
        return draft.getOrDefault(row.registrationId(), row.attendanceStatus());
    }

    private void stageSelected(AttendanceStatus status) {
        message.clear();
        int[] viewRows = table.getSelectedRows();
        if (viewRows.length == 0) {
            message.error("Select one or more participants first.");
            return;
        }
        int staged = 0;
        for (int viewRow : viewRows) {
            int rowIndex = table.convertRowIndexToModel(viewRow);
            String registrationId = String.valueOf(model.getValueAt(rowIndex, 0));
            ParticipantRow row = findRow(registrationId);
            if (row == null) {
                continue;
            }
            if (row.attendanceStatus() == status) {
                draft.remove(registrationId);
            } else {
                draft.put(registrationId, status);
            }
            staged++;
        }
        rebuildRows();
        updateActionState();
        message.info(staged + " participant(s) staged as " + status.label().toLowerCase()
                + ". Save to apply.");
    }

    private void stageAllPresent() {
        if (current.isEmpty()) {
            message.error("This event has no confirmed participants to mark.");
            return;
        }
        for (ParticipantRow row : current) {
            if (row.attendanceStatus() == AttendanceStatus.PRESENT) {
                draft.remove(row.registrationId());
            } else {
                draft.put(row.registrationId(), AttendanceStatus.PRESENT);
            }
        }
        rebuildRows();
        updateActionState();
        message.info(draft.isEmpty()
                ? "Everyone is already marked present."
                : "All participants staged as present. Save to apply.");
    }

    private void saveDraft() {
        if (draft.isEmpty()) {
            message.info("There are no pending changes to save.");
            return;
        }
        String eventName = selectedEventId() == null ? "this event" : eventLabelText();
        int choice = JOptionPane.showConfirmDialog(this,
                "Save attendance changes for " + draft.size() + " participant(s) in " + eventName + "?",
                "Confirm attendance", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        int saved = 0;
        String failure = null;
        for (Map.Entry<String, AttendanceStatus> entry : new ArrayList<>(draft.entrySet())) {
            try {
                attendance.mark(entry.getKey(), entry.getValue());
                saved++;
            } catch (Exception ex) {
                if (failure == null) {
                    failure = ex.getMessage();
                }
            }
        }
        draft.clear();
        loadRoster();
        if (failure != null) {
            message.error(saved + " change(s) saved, but one failed: " + failure);
        } else {
            String note = saved + " attendance record(s) saved.";
            message.success(note);
            ToastHost.success(this, note);
        }
    }

    private void discardDraft() {
        if (draft.isEmpty()) {
            message.info("There are no pending changes to discard.");
            return;
        }
        draft.clear();
        rebuildRows();
        updateActionState();
        message.info("Pending attendance changes discarded.");
    }

    private String eventLabelText() {
        EventOption option = (EventOption) eventBox.getSelectedItem();
        if (option == null) {
            return "this event";
        }
        int split = option.label().indexOf("   |   ");
        return split > 0 ? option.label().substring(0, split) : option.label();
    }

    private void updateActionState() {
        boolean hasRows = !current.isEmpty();
        presentButton.setEnabled(hasRows);
        absentButton.setEnabled(hasRows);
        allPresentButton.setEnabled(hasRows);
        saveButton.setEnabled(!draft.isEmpty());
        discardButton.setEnabled(!draft.isEmpty());
    }

    private ParticipantRow findRow(String registrationId) {
        return current.stream()
                .filter(r -> r.registrationId().equals(registrationId))
                .findFirst()
                .orElse(null);
    }

    private String selectedEventId() {
        EventOption option = (EventOption) eventBox.getSelectedItem();
        return option == null ? null : option.id();
    }

    private record EventOption(String id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }
}
