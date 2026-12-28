package com.eventpulse.ui.panel;

import com.eventpulse.AppContext;
import com.eventpulse.model.Student;
import com.eventpulse.security.AccessControl;
import com.eventpulse.ui.Refreshable;
import com.eventpulse.ui.Theme;
import com.eventpulse.ui.Ui;
import com.eventpulse.ui.component.BackgroundCard;
import com.eventpulse.ui.component.CardPanel;
import com.eventpulse.ui.component.FormGrid;
import com.eventpulse.ui.component.MessageLabel;
import com.eventpulse.ui.component.RoundedPanel;
import com.eventpulse.ui.component.ToastHost;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;

/** Student profile, editable details and secure password change. */
public class StudentProfilePanel extends JPanel implements Refreshable {

    private static final String[] DEPARTMENTS = {
            "CSE", "ISE", "ECE", "EEE", "Mechanical", "Civil", "Other"};

    private final AppContext context;

    private final JLabel avatarInitial = Ui.label("?", 22, Font.BOLD, Color.WHITE);
    private final JLabel nameLabel = Ui.label(" ", 20, Font.BOLD, Color.WHITE);
    private final JLabel usnLabel = Ui.label(" ", 12, Font.PLAIN, Theme.SIDEBAR_TEXT);
    private final JLabel departmentLabel = Ui.label(" ", 12, Font.PLAIN, Theme.SIDEBAR_MUTED);

    private final JTextField nameField = Ui.field(16, "Full name");
    private final JComboBox<String> departmentBox = new JComboBox<>(DEPARTMENTS);
    private final JSpinner semesterSpinner = new JSpinner(new SpinnerNumberModel(1, 1, 8, 1));
    private final JTextField emailField = Ui.field(16, "name@college.edu");
    private final MessageLabel profileMessage = new MessageLabel();
    private final JButton saveProfileButton = Ui.primary("Save changes");

    private final JPasswordField currentField = new JPasswordField(14);
    private final JPasswordField newField = new JPasswordField(14);
    private final JPasswordField confirmField = new JPasswordField(14);
    private final MessageLabel passwordMessage = new MessageLabel();
    private final JButton changePasswordButton = Ui.secondary("Update password");

    public StudentProfilePanel(AppContext context) {
        this.context = context;

        setOpaque(false);
        setLayout(new BorderLayout(16, 0));
        setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));

        add(buildIdentityCard(), BorderLayout.WEST);
        add(buildRightColumn(), BorderLayout.CENTER);

        saveProfileButton.addActionListener(e -> saveProfile());
        changePasswordButton.addActionListener(e -> changePassword());
    }

    private CardPanel buildIdentityCard() {
        CardPanel card = new CardPanel("My profile");
        card.setPreferredSize(new Dimension(360, 0));

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        RoundedPanel banner = new RoundedPanel(new BorderLayout(12, 0));
        banner.setGradient(Theme.NAVY, Theme.INDIGO);
        banner.setOutlineColor(null);
        banner.setArc(16);
        banner.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 104));
        banner.setAlignmentX(Component.LEFT_ALIGNMENT);

        RoundedPanel avatar = new RoundedPanel(new BorderLayout());
        avatar.setGradient(Theme.CYAN, Theme.VIOLET);
        avatar.setOutlineColor(null);
        avatar.setArc(999);
        avatar.setPreferredSize(new Dimension(52, 52));
        avatar.setMaximumSize(new Dimension(52, 52));
        avatarInitial.setHorizontalAlignment(JLabel.CENTER);
        avatar.add(avatarInitial, BorderLayout.CENTER);

        JPanel names = new JPanel();
        names.setOpaque(false);
        names.setLayout(new BoxLayout(names, BoxLayout.Y_AXIS));
        nameLabel.setForeground(Color.WHITE);
        names.add(nameLabel);
        names.add(Box.createVerticalStrut(2));
        names.add(usnLabel);
        names.add(Box.createVerticalStrut(2));
        names.add(departmentLabel);

        banner.add(avatar, BorderLayout.WEST);
        banner.add(names, BorderLayout.CENTER);

        content.add(banner);
        content.add(Box.createVerticalStrut(22));
        content.add(infoPoint("Account role", "Student portal account"));
        content.add(Box.createVerticalStrut(12));
        content.add(infoPoint("Record owner", "Only you can view or change these details"));
        content.add(Box.createVerticalStrut(12));
        content.add(infoPoint("Password storage", "Salted PBKDF2-HMAC-SHA256, never plain text"));
        content.add(Box.createVerticalGlue());

        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JPanel infoPoint(String title, String detail) {
        JPanel row = new JPanel();
        row.setOpaque(false);
        row.setLayout(new BoxLayout(row, BoxLayout.Y_AXIS));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel heading = Ui.label(title, 12, Font.BOLD, Theme.TEXT);
        JLabel text = Ui.label(detail, 11, Font.PLAIN, Theme.MUTED);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        text.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.add(heading);
        row.add(Box.createVerticalStrut(2));
        row.add(text);
        return row;
    }

    private JComponent buildRightColumn() {
        JPanel column = Ui.scrollableColumn();
        column.add(new BackgroundCard(this));
        column.add(Box.createVerticalStrut(16));
        column.add(buildDetailsCard());
        column.add(Box.createVerticalStrut(16));
        column.add(buildPasswordCard());
        column.add(Box.createVerticalGlue());
        return Ui.transparentScroll(column);
    }

    private CardPanel buildDetailsCard() {
        CardPanel card = new CardPanel("Personal details");
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 330));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        FormGrid grid = new FormGrid();
        grid.addRow("Full name", nameField);
        grid.addRow("Department", departmentBox);
        grid.addRow("Semester", semesterSpinner);
        grid.addRow("Email", emailField);

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);
        content.add(grid, BorderLayout.NORTH);
        content.add(Ui.label("Your USN is the account identifier and cannot be changed.",
                11, Font.PLAIN, Theme.MUTED), BorderLayout.CENTER);

        JPanel actions = new JPanel(new BorderLayout(0, 6));
        actions.setOpaque(false);
        saveProfileButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        actions.add(saveProfileButton, BorderLayout.NORTH);
        actions.add(profileMessage, BorderLayout.SOUTH);
        content.add(actions, BorderLayout.SOUTH);

        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private CardPanel buildPasswordCard() {
        CardPanel card = new CardPanel("Change password");
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 300));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        currentField.setEchoChar('\u2022');
        newField.setEchoChar('\u2022');
        confirmField.setEchoChar('\u2022');

        FormGrid grid = new FormGrid();
        grid.addRow("Current", currentField);
        grid.addRow("New", newField);
        grid.addRow("Confirm", confirmField);

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);
        content.add(grid, BorderLayout.NORTH);
        content.add(Ui.label("Use at least 8 characters. A fresh random salt is generated.",
                11, Font.PLAIN, Theme.MUTED), BorderLayout.CENTER);

        JPanel actions = new JPanel(new BorderLayout(0, 6));
        actions.setOpaque(false);
        changePasswordButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        actions.add(changePasswordButton, BorderLayout.NORTH);
        actions.add(passwordMessage, BorderLayout.SOUTH);
        content.add(actions, BorderLayout.SOUTH);

        card.add(content, BorderLayout.CENTER);
        return card;
    }

    @Override
    public void onShow() {
        Student student = context.studentService.requireById(AccessControl.current().accountId());
        avatarInitial.setText(AccessControl.current().initial());
        nameLabel.setText(student.getName());
        usnLabel.setText("USN " + student.getUsn());
        departmentLabel.setText(student.getDepartment() + "  |  Semester " + student.getSemester());
        nameField.setText(student.getName());
        selectDepartment(student.getDepartment());
        semesterSpinner.setValue(Math.max(1, Math.min(8, student.getSemester())));
        emailField.setText(student.getEmail());
        profileMessage.clear();
        passwordMessage.clear();
        currentField.setText("");
        newField.setText("");
        confirmField.setText("");
    }

    private void selectDepartment(String department) {
        for (int i = 0; i < departmentBox.getItemCount(); i++) {
            if (departmentBox.getItemAt(i).equalsIgnoreCase(department)) {
                departmentBox.setSelectedIndex(i);
                return;
            }
        }
        departmentBox.setSelectedItem("Other");
    }

    private void saveProfile() {
        profileMessage.clear();
        try {
            Student updated = context.studentService.updateProfile(
                    AccessControl.current().accountId(),
                    nameField.getText(),
                    String.valueOf(departmentBox.getSelectedItem()),
                    (Integer) semesterSpinner.getValue(),
                    emailField.getText());
            context.authService.refreshStudentSession(updated);
            avatarInitial.setText(updated.getName().isBlank() ? "?" : updated.getName().substring(0, 1).toUpperCase());
            nameLabel.setText(updated.getName());
            departmentLabel.setText(updated.getDepartment() + "  |  Semester " + updated.getSemester());
            profileMessage.success("Profile updated.");
            ToastHost.success(this, "Profile updated.");
        } catch (Exception ex) {
            profileMessage.error(ex.getMessage());
        }
    }

    private void changePassword() {
        passwordMessage.clear();
        try {
            context.studentService.changePassword(AccessControl.current().accountId(),
                    currentField.getPassword(), newField.getPassword(), confirmField.getPassword());
            currentField.setText("");
            newField.setText("");
            confirmField.setText("");
            passwordMessage.success("Password updated.");
            ToastHost.success(this, "Password updated. Use it next time you sign in.");
        } catch (Exception ex) {
            passwordMessage.error(ex.getMessage());
        }
    }
}
