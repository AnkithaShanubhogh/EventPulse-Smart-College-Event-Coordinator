package com.eventpulse.ui.panel;

import com.eventpulse.AppContext;
import com.eventpulse.model.Event;
import com.eventpulse.security.AccessControl;
import com.eventpulse.service.dto.ParticipantRow;
import com.eventpulse.ui.Refreshable;
import com.eventpulse.ui.Theme;
import com.eventpulse.ui.Ui;
import com.eventpulse.ui.component.CardPanel;
import com.eventpulse.ui.component.CertificateExporter;
import com.eventpulse.ui.component.Chip;
import com.eventpulse.ui.component.MessageLabel;
import com.eventpulse.ui.component.SimpleTableModel;
import com.eventpulse.ui.component.StatusRenderer;
import com.eventpulse.ui.component.ToastHost;
import com.eventpulse.util.DateUtil;
import com.eventpulse.util.WebRuntime;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** The signed-in student's own registrations with self-service cancellation. */
public class MyRegistrationsPanel extends JPanel implements Refreshable {

    private final AppContext context;
    private final Consumer<String> navigate;

    private final JTextField searchField = Ui.field(20, "Search my events, venues or status...");
    private final JComboBox<String> statusBox = new JComboBox<>(new String[]{
            "All registrations", "Confirmed", "Cancelled"});
    private final JComboBox<String> attendanceBox = new JComboBox<>(new String[]{
            "All attendance", "Present", "Absent", "Unmarked"});
    private final JButton cancelButton = Ui.danger("Cancel registration");
    private final JButton exploreButton = Ui.primary("Explore events");
    private final JButton certificateButton = Ui.secondary("Certificate PNG");

    private final Chip confirmedChip = new Chip("Confirmed 0", Theme.SUCCESS, Theme.SUCCESS_BG);
    private final Chip cancelledChip = new Chip("Cancelled 0", Theme.NEUTRAL, Theme.NEUTRAL_BG);
    private final Chip presentChip = new Chip("Present 0", Theme.ACCENT_DARK, Theme.ACCENT_LIGHT);
    private final JLabel countLabel = Ui.label(" ", 12, Font.PLAIN, Theme.MUTED);
    private final MessageLabel message = new MessageLabel();

    private final SimpleTableModel model = new SimpleTableModel(
            new String[]{"Registration", "Event", "Event date", "Venue", "Registered on",
                    "Status", "Attendance"},
            new Class<?>[]{String.class, String.class, LocalDate.class, String.class, LocalDate.class,
                    String.class, String.class});
    private final JTable table = new JTable(model);

    private List<ParticipantRow> current = new ArrayList<>();

    public MyRegistrationsPanel(AppContext context, Consumer<String> navigate) {
        this.context = context;
        this.navigate = navigate;

        setOpaque(false);
        setLayout(new BorderLayout(0, 14));
        setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));

        add(buildChips(), BorderLayout.NORTH);
        add(buildTableCard(), BorderLayout.CENTER);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilters();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilters();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilters();
            }
        });
        statusBox.addActionListener(e -> applyFilters());
        attendanceBox.addActionListener(e -> applyFilters());
        cancelButton.addActionListener(e -> cancelSelected());
        exploreButton.addActionListener(e -> navigate.accept("explore"));
        certificateButton.addActionListener(e -> exportCertificate());
        certificateButton.setEnabled(false);
        table.getSelectionModel().addListSelectionListener(e -> updateCertificateState());
    }

    private JPanel buildChips() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row.setOpaque(false);
        row.add(confirmedChip);
        row.add(cancelledChip);
        row.add(presentChip);
        row.add(countLabel);
        return row;
    }

    private CardPanel buildTableCard() {
        CardPanel card = new CardPanel("My registrations");
        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);

        JPanel toolbar = new JPanel(new BorderLayout(8, 0));
        toolbar.setOpaque(false);
        toolbar.add(searchField, BorderLayout.CENTER);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filters.setOpaque(false);
        filters.add(statusBox);
        filters.add(attendanceBox);
        toolbar.add(filters, BorderLayout.EAST);
        content.add(toolbar, BorderLayout.NORTH);

        Ui.styleTable(table);
        int[] widths = {94, 190, 106, 150, 108, 96, 96};
        for (int i = 0; i < widths.length && i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        table.getColumnModel().getColumn(2).setCellRenderer(Ui.dateRenderer());
        table.getColumnModel().getColumn(4).setCellRenderer(Ui.dateRenderer());
        table.getColumnModel().getColumn(5).setCellRenderer(new StatusRenderer());
        table.getColumnModel().getColumn(6).setCellRenderer(new StatusRenderer());
        content.add(Ui.scroll(table), BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(8, 6));
        footer.setOpaque(false);
        footer.add(message, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(certificateButton);
        actions.add(exploreButton);
        actions.add(cancelButton);
        footer.add(actions, BorderLayout.EAST);
        content.add(footer, BorderLayout.SOUTH);

        card.add(content, BorderLayout.CENTER);
        return card;
    }

    @Override
    public void onShow() {
        message.clear();
        try {
            current = context.participantService.forStudent(AccessControl.current().accountId());
            int confirmed = (int) current.stream().filter(ParticipantRow::isConfirmed).count();
            int cancelled = current.size() - confirmed;
            int present = (int) current.stream()
                    .filter(r -> r.attendanceStatus().name().equals("PRESENT")).count();
            confirmedChip.setText("Confirmed " + confirmed);
            cancelledChip.setText("Cancelled " + cancelled);
            presentChip.setText("Present " + present);
            applyFilters();
        } catch (Exception ex) {
            message.error(ex.getMessage());
        }
    }

    private void applyFilters() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
        String status = String.valueOf(statusBox.getSelectedItem());
        String attendance = String.valueOf(attendanceBox.getSelectedItem());

        Map<String, Event> eventById = context.eventService.listEvents().stream()
                .collect(Collectors.toMap(Event::getEventId, e -> e, (a, b) -> a));

        List<Object[]> rows = new ArrayList<>();
        int shown = 0;
        for (ParticipantRow row : current) {
            if ("Confirmed".equals(status) && !row.isConfirmed()) {
                continue;
            }
            if ("Cancelled".equals(status) && row.isConfirmed()) {
                continue;
            }
            if (!"All attendance".equals(attendance)
                    && !row.attendanceStatus().name().equals(attendance.toUpperCase(Locale.ROOT))) {
                continue;
            }
            if (!query.isEmpty() && !(row.eventName().toLowerCase(Locale.ROOT).contains(query)
                    || row.registrationStatus().label().toLowerCase(Locale.ROOT).contains(query))) {
                continue;
            }
            Event event = eventById.get(row.eventId());
            rows.add(new Object[]{
                    row.registrationId(),
                    row.eventName(),
                    event == null ? null : event.getEventDate(),
                    event == null ? "" : event.getVenue(),
                    row.registrationDate(),
                    row.registrationStatus().label(),
                    row.attendanceStatus().label()
            });
            shown++;
        }
        model.setRows(rows);
        countLabel.setText(shown + " shown of " + current.size());
        cancelButton.setEnabled(shown > 0);
        updateCertificateState();
    }

    private void updateCertificateState() {
        ParticipantRow row = selectedRow();
        boolean eligible = row != null && row.isConfirmed()
                && row.attendanceStatus().name().equals("PRESENT");
        certificateButton.setEnabled(eligible);
        certificateButton.setToolTipText(eligible
                ? "Save a participation certificate as a PNG image"
                : "Mark attendance as present to unlock a certificate");
    }

    private void cancelSelected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            message.error("Select one of your registrations first.");
            return;
        }
        int rowIndex = table.convertRowIndexToModel(viewRow);
        String registrationId = String.valueOf(model.getValueAt(rowIndex, 0));
        ParticipantRow row = current.stream()
                .filter(r -> r.registrationId().equals(registrationId))
                .findFirst().orElse(null);
        if (row == null) {
            message.error("That registration is no longer available.");
            return;
        }
        if (!row.isConfirmed()) {
            message.error("This registration is already cancelled.");
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "Cancel your registration for \"" + row.eventName() + "\"?\n"
                        + "The seat will be released and any attendance for it removed.",
                "Cancel registration", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            context.registrationService.cancelForStudent(AccessControl.current().accountId(), registrationId);
            message.success("Registration cancelled. The seat is now free.");
            ToastHost.info(this, "Registration cancelled. The seat is now free.");
            onShow();
        } catch (Exception ex) {
            message.error(ex.getMessage());
        }
    }

    private void exportCertificate() {
        ParticipantRow row = selectedRow();
        if (row == null) {
            message.error("Select one of your registrations first.");
            return;
        }
        if (!row.isConfirmed()) {
            message.error("Certificates are only issued for confirmed registrations.");
            return;
        }
        if (!row.attendanceStatus().name().equals("PRESENT")) {
            message.error("Attendance must be marked present before a certificate can be issued.");
            return;
        }
        Event event = context.eventService.listEvents().stream()
                .filter(e -> e.getEventId().equals(row.eventId()))
                .findFirst().orElse(null);
        File target = choosePng("certificate-" + slug(row.usn()) + "-" + slug(row.eventName()) + ".png");
        if (target == null) {
            return;
        }
        try {
            CertificateExporter.export(target.toPath(), row.studentName(), row.department(),
                    row.eventName(), event == null ? "" : event.getVenue(),
                    event == null ? null : event.getEventDate(), row.registrationId());
            message.success("Certificate saved to " + target.getName() + ".");
            ToastHost.success(this, "Certificate saved to " + target.getName() + ".");
        } catch (Exception ex) {
            message.error(ex.getMessage());
        }
    }

    private ParticipantRow selectedRow() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int rowIndex = table.convertRowIndexToModel(viewRow);
        String registrationId = String.valueOf(model.getValueAt(rowIndex, 0));
        return current.stream()
                .filter(r -> r.registrationId().equals(registrationId))
                .findFirst().orElse(null);
    }

    private File choosePng(String defaultName) {
        JFileChooser chooser = new JFileChooser();
        if (WebRuntime.isWeb()) {
            chooser.setCurrentDirectory(WebRuntime.downloadsDir());
        }
        chooser.setDialogTitle("Save certificate");
        chooser.setSelectedFile(new File(defaultName));
        chooser.setFileFilter(new FileNameExtensionFilter("PNG image (*.png)", "png"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".png")) {
            file = new File(file.getParentFile(), file.getName() + ".png");
        }
        if (file.exists()) {
            int overwrite = JOptionPane.showConfirmDialog(this,
                    file.getName() + " already exists. Replace it?", "Confirm replace",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (overwrite != JOptionPane.YES_OPTION) {
                return null;
            }
        }
        return file;
    }

    private static String slug(String text) {
        String value = text == null ? "event" : text.trim().toLowerCase(Locale.ROOT);
        value = value.replaceAll("[^a-z0-9]+", "-").replaceAll("(^-+|-+$)", "");
        return value.isEmpty() ? "event" : value;
    }
}
