package com.eventpulse.ui.panel;

import com.eventpulse.model.Event;
import com.eventpulse.model.Registration;
import com.eventpulse.service.EventService;
import com.eventpulse.service.ParticipantService;
import com.eventpulse.service.RegistrationService;
import com.eventpulse.service.dto.ParticipantRow;
import com.eventpulse.service.dto.StudentInput;
import com.eventpulse.ui.Refreshable;
import com.eventpulse.ui.Theme;
import com.eventpulse.ui.Ui;
import com.eventpulse.ui.component.CardPanel;
import com.eventpulse.ui.component.Confetti;
import com.eventpulse.ui.component.FormGrid;
import com.eventpulse.ui.component.MessageLabel;
import com.eventpulse.ui.component.SimpleTableModel;
import com.eventpulse.ui.component.StatusRenderer;
import com.eventpulse.ui.component.ToastHost;
import com.eventpulse.util.DateUtil;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Student registration form with a live capacity summary. */
public class RegistrationPanel extends JPanel implements Refreshable {

    private final RegistrationService registrations;
    private final EventService events;
    private final ParticipantService participants;

    private final JTextField usnField = Ui.field(14, "1AB21CS001");
    private final JTextField nameField = Ui.field(14, "Full name");
    private final JComboBox<String> departmentBox = new JComboBox<>(new String[]{
            "CSE", "ISE", "ECE", "EEE", "Mechanical", "Civil", "Other"});
    private final JSpinner semesterSpinner = new JSpinner(new SpinnerNumberModel(1, 1, 8, 1));
    private final JTextField emailField = Ui.field(14, "Optional");
    private final JComboBox<EventOption> eventBox = new JComboBox<>();

    private final JButton registerButton = Ui.primary("Register student");
    private final JButton clearButton = Ui.secondary("Clear");

    private final JLabel eventNameLabel = Ui.label("No upcoming event", 20, Font.BOLD, Theme.TEXT);
    private final JLabel eventMetaLabel = Ui.label(" ", 13, Font.PLAIN, Theme.MUTED);
    private final JLabel seatsLabel = Ui.label(" ", 13, Font.BOLD, Theme.SUCCESS);
    private final JLabel capacityLabel = Ui.label(" ", 12, Font.PLAIN, Theme.MUTED);
    private final JProgressBar progressBar = new JProgressBar(0, 100);
    private final JTextArea eventDescription = Ui.area(2);

    private final SimpleTableModel recentModel = new SimpleTableModel(
            new String[]{"Student", "USN", "Event", "Registered on", "Status"},
            new Class<?>[]{String.class, String.class, String.class, LocalDate.class, String.class});
    private final JTable recentTable = new JTable(recentModel);
    private final MessageLabel message = new MessageLabel();

    private boolean suppressEventEvents;

    public RegistrationPanel(RegistrationService registrations, EventService events,
                             ParticipantService participants) {
        this.registrations = registrations;
        this.events = events;
        this.participants = participants;

        setOpaque(false);
        setLayout(new BorderLayout(16, 0));
        setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));

        add(buildFormCard(), BorderLayout.WEST);

        JPanel right = new JPanel(new BorderLayout(0, 16));
        right.setOpaque(false);
        right.add(buildSummaryCard(), BorderLayout.NORTH);
        right.add(buildRecentCard(), BorderLayout.CENTER);
        add(right, BorderLayout.CENTER);

        eventBox.addActionListener(e -> {
            if (!suppressEventEvents) {
                updateSummary();
            }
        });
        registerButton.addActionListener(e -> registerStudent());
        clearButton.addActionListener(e -> clearForm());
    }

    private CardPanel buildFormCard() {
        CardPanel card = new CardPanel("Student details");
        card.setPreferredSize(new Dimension(410, 0));

        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setOpaque(false);

        FormGrid grid = new FormGrid();
        grid.addRow("USN", usnField);
        grid.addRow("Full name", nameField);
        grid.addRow("Department", departmentBox);
        grid.addRow("Semester", semesterSpinner);
        grid.addRow("Email", emailField);
        grid.addRow("Event", eventBox);

        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);
        top.add(grid, BorderLayout.CENTER);
        JLabel hint = Ui.label("Only upcoming events that have not been cancelled appear here.", 11,
                Font.PLAIN, Theme.MUTED);
        top.add(hint, BorderLayout.SOUTH);
        content.add(top, BorderLayout.NORTH);

        JPanel actions = new JPanel(new BorderLayout(0, 8));
        actions.setOpaque(false);
        JPanel buttons = new JPanel(new GridLayout(1, 2, 8, 8));
        buttons.setOpaque(false);
        buttons.add(registerButton);
        buttons.add(clearButton);
        actions.add(buttons, BorderLayout.NORTH);
        actions.add(message, BorderLayout.SOUTH);
        content.add(actions, BorderLayout.SOUTH);

        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private CardPanel buildSummaryCard() {
        CardPanel card = new CardPanel("Selected event");
        card.setPreferredSize(new Dimension(10, 214));

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        eventNameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        eventMetaLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        seatsLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        capacityLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        progressBar.setValue(0);
        progressBar.setStringPainted(false);
        progressBar.setBorderPainted(false);
        progressBar.setForeground(Theme.ACCENT);
        progressBar.setBackground(Theme.BORDER);
        progressBar.setPreferredSize(new Dimension(100, 10));
        progressBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 10));
        progressBar.setAlignmentX(Component.LEFT_ALIGNMENT);

        eventDescription.setEditable(false);
        eventDescription.setOpaque(false);
        eventDescription.setBorder(null);
        eventDescription.setFont(Theme.font(Font.PLAIN, 12));
        eventDescription.setForeground(Theme.MUTED);
        eventDescription.setRows(2);
        eventDescription.setFocusable(false);

        content.add(eventNameLabel);
        content.add(Box.createVerticalStrut(3));
        content.add(eventMetaLabel);
        content.add(Box.createVerticalStrut(10));
        content.add(seatsLabel);
        content.add(Box.createVerticalStrut(6));
        content.add(progressBar);
        content.add(Box.createVerticalStrut(5));
        content.add(capacityLabel);
        content.add(Box.createVerticalStrut(8));
        content.add(eventDescription);

        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private CardPanel buildRecentCard() {
        CardPanel card = new CardPanel("Recent registrations");

        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setOpaque(false);

        Ui.styleTable(recentTable);
        recentTable.getColumnModel().getColumn(0).setPreferredWidth(150);
        recentTable.getColumnModel().getColumn(1).setPreferredWidth(110);
        recentTable.getColumnModel().getColumn(2).setPreferredWidth(180);
        recentTable.getColumnModel().getColumn(3).setCellRenderer(Ui.dateRenderer());
        recentTable.getColumnModel().getColumn(4).setCellRenderer(new StatusRenderer());

        JLabel caption = Ui.label("The eight most recent confirmed registrations across all events.",
                12, Font.PLAIN, Theme.MUTED);
        content.add(caption, BorderLayout.NORTH);
        content.add(Ui.scroll(recentTable), BorderLayout.CENTER);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    @Override
    public void onShow() {
        refreshEvents();
        loadRecent();
    }

    private void refreshEvents() {
        String previous = selectedEventId();
        suppressEventEvents = true;
        try {
            eventBox.removeAllItems();
            for (Event event : events.upcomingEvents()) {
                int seats = registrations.availableSeats(event.getEventId());
                String label = event.getEventName() + "   |   " + DateUtil.display(event.getEventDate())
                        + "   |   " + (seats > 0 ? seats + " seats left" : "Full");
                eventBox.addItem(new EventOption(event.getEventId(), event.getEventName(), label));
            }
            if (previous != null) {
                for (int i = 0; i < eventBox.getItemCount(); i++) {
                    if (eventBox.getItemAt(i).id().equals(previous)) {
                        eventBox.setSelectedIndex(i);
                        break;
                    }
                }
            }
        } finally {
            suppressEventEvents = false;
        }
        updateSummary();
    }

    private void updateSummary() {
        EventOption option = (EventOption) eventBox.getSelectedItem();
        if (option == null) {
            eventNameLabel.setText("No upcoming event");
            eventMetaLabel.setText("Create an event to start registering students.");
            seatsLabel.setText(" ");
            capacityLabel.setText(" ");
            progressBar.setValue(0);
            eventDescription.setText("");
            registerButton.setEnabled(false);
            return;
        }

        Event event = findEvent(option.id());
        if (event == null) {
            return;
        }
        int confirmed = registrations.confirmedCount(event.getEventId());
        int available = Math.max(0, event.getCapacity() - confirmed);

        eventNameLabel.setText(event.getEventName());
        eventMetaLabel.setText(DateUtil.display(event.getEventDate()) + "   |   " + event.getVenue());
        seatsLabel.setText(available > 0 ? available + " seat(s) available" : "Event is full");
        seatsLabel.setForeground(available > 0 ? Theme.SUCCESS : Theme.DANGER);
        progressBar.setValue(event.getCapacity() == 0 ? 0
                : (int) Math.round(confirmed * 100.0 / event.getCapacity()));
        capacityLabel.setText(confirmed + " of " + event.getCapacity() + " seats confirmed");
        eventDescription.setText(event.getDescription());
        registerButton.setEnabled(available > 0);
    }

    private void registerStudent() {
        message.clear();
        EventOption option = (EventOption) eventBox.getSelectedItem();
        if (option == null) {
            message.error("No upcoming event is available.");
            return;
        }
        try {
            StudentInput input = readStudent();
            String who = input.name().isBlank() ? input.usn() : input.name().trim();
            int choice = JOptionPane.showConfirmDialog(this,
                    "Register " + who + " (" + input.usn().trim() + ") for \"" + option.name() + "\"?\n"
                            + "One seat will be reserved for this student.",
                    "Confirm registration", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (choice != JOptionPane.YES_OPTION) {
                return;
            }
            Registration registration = registrations.register(input, option.id());
            String note = "Registered " + nameField.getText().trim() + " for " + option.name()
                    + " (" + registration.getRegistrationId() + ").";
            message.success(note);
            ToastHost.success(this, note);
            Confetti.burst(this);
            usnField.setText("");
            nameField.setText("");
            emailField.setText("");
            semesterSpinner.setValue(1);
            refreshEvents();
            loadRecent();
        } catch (Exception ex) {
            message.error(ex.getMessage());
        }
    }

    private StudentInput readStudent() {
        return new StudentInput(
                usnField.getText(),
                nameField.getText(),
                String.valueOf(departmentBox.getSelectedItem()),
                (Integer) semesterSpinner.getValue(),
                emailField.getText());
    }

    private void loadRecent() {
        List<ParticipantRow> rows = participants.all().stream()
                .filter(ParticipantRow::isConfirmed)
                .limit(8)
                .toList();
        List<Object[]> data = new ArrayList<>();
        for (ParticipantRow row : rows) {
            data.add(new Object[]{
                    row.studentName(),
                    row.usn(),
                    row.eventName(),
                    row.registrationDate(),
                    row.registrationStatus().label()
            });
        }
        recentModel.setRows(data);
    }

    private void clearForm() {
        usnField.setText("");
        nameField.setText("");
        departmentBox.setSelectedIndex(0);
        semesterSpinner.setValue(1);
        emailField.setText("");
        message.clear();
        usnField.requestFocusInWindow();
    }

    private String selectedEventId() {
        EventOption option = (EventOption) eventBox.getSelectedItem();
        return option == null ? null : option.id();
    }

    private Event findEvent(String id) {
        return events.listEvents().stream()
                .filter(e -> e.getEventId().equals(id))
                .findFirst()
                .orElse(null);
    }

    private record EventOption(String id, String name, String label) {
        @Override
        public String toString() {
            return label;
        }
    }
}
