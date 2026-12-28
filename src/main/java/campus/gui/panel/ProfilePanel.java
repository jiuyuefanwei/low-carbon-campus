package campus.gui.panel;

import campus.common.Session;
import campus.gui.DataChangeBus;
import campus.gui.DataChangeListener;
import campus.gui.Labels;
import campus.gui.Services;
import campus.gui.Ui;
import campus.gui.UiTheme;
import campus.gui.component.BrandMark;
import campus.gui.component.FieldLabel;
import campus.gui.component.PrimaryButton;
import campus.gui.component.RoundedPanel;
import campus.gui.component.Shell;
import campus.user.User;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;

/**
 * 个人资料：头像、昵称、手机、邮箱，以及修改密码。
 */
public class ProfilePanel extends JPanel implements DataChangeListener {

    private final JLabel avatar = new BrandMark(56);
    private final JLabel displayName = new JLabel();
    private final JLabel account = Shell.meta(" ");
    private final JTextField nameField = new JTextField();
    private final JTextField phoneField = new JTextField();
    private final JTextField emailField = new JTextField();
    private final JPasswordField oldPassword = new JPasswordField();
    private final JPasswordField newPassword = new JPasswordField();
    private final JPasswordField confirmPassword = new JPasswordField();

    public ProfilePanel() {
        setLayout(new BorderLayout());
        setOpaque(false);
        add(buildCard(), BorderLayout.CENTER);
        DataChangeBus.get().add(this);
        reload();
    }

    private JPanel buildCard() {
        RoundedPanel card = Shell.paper(24);
        card.setLayout(new BorderLayout(0, 20));
        card.add(header(), BorderLayout.NORTH);
        card.add(forms(), BorderLayout.CENTER);
        return card;
    }

    private JPanel header() {
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.X_AXIS));
        left.setOpaque(false);
        left.add(avatar);
        left.add(Box.createHorizontalStrut(14));
        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setOpaque(false);
        displayName.setFont(UiTheme.font(Font.BOLD, UiTheme.TITLE));
        displayName.setForeground(UiTheme.INK);
        account.setFont(UiTheme.font(Font.PLAIN, UiTheme.META));
        account.setForeground(UiTheme.MUTED);
        info.add(displayName);
        info.add(Box.createVerticalStrut(4));
        info.add(account);
        left.add(info);
        head.add(left, BorderLayout.WEST);
        head.setBorder(UiTheme.pad(0, 0, 16, 0));
        return head;
    }

    private JPanel forms() {
        JPanel row = new JPanel(new GridLayout(1, 2, 32, 0));
        row.setOpaque(false);
        row.add(profileForm());
        row.add(passwordForm());
        return row;
    }

    private JPanel profileForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.insets = new Insets(0, 0, 10, 0);

        JLabel title = Shell.h3("基本资料");
        title.setBorder(UiTheme.pad(0, 0, 4, 0));
        c.gridy = 0;
        form.add(title, c);
        c.gridy = 1;
        form.add(labeled("昵称", nameField), c);
        c.gridy = 2;
        form.add(labeled("手机号", phoneField), c);
        c.gridy = 3;
        form.add(labeled("邮箱", emailField), c);

        PrimaryButton save = new PrimaryButton("保存资料");
        save.setPreferredSize(new Dimension(120, 38));
        save.addActionListener(e -> saveProfile());
        JPanel actions = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 8));
        actions.setOpaque(false);
        actions.add(save);
        c.gridy = 4;
        c.insets = new Insets(6, 0, 0, 0);
        form.add(actions, c);
        c.gridy = 5;
        c.weighty = 1;
        form.add(filler(), c);

        UiTheme.styleField(nameField);
        UiTheme.styleField(phoneField);
        UiTheme.styleField(emailField);
        fit(nameField);
        fit(phoneField);
        fit(emailField);
        return form;
    }

    private JPanel passwordForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.insets = new Insets(0, 0, 10, 0);

        JLabel title = Shell.h3("修改密码");
        title.setBorder(UiTheme.pad(0, 0, 4, 0));
        c.gridy = 0;
        form.add(title, c);
        c.gridy = 1;
        form.add(labeled("当前密码", oldPassword), c);
        c.gridy = 2;
        form.add(labeled("新密码（至少 6 位）", newPassword), c);
        c.gridy = 3;
        form.add(labeled("确认新密码", confirmPassword), c);

        PrimaryButton save = new PrimaryButton("更新密码");
        save.setPreferredSize(new Dimension(120, 38));
        save.addActionListener(e -> savePassword());
        JPanel actions = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 8));
        actions.setOpaque(false);
        actions.add(save);
        c.gridy = 4;
        c.insets = new Insets(6, 0, 0, 0);
        form.add(actions, c);
        c.gridy = 5;
        c.weighty = 1;
        form.add(filler(), c);

        stylePassword(oldPassword);
        stylePassword(newPassword);
        stylePassword(confirmPassword);
        return form;
    }

    private JPanel labeled(String text, java.awt.Component field) {
        JPanel wrap = new JPanel(new BorderLayout(0, 6));
        wrap.setOpaque(false);
        wrap.add(new FieldLabel(text), BorderLayout.NORTH);
        wrap.add(field, BorderLayout.CENTER);
        return wrap;
    }

    private JPanel filler() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        return panel;
    }

    private void stylePassword(JPasswordField field) {
        field.setPreferredSize(new Dimension(280, 40));
        field.setBorder(UiTheme.fieldBorder());
        field.setBackground(UiTheme.PAPER);
        field.setForeground(UiTheme.INK);
        field.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
    }

    private void fit(JTextField field) {
        field.setPreferredSize(new Dimension(280, 40));
        field.setMinimumSize(new Dimension(120, 40));
    }

    @Override
    public void onDataChanged(String event) {
        if (!nameField.isFocusOwner() && !phoneField.isFocusOwner() && !emailField.isFocusOwner()) {
            reload();
        }
    }

    public void reload() {
        User sessionUser = Session.getInstance().currentUser();
        if (sessionUser == null) {
            return;
        }
        User user = Services.get().users().getUserById(sessionUser.getId());
        displayName.setText(user.getDisplayName());
        account.setText("账号 " + user.getUsername() + " · " + Labels.role(user.getRole())
                + " · 信用 " + user.getCreditScore());
        avatar.setText(Shell.firstChar(user.getDisplayName()));
        nameField.setText(user.getDisplayName());
        phoneField.setText(user.getPhone() == null ? "" : user.getPhone());
        emailField.setText(user.getEmail() == null ? "" : user.getEmail());
    }

    private void saveProfile() {
        try {
            long userId = Session.getInstance().currentUser().getId();
            Services.get().users().updateUserInfo(userId, nameField.getText(), phoneField.getText(),
                    emailField.getText());
            Session.getInstance().login(Services.get().users().getUserById(userId));
            DataChangeBus.get().fire(DataChangeBus.USERS);
            Ui.showInfo(this, "资料已保存");
        } catch (RuntimeException ex) {
            Ui.handle(this, ex);
        }
    }

    private void savePassword() {
        try {
            long userId = Session.getInstance().currentUser().getId();
            Services.get().users().changePassword(
                    userId,
                    new String(oldPassword.getPassword()),
                    new String(newPassword.getPassword()),
                    new String(confirmPassword.getPassword()));
            oldPassword.setText("");
            newPassword.setText("");
            confirmPassword.setText("");
            Ui.showInfo(this, "密码已更新");
        } catch (RuntimeException ex) {
            Ui.handle(this, ex);
        }
    }
}