package com.eventpulse.ui.panel;

import com.eventpulse.model.Event;
import com.eventpulse.service.ReportExporter;
import com.eventpulse.service.ReportService;
import com.eventpulse.service.dto.DashboardStats;
import com.eventpulse.service.dto.EventSummary;
import com.eventpulse.ui.Refreshable;
import com.eventpulse.ui.Theme;
import com.eventpulse.ui.Ui;
import com.eventpulse.ui.component.BarChart;
import com.eventpulse.ui.component.CardPanel;
import com.eventpulse.ui.component.Chip;
import com.eventpulse.ui.component.DonutChart;
import com.eventpulse.ui.component.MessageLabel;
import com.eventpulse.ui.component.SimpleTableModel;
import com.eventpulse.ui.component.StatCard;
import com.eventpulse.ui.component.StatusRenderer;
import com.eventpulse.ui.component.ToastHost;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Event-wise summaries with charts, filters and CSV export. */
public class ReportPanel extends JPanel implements Refreshable {

    private final ReportService reports;

    private final StatCard eventsCard = new StatCard("Events", Theme.ACCENT);
    private final StatCard registeredCard = new StatCard("Registrations", new Color(0x0EA5E9));
    private final StatCard attendanceCard = new StatCard("Attendance rate", Theme.SUCCESS);

    private final BarChart barChart = new BarChart();
    private final DonutChart donut = new DonutChart();
    private final Chip presentChip = new Chip("Present 0", Theme.SUCCESS, Theme.SUCCESS_BG);
    private final Chip absentChip = new Chip("Absent 0", Theme.DANGER, Theme.DANGER_BG);
    private final Chip unmarkedChip = new Chip("Unmarked 0", Theme.WARNING, Theme.WARNING_BG);

    private final SimpleTableModel model = new SimpleTableModel(
            new String[]{"Event ID", "Event", "Category", "Date", "Status", "Capacity",
                    "Registered", "Available", "Present", "Absent", "Unmarked", "Attendance"},
            new Class<?>[]{String.class, String.class, String.class, LocalDate.class, String.class,
                    Integer.class, Integer.class, Integer.class, Integer.class, Integer.class,
                    Integer.class, String.class});
    private final JTable table = new JTable(model);
    private final MessageLabel message = new MessageLabel();
    private final Chip overallChip = new Chip("Overall 0%", Theme.ACCENT, Theme.INFO_BG);

    private final JComboBox<String> scopeBox = new JComboBox<>(new String[]{
            "All events", "Upcoming only", "Completed only"});

    private List<EventSummary> current = new ArrayList<>();

    public ReportPanel(ReportService reports) {
        this.reports = reports;

        setOpaque(false);
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));

        // The whole page scrolls when the window is short, so the report table
        // and export buttons stay reachable on smaller laptop screens. Each
        // block keeps an explicit height, which stops the table from being
        // squeezed to zero rows by the surrounding BorderLayouts.
        JPanel page = Ui.scrollableColumn();
        page.add(buildStats());
        page.add(Box.createVerticalStrut(14));
        page.add(buildTableCard());
        page.add(Box.createVerticalStrut(14));
        page.add(buildCharts());
        add(Ui.transparentScroll(page), BorderLayout.CENTER);

        scopeBox.addActionListener(e -> loadReport());
    }

    private JPanel buildStats() {
        JPanel stats = new JPanel(new GridLayout(1, 3, 16, 0));
        stats.setOpaque(false);
        stats.setAlignmentX(Component.LEFT_ALIGNMENT);
        stats.add(eventsCard);
        stats.add(registeredCard);
        stats.add(attendanceCard);
        int height = stats.getPreferredSize().height;
        stats.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        return stats;
    }

    private JPanel buildCharts() {
        JPanel row = new JPanel(new GridLayout(1, 2, 16, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setPreferredSize(new Dimension(10, 214));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 214));
        row.add(buildBarCard());
        row.add(buildDonutCard());
        return row;
    }

    private CardPanel buildBarCard() {
        CardPanel card = new CardPanel("Participation by event");
        barChart.setBars(new ArrayList<>());
        JPanel content = new JPanel(new BorderLayout());
        content.setOpaque(false);
        content.add(barChart, BorderLayout.CENTER);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private CardPanel buildDonutCard() {
        CardPanel card = new CardPanel("Overall attendance");
        JPanel content = new JPanel(new BorderLayout(12, 0));
        content.setOpaque(false);
        donut.setPreferredSize(new Dimension(138, 138));
        content.add(donut, BorderLayout.WEST);

        JPanel legend = new JPanel();
        legend.setOpaque(false);
        legend.setLayout(new BoxLayout(legend, BoxLayout.Y_AXIS));
        presentChip.setAlignmentX(Component.LEFT_ALIGNMENT);
        absentChip.setAlignmentX(Component.LEFT_ALIGNMENT);
        unmarkedChip.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel note = Ui.label("Across every confirmed registration.",
                11, Font.PLAIN, Theme.MUTED);
        note.setAlignmentX(Component.LEFT_ALIGNMENT);
        legend.add(Box.createVerticalGlue());
        legend.add(presentChip);
        legend.add(Box.createVerticalStrut(7));
        legend.add(absentChip);
        legend.add(Box.createVerticalStrut(7));
        legend.add(unmarkedChip);
        legend.add(Box.createVerticalStrut(12));
        legend.add(note);
        legend.add(Box.createVerticalGlue());
        content.add(legend, BorderLayout.CENTER);

        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private CardPanel buildTableCard() {
        CardPanel card = new CardPanel("Event report");
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setPreferredSize(new Dimension(10, 396));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        card.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setOpaque(false);
        content.add(buildToolbar(), BorderLayout.NORTH);
        content.add(Ui.scroll(table), BorderLayout.CENTER);
        content.add(buildFooter(), BorderLayout.SOUTH);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildToolbar() {
        JPanel toolbar = new JPanel(new BorderLayout(8, 0));
        toolbar.setOpaque(false);
        toolbar.add(Ui.label("Summaries refresh from live data every time this screen opens.",
                12, Font.PLAIN, Theme.MUTED), BorderLayout.WEST);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filters.setOpaque(false);
        filters.add(overallChip);
        filters.add(scopeBox);
        JButton refreshButton = Ui.secondary("Refresh");
        refreshButton.addActionListener(e -> loadReport());
        filters.add(refreshButton);
        toolbar.add(filters, BorderLayout.EAST);
        return toolbar;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setOpaque(false);

        JPanel notes = new JPanel();
        notes.setOpaque(false);
        notes.setLayout(new BoxLayout(notes, BoxLayout.Y_AXIS));
        JLabel hint = Ui.label("Exports open in Excel, Numbers or Google Sheets.",
                12, Font.PLAIN, Theme.MUTED);
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);
        message.setAlignmentX(Component.LEFT_ALIGNMENT);
        notes.add(hint);
        notes.add(Box.createVerticalStrut(2));
        notes.add(message);
        footer.add(notes, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton exportSummary = Ui.secondary("Export summary CSV");
        exportSummary.addActionListener(e -> exportSummary());
        JButton exportParticipants = Ui.primary("Export participants CSV");
        exportParticipants.addActionListener(e -> exportParticipants());
        actions.add(exportSummary);
        actions.add(exportParticipants);
        footer.add(actions, BorderLayout.EAST);
        return footer;
    }

    @Override
    public void onShow() {
        loadReport();
    }

    private void loadReport() {
        message.clear();
        try {
            DashboardStats stats = reports.dashboard();
            eventsCard.setValue(String.valueOf(stats.totalEvents()));
            eventsCard.setFootnote(stats.totalEvents() + " event(s) on record");
            registeredCard.setValue(String.valueOf(stats.confirmedRegistrations()));
            registeredCard.setFootnote(stats.totalCapacity() + " total seats");
            attendanceCard.setValue(Ui.percent(stats.attendanceRate()));
            attendanceCard.setFootnote(stats.presentCount() + " present, " + stats.absentCount() + " absent");
            overallChip.setText("Overall " + Ui.percent(stats.attendanceRate()));

            donut.setData(new int[]{stats.presentCount(), stats.absentCount(), stats.unmarkedCount()},
                    new Color[]{Theme.SUCCESS, Theme.DANGER, Theme.WARNING},
                    Ui.percent(stats.attendanceRate()), "attendance");
            presentChip.setText("Present " + stats.presentCount());
            absentChip.setText("Absent " + stats.absentCount());
            unmarkedChip.setText("Unmarked " + stats.unmarkedCount());

            String scope = String.valueOf(scopeBox.getSelectedItem());
            List<EventSummary> summaries = new ArrayList<>(reports.eventSummaries());
            if ("Upcoming only".equals(scope)) {
                summaries.removeIf(s -> s.event().getStatus() != com.eventpulse.model.EventStatus.UPCOMING);
            } else if ("Completed only".equals(scope)) {
                summaries.removeIf(s -> s.event().getStatus() != com.eventpulse.model.EventStatus.COMPLETED);
            }
            current = summaries;

            updateChart(summaries);

            List<Object[]> rows = new ArrayList<>();
            for (EventSummary summary : summaries) {
                Event event = summary.event();
                rows.add(new Object[]{
                        event.getEventId(),
                        event.getEventName(),
                        event.getCategory(),
                        event.getEventDate(),
                        event.getStatus().label(),
                        summary.capacity(),
                        summary.registered(),
                        summary.available(),
                        summary.present(),
                        summary.absent(),
                        summary.unmarked(),
                        Ui.percent(summary.attendanceRate())
                });
            }

            Ui.styleTable(table);
            // Chosen so the 12 columns still fit a laptop-width table without
            // cutting off labels such as "Completed" or "Attendance".
            int[] widths = {70, 150, 84, 94, 112, 68, 78, 75, 62, 58, 80, 82};
            for (int i = 0; i < widths.length && i < table.getColumnCount(); i++) {
                table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
            }
            table.getColumnModel().getColumn(3).setCellRenderer(Ui.dateRenderer());
            table.getColumnModel().getColumn(4).setCellRenderer(new StatusRenderer());
            for (int i = 5; i <= 10; i++) {
                table.getColumnModel().getColumn(i).setCellRenderer(Ui.rightRenderer());
            }
            table.getColumnModel().getColumn(11).setCellRenderer(Ui.rightRenderer());

            model.setRows(rows);
        } catch (Exception ex) {
            message.error(ex.getMessage());
        }
    }

    private void updateChart(List<EventSummary> summaries) {
        List<EventSummary> top = summaries.stream()
                .sorted(Comparator.comparingInt(EventSummary::registered).reversed())
                .limit(6)
                .toList();
        List<BarChart.Bar> bars = new ArrayList<>();
        Color[] palette = {Theme.VIOLET, Theme.CYAN, new Color(0x0EA5E9), Theme.SUCCESS, Theme.WARNING};
        for (int i = 0; i < top.size(); i++) {
            EventSummary summary = top.get(i);
            String label = shorten(summary.event().getEventName(), 24);
            bars.add(new BarChart.Bar(label, summary.registered(), palette[i % palette.length]));
        }
        barChart.setBars(bars);
    }

    private static String shorten(String text, int max) {
        String value = text == null ? "" : text.trim();
        return value.length() <= max ? value : value.substring(0, Math.max(0, max - 1)) + "\u2026";
    }

    private void exportSummary() {
        if (current.isEmpty()) {
            message.error("There is nothing to export yet.");
            return;
        }
        File target = chooseFile("event-summary.csv");
        if (target == null) {
            return;
        }
        try {
            ReportExporter.exportSummaries(target.toPath(), current);
            message.success("Summary exported to " + target.getName() + ".");
            ToastHost.success(this, "Summary exported to " + target.getName() + ".");
        } catch (Exception ex) {
            message.error(ex.getMessage());
        }
    }

    private void exportParticipants() {
        File target = chooseFile("participants.csv");
        if (target == null) {
            return;
        }
        try {
            int count = reports.participants(null).size();
            if (count == 0) {
                message.error("There are no participants to export yet.");
                return;
            }
            ReportExporter.exportParticipants(target.toPath(), reports.participants(null));
            message.success(count + " participant row(s) exported to " + target.getName() + ".");
            ToastHost.success(this, count + " participant row(s) exported to " + target.getName() + ".");
        } catch (Exception ex) {
            message.error(ex.getMessage());
        }
    }

    private File chooseFile(String defaultName) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Save report");
        chooser.setSelectedFile(new File(defaultName));
        chooser.setFileFilter(new FileNameExtensionFilter("CSV files (*.csv)", "csv"));
        int result = chooser.showSaveDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".csv")) {
            file = new File(file.getParentFile(), file.getName() + ".csv");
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
}
