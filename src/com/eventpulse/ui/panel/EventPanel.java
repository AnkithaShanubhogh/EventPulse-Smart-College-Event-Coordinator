package com.eventpulse.ui.panel;

import com.eventpulse.exception.InvalidEventException;
import com.eventpulse.model.Event;
import com.eventpulse.model.EventStatus;
import com.eventpulse.service.EventService;
import com.eventpulse.service.RegistrationService;
import com.eventpulse.service.dto.EventInput;
import com.eventpulse.ui.Refreshable;
import com.eventpulse.ui.Theme;
import com.eventpulse.ui.Ui;
import com.eventpulse.ui.component.CardPanel;
import com.eventpulse.ui.component.Chip;
import com.eventpulse.ui.component.Confetti;
import com.eventpulse.ui.component.FormGrid;
import com.eventpulse.ui.component.MessageLabel;
import com.eventpulse.ui.component.SimpleTableModel;
import com.eventpulse.ui.component.StatusRenderer;
import com.eventpulse.ui.component.ToastHost;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Event creation, editing, cancellation and search. */
public class EventPanel extends JPanel implements Refreshable {

    private final EventService events;
    private final RegistrationService registrations;

    private final JTextField nameField = Ui.field(18, "e.g. TechFusion 2026");
    private final JComboBox<String> categoryBox = new JComboBox<>(new String[]{
            "Technical", "Cultural", "Academic", "Sports", "Workshop", "General"});
    private final JSpinner dateSpinner = dateSpinner(LocalDate.now().plusDays(7));
    private final JTextField venueField = Ui.field(18, "e.g. Main Auditorium");
    private final JSpinner capacitySpinner = new JSpinner(new SpinnerNumberModel(100, 1, 10_000, 10));
    private final JComboBox<EventStatus> statusBox = Ui.combo(EventStatus.values());
    private final JTextArea descriptionArea = Ui.area(4);

    private final JButton addButton = Ui.primary("Add event");
    private final JButton updateButton = Ui.secondary("Update event");
    private final JButton cancelButton = Ui.danger("Cancel event");
    private final JButton deleteButton = Ui.secondary("Delete event");
    private final JButton clearButton = Ui.secondary("Clear form");

    private final JTextField searchField = Ui.field(20, "Search by name, venue or category...");
    private final JComboBox<String> filterBox = new JComboBox<>(new String[]{
            "All statuses", "Upcoming", "Completed", "Cancelled"});

    private final SimpleTableModel model = new SimpleTableModel(
            new String[]{"ID", "Event", "Category", "Date", "Venue", "Capacity", "Registered", "Status"},
            new Class<?>[]{String.class, String.class, String.class, LocalDate.class, String.class,
                    Integer.class, Integer.class, String.class});
    private final JTable table = new JTable(model);
    private final MessageLabel message = new MessageLabel();

    private final Chip allChip = new Chip("All 0", Theme.ACCENT_DARK, Theme.ACCENT_LIGHT);
    private final Chip upcomingChip = new Chip("Upcoming 0", Theme.SUCCESS, Theme.SUCCESS_BG);
    private final Chip completedChip = new Chip("Completed 0", Theme.NEUTRAL, Theme.NEUTRAL_BG);
    private final Chip cancelledChip = new Chip("Cancelled 0", Theme.DANGER, Theme.DANGER_BG);
    private final Chip seatsChip = new Chip("Seats left 0", Theme.WARNING, Theme.WARNING_BG);

    private String selectedId;

    public EventPanel(EventService events, RegistrationService registrations) {
        this.events = events;
        this.registrations = registrations;

        setOpaque(false);
        setLayout(new BorderLayout(16, 0));
        setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));

        add(buildFormCard(), BorderLayout.WEST);
        add(buildListCard(), BorderLayout.CENTER);

        setEditing(false);
        clearForm();
    }

    private CardPanel buildFormCard() {
        CardPanel card = new CardPanel("Event details");
        card.setPreferredSize(new Dimension(400, 0));

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);

        FormGrid grid = new FormGrid();
        grid.addRow("Event name", nameField);
        grid.addRow("Category", categoryBox);
        grid.addRow("Date", dateSpinner);
        grid.addRow("Venue", venueField);
        grid.addRow("Capacity", capacitySpinner);
        grid.addRow("Status", statusBox);
        content.add(grid, BorderLayout.NORTH);

        JPanel description = new JPanel(new BorderLayout(0, 6));
        description.setOpaque(false);
        description.add(Ui.label("Description", 13, Font.PLAIN, Theme.MUTED), BorderLayout.NORTH);
        JScrollPane descScroll = new JScrollPane(descriptionArea);
        descScroll.setPreferredSize(new Dimension(10, 88));
        descScroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        description.add(descScroll, BorderLayout.CENTER);
        content.add(description, BorderLayout.CENTER);

        JPanel actions = new JPanel(new BorderLayout(0, 8));
        actions.setOpaque(false);
        JPanel gridButtons = new JPanel(new GridLayout(2, 2, 8, 8));
        gridButtons.setOpaque(false);
        gridButtons.add(addButton);
        gridButtons.add(updateButton);
        gridButtons.add(cancelButton);
        gridButtons.add(deleteButton);
        actions.add(gridButtons, BorderLayout.NORTH);
        actions.add(clearButton, BorderLayout.CENTER);
        actions.add(message, BorderLayout.SOUTH);
        content.add(actions, BorderLayout.SOUTH);

        card.add(content, BorderLayout.CENTER);

        addButton.addActionListener(e -> addEvent());
        updateButton.addActionListener(e -> updateEvent());
        cancelButton.addActionListener(e -> cancelEvent());
        deleteButton.addActionListener(e -> deleteEvent());
        clearButton.addActionListener(e -> clearForm());

        return card;
    }

    private CardPanel buildListCard() {
        CardPanel card = new CardPanel("All events");

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);

        JPanel toolbar = new JPanel(new BorderLayout(8, 0));
        toolbar.setOpaque(false);
        toolbar.add(searchField, BorderLayout.CENTER);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filters.setOpaque(false);
        filters.add(filterBox);
        JButton refreshButton = Ui.secondary("Refresh");
        refreshButton.addActionListener(e -> loadTable());
        filters.add(refreshButton);
        toolbar.add(filters, BorderLayout.EAST);

        JPanel north = new JPanel(new BorderLayout(0, 10));
        north.setOpaque(false);
        north.add(toolbar, BorderLayout.NORTH);
        north.add(buildChips(), BorderLayout.SOUTH);
        content.add(north, BorderLayout.NORTH);

        Ui.styleTable(table);
        int[] widths = {72, 180, 92, 112, 170, 82, 92, 100};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        table.getColumnModel().getColumn(3).setCellRenderer(Ui.dateRenderer());
        table.getColumnModel().getColumn(5).setCellRenderer(Ui.rightRenderer());
        table.getColumnModel().getColumn(6).setCellRenderer(Ui.rightRenderer());
        table.getColumnModel().getColumn(7).setCellRenderer(new StatusRenderer());
        content.add(Ui.scroll(table), BorderLayout.CENTER);

        card.add(content, BorderLayout.CENTER);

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
        filterBox.addActionListener(e -> loadTable());
        table.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) {
                return;
            }
            int viewRow = table.getSelectedRow();
            if (viewRow < 0) {
                return;
            }
            int row = table.convertRowIndexToModel(viewRow);
            String id = String.valueOf(model.getValueAt(row, 0));
            Event event = findEvent(id);
            if (event != null) {
                fillForm(event);
            }
        });

        return card;
    }

    private JPanel buildChips() {
        JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        chips.setOpaque(false);
        chips.add(allChip);
        chips.add(upcomingChip);
        chips.add(completedChip);
        chips.add(cancelledChip);
        chips.add(seatsChip);
        return chips;
    }

    @Override
    public void onShow() {
        loadTable();
        clearForm();
    }

    private void loadTable() {
        try {
            String filter = String.valueOf(filterBox.getSelectedItem());
            EventStatus wanted = "All statuses".equals(filter)
                    ? null
                    : EventStatus.valueOf(filter.toUpperCase(Locale.ROOT));

            List<Event> matches = events.searchEvents(searchField.getText());
            int upcoming = 0;
            int completed = 0;
            int cancelled = 0;
            int seatsLeft = 0;
            for (Event event : matches) {
                switch (event.getStatus()) {
                    case UPCOMING -> {
                        upcoming++;
                        seatsLeft += Math.max(0, event.getCapacity()
                                - registrations.confirmedCount(event.getEventId()));
                    }
                    case COMPLETED -> completed++;
                    case CANCELLED -> cancelled++;
                }
            }
            allChip.setText("All " + matches.size());
            upcomingChip.setText("Upcoming " + upcoming);
            completedChip.setText("Completed " + completed);
            cancelledChip.setText("Cancelled " + cancelled);
            seatsChip.setText("Seats left " + seatsLeft);

            List<Object[]> rows = new ArrayList<>();
            for (Event event : matches) {
                if (wanted != null && event.getStatus() != wanted) {
                    continue;
                }
                rows.add(new Object[]{
                        event.getEventId(),
                        event.getEventName(),
                        event.getCategory(),
                        event.getEventDate(),
                        event.getVenue(),
                        event.getCapacity(),
                        registrations.confirmedCount(event.getEventId()),
                        event.getStatus().label()
                });
            }
            model.setRows(rows);
        } catch (Exception ex) {
            message.error(ex.getMessage());
        }
    }

    private void addEvent() {
        try {
            Event created = events.createEvent(readInput());
            loadTable();
            clearForm();
            String note = "Event \"" + created.getEventName() + "\" saved as " + created.getEventId() + ".";
            message.success(note);
            ToastHost.success(this, note);
            Confetti.burst(this);
        } catch (Exception ex) {
            message.error(ex.getMessage());
        }
    }

    private void updateEvent() {
        if (selectedId == null) {
            message.error("Select an event from the table first.");
            return;
        }
        try {
            Event updated = events.updateEvent(selectedId, readInput());
            loadTable();
            clearForm();
            message.success("Event \"" + updated.getEventName() + "\" updated.");
            ToastHost.success(this, "Event \"" + updated.getEventName() + "\" updated.");
        } catch (Exception ex) {
            message.error(ex.getMessage());
        }
    }

    private void cancelEvent() {
        Event event = selectedEvent();
        if (event == null) {
            message.error("Select an event from the table first.");
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "Cancel \"" + event.getEventName() + "\"?\n"
                        + "Existing registrations stay on record for reporting.",
                "Cancel event", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            events.cancelEvent(event.getEventId());
            loadTable();
            clearForm();
            message.success("Event cancelled. New registrations are now blocked.");
            ToastHost.info(this, "\"" + event.getEventName() + "\" cancelled. Registration is now closed.");
        } catch (Exception ex) {
            message.error(ex.getMessage());
        }
    }

    private void deleteEvent() {
        Event event = selectedEvent();
        if (event == null) {
            message.error("Select an event from the table first.");
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "Delete \"" + event.getEventName() + "\" permanently?\n"
                        + "Events with registrations cannot be deleted.",
                "Delete event", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            events.deleteEvent(event.getEventId());
            loadTable();
            clearForm();
            message.success("Event \"" + event.getEventName() + "\" deleted.");
            ToastHost.info(this, "\"" + event.getEventName() + "\" deleted permanently.");
        } catch (InvalidEventException ex) {
            message.error(ex.getMessage());
        } catch (Exception ex) {
            message.error(ex.getMessage());
        }
    }

    private EventInput readInput() {
        String category = String.valueOf(categoryBox.getSelectedItem());
        EventStatus status = (EventStatus) statusBox.getSelectedItem();
        return new EventInput(
                nameField.getText(),
                category,
                toLocalDate(dateSpinner),
                venueField.getText(),
                (Integer) capacitySpinner.getValue(),
                descriptionArea.getText(),
                status);
    }

    private void fillForm(Event event) {
        selectedId = event.getEventId();
        nameField.setText(event.getEventName());
        categoryBox.setSelectedItem(event.getCategory());
        dateSpinner.setValue(toDate(event.getEventDate()));
        venueField.setText(event.getVenue());
        capacitySpinner.setValue(event.getCapacity());
        statusBox.setSelectedItem(event.getStatus());
        descriptionArea.setText(event.getDescription());
        setEditing(true);
        message.info("Editing " + event.getEventId() + ". Update or clear the form when done.");
    }

    private void clearForm() {
        selectedId = null;
        nameField.setText("");
        categoryBox.setSelectedIndex(0);
        dateSpinner.setValue(toDate(LocalDate.now().plusDays(7)));
        venueField.setText("");
        capacitySpinner.setValue(100);
        statusBox.setSelectedItem(EventStatus.UPCOMING);
        descriptionArea.setText("");
        table.clearSelection();
        setEditing(false);
        message.clear();
    }

    private void setEditing(boolean editing) {
        addButton.setEnabled(!editing);
        updateButton.setEnabled(editing);
        cancelButton.setEnabled(editing);
        deleteButton.setEnabled(editing);
    }

    private Event selectedEvent() {
        return selectedId == null ? null : findEvent(selectedId);
    }

    private Event findEvent(String id) {
        return events.listEvents().stream()
                .filter(e -> e.getEventId().equals(id))
                .findFirst()
                .orElse(null);
    }

    private static JSpinner dateSpinner(LocalDate date) {
        SpinnerDateModel spinnerModel = new SpinnerDateModel(toDate(date), null, null, java.util.Calendar.DAY_OF_MONTH);
        JSpinner spinner = new JSpinner(spinnerModel);
        spinner.setEditor(new JSpinner.DateEditor(spinner, "dd MMM yyyy"));
        return spinner;
    }

    private static Date toDate(LocalDate date) {
        return Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    private static LocalDate toLocalDate(JSpinner spinner) {
        Date value = (Date) spinner.getValue();
        return value.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }
}
