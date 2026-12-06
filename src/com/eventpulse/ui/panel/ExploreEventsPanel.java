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
import com.eventpulse.ui.component.EventCard;
import com.eventpulse.ui.component.EventDetailsDialog;
import com.eventpulse.ui.component.GlowButton;
import com.eventpulse.ui.component.MessageLabel;
import com.eventpulse.ui.component.ToastHost;
import com.eventpulse.ui.component.WrapLayout;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** Student-facing event catalogue rendered as a responsive card grid. */
public class ExploreEventsPanel extends JPanel implements Refreshable {

    private final AppContext context;
    private final Consumer<String> navigate;

    private final JTextField searchField = Ui.field(20, "Search events by name, venue or category...");
    private final JComboBox<String> categoryBox = new JComboBox<>();
    private final JComboBox<String> availabilityBox = new JComboBox<>(new String[]{
            "All events", "Seats available", "Already registered", "Completed"});
    private final Chip allChip = new Chip("All", Theme.ACCENT_DARK, Theme.ACCENT_LIGHT);
    private final Chip openChip = new Chip("Seats available", Theme.SUCCESS, Theme.SUCCESS_BG);
    private final Chip mineChip = new Chip("Registered", Theme.INFO, Theme.INFO_BG);
    private final Chip doneChip = new Chip("Completed", Theme.NEUTRAL, Theme.NEUTRAL_BG);
    private final JLabel countLabel = Ui.label(" ", 12, Font.PLAIN, Theme.MUTED);
    private final MessageLabel message = new MessageLabel();

    private final JPanel grid = new JPanel(new WrapLayout(FlowLayout.LEFT, 16, 16));
    private final JPanel emptyState = new JPanel();

    private boolean suppressCategoryEvents;

    public ExploreEventsPanel(AppContext context, Consumer<String> navigate) {
        this.context = context;
        this.navigate = navigate;

        setOpaque(false);
        setLayout(new BorderLayout(0, 14));
        setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));

        add(buildToolbar(), BorderLayout.NORTH);
        add(buildGridCard(), BorderLayout.CENTER);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                loadEvents();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                loadEvents();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                loadEvents();
            }
        });
        categoryBox.addActionListener(e -> {
            if (!suppressCategoryEvents) {
                loadEvents();
            }
        });
        availabilityBox.addActionListener(e -> {
            syncScopeChips();
            loadEvents();
        });
        allChip.setOnClick(() -> availabilityBox.setSelectedItem("All events"));
        openChip.setOnClick(() -> availabilityBox.setSelectedItem("Seats available"));
        mineChip.setOnClick(() -> availabilityBox.setSelectedItem("Already registered"));
        doneChip.setOnClick(() -> availabilityBox.setSelectedItem("Completed"));
        syncScopeChips();
    }

    private void syncScopeChips() {
        String scope = String.valueOf(availabilityBox.getSelectedItem());
        allChip.setSelected("All events".equals(scope));
        openChip.setSelected("Seats available".equals(scope));
        mineChip.setSelected("Already registered".equals(scope));
        doneChip.setSelected("Completed".equals(scope));
    }

    private JPanel buildToolbar() {
        CardPanel card = new CardPanel();
        JPanel content = new JPanel(new BorderLayout(10, 8));
        content.setOpaque(false);

        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.add(searchField, BorderLayout.CENTER);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filters.setOpaque(false);
        filters.add(categoryBox);
        filters.add(availabilityBox);
        JButton refresh = Ui.secondary("Refresh");
        refresh.addActionListener(e -> {
            refreshCategories();
            loadEvents();
        });
        filters.add(refresh);
        row.add(filters, BorderLayout.EAST);
        content.add(row, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setOpaque(false);
        JPanel quickChips = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        quickChips.setOpaque(false);
        quickChips.add(allChip);
        quickChips.add(openChip);
        quickChips.add(mineChip);
        quickChips.add(doneChip);
        quickChips.add(countLabel);
        footer.add(quickChips, BorderLayout.WEST);
        footer.add(message, BorderLayout.EAST);
        content.add(footer, BorderLayout.SOUTH);

        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildGridCard() {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);

        grid.setOpaque(false);
        grid.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                grid.revalidate();
            }
        });

        emptyState.setOpaque(false);
        emptyState.setLayout(new BoxLayout(emptyState, BoxLayout.Y_AXIS));
        JLabel title = Ui.label("No events match your filters", 16, Font.BOLD, Theme.TEXT);
        JLabel detail = Ui.label("Try clearing the search or switching the filter.", 12,
                Font.PLAIN, Theme.MUTED);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        detail.setAlignmentX(Component.LEFT_ALIGNMENT);
        emptyState.add(Box.createVerticalStrut(40));
        emptyState.add(title);
        emptyState.add(Box.createVerticalStrut(4));
        emptyState.add(detail);
        emptyState.setVisible(false);

        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        grid.setAlignmentX(Component.LEFT_ALIGNMENT);
        emptyState.setAlignmentX(Component.LEFT_ALIGNMENT);
        stack.add(grid);
        stack.add(emptyState);

        wrapper.add(Ui.transparentScroll(stack), BorderLayout.CENTER);
        return wrapper;
    }

    @Override
    public void onShow() {
        refreshCategories();
        loadEvents();
    }

    private void refreshCategories() {
        String previous = (String) categoryBox.getSelectedItem();
        suppressCategoryEvents = true;
        try {
            Set<String> categories = new LinkedHashSet<>();
            categories.add("All categories");
            context.eventService.listEvents().stream()
                    .map(Event::getCategory)
                    .filter(c -> c != null && !c.isBlank())
                    .sorted(String.CASE_INSENSITIVE_ORDER)
                    .forEach(categories::add);
            categoryBox.removeAllItems();
            for (String category : categories) {
                categoryBox.addItem(category);
            }
            if (previous != null) {
                for (int i = 0; i < categoryBox.getItemCount(); i++) {
                    if (previous.equals(categoryBox.getItemAt(i))) {
                        categoryBox.setSelectedIndex(i);
                        break;
                    }
                }
            }
        } finally {
            suppressCategoryEvents = false;
        }
    }

    private void loadEvents() {
        message.clear();
        String studentId = AccessControl.current().accountId();
        List<Registration> myRegistrations = context.registrationService.registrationsForStudent(studentId);
        Set<String> registeredEventIds = myRegistrations.stream()
                .filter(Registration::isConfirmed)
                .map(Registration::getEventId)
                .collect(Collectors.toSet());

        String category = (String) categoryBox.getSelectedItem();
        String scope = String.valueOf(availabilityBox.getSelectedItem());
        Map<String, Integer> confirmedByEvent = context.registrationService == null ? Map.of()
                : context.eventService.listEvents().stream()
                .collect(Collectors.toMap(Event::getEventId,
                        e -> context.registrationService.confirmedCount(e.getEventId()), (a, b) -> a));

        List<Event> events = new ArrayList<>(context.eventService.searchEvents(searchField.getText()));
        events.removeIf(event -> category != null && !"All categories".equals(category)
                && !category.equalsIgnoreCase(event.getCategory()));
        events.removeIf(event -> switch (scope) {
            case "Seats available" -> event.getStatus() != EventStatus.UPCOMING
                    || confirmedByEvent.getOrDefault(event.getEventId(), 0) >= event.getCapacity();
            case "Already registered" -> !registeredEventIds.contains(event.getEventId());
            case "Completed" -> event.getStatus() != EventStatus.COMPLETED;
            default -> false;
        });
        events.sort(Comparator.comparingInt((Event e) -> statusRank(e.getStatus()))
                .thenComparing(Event::getEventDate)
                .thenComparing(Event::getEventName, String.CASE_INSENSITIVE_ORDER));

        grid.removeAll();
        for (Event event : events) {
            int registered = confirmedByEvent.getOrDefault(event.getEventId(), 0);
            boolean alreadyRegistered = registeredEventIds.contains(event.getEventId());
            EventCard card = new EventCard(event, registered);
            card.setOnSelect(clicked -> openDetails(clicked, registered, alreadyRegistered));
            configureAction(card, event, registered, alreadyRegistered);
            grid.add(card);
        }
        boolean empty = events.isEmpty();
        emptyState.setVisible(empty);
        grid.setVisible(!empty);

        int seatAvailable = events.stream()
                .filter(e -> e.getStatus() == EventStatus.UPCOMING)
                .mapToInt(e -> Math.max(0, e.getCapacity() - confirmedByEvent.getOrDefault(e.getEventId(), 0)))
                .sum();
        countLabel.setText(events.size() + " event(s)  |  " + seatAvailable + " seat(s) available");
        grid.revalidate();
        grid.repaint();
        SwingUtilities.invokeLater(grid::revalidate);
    }

    private void configureAction(EventCard card, Event event, int registered, boolean alreadyRegistered) {
        if (event.getStatus() == EventStatus.CANCELLED) {
            card.setAction("Cancelled", GlowButton.Style.SECONDARY,
                    () -> message.error("This event has been cancelled."));
            return;
        }
        if (event.getStatus() == EventStatus.COMPLETED) {
            card.setAction("Completed", GlowButton.Style.SECONDARY,
                    () -> message.info("This event has already taken place."));
            return;
        }
        if (alreadyRegistered) {
            card.setAction("Registered", GlowButton.Style.SECONDARY,
                    () -> navigate.accept("registrations"));
            return;
        }
        if (registered >= event.getCapacity()) {
            card.setAction("Event full", GlowButton.Style.SECONDARY,
                    () -> message.error("All seats for this event are taken."));
            return;
        }
        card.setAction("Register", GlowButton.Style.PRIMARY, () -> register(event));
    }

    private void openDetails(Event event, int registered, boolean alreadyRegistered) {
        List<EventDetailsDialog.Action> actions = new ArrayList<>();
        if (alreadyRegistered) {
            actions.add(new EventDetailsDialog.Action("View my registration",
                    GlowButton.Style.PRIMARY, () -> navigate.accept("registrations")));
        } else if (event.getStatus() == EventStatus.UPCOMING && registered < event.getCapacity()) {
            actions.add(new EventDetailsDialog.Action("Reserve my seat",
                    GlowButton.Style.PRIMARY, () -> register(event)));
        }
        EventDetailsDialog.show(this, event, registered, alreadyRegistered, actions);
    }

    private void register(Event event) {
        int choice = JOptionPane.showConfirmDialog(this,
                "Reserve your seat for \"" + event.getEventName() + "\"?\n"
                        + event.getEventName() + "  |  " + DateUtilText(event),
                "Confirm registration", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            context.registrationService.registerForStudent(AccessControl.current().accountId(),
                    event.getEventId());
            String confirmation = "You are registered for \"" + event.getEventName() + "\".";
            message.success(confirmation);
            ToastHost.success(this, confirmation + " Your seat is reserved.");
            Confetti.burst(this);
            loadEvents();
        } catch (Exception ex) {
            message.error(ex.getMessage());
        }
    }

    private static String DateUtilText(Event event) {
        return com.eventpulse.util.DateUtil.display(event.getEventDate()) + "  |  " + event.getVenue();
    }

    private static int statusRank(EventStatus status) {
        return switch (status) {
            case UPCOMING -> 0;
            case COMPLETED -> 1;
            case CANCELLED -> 2;
        };
    }
}
