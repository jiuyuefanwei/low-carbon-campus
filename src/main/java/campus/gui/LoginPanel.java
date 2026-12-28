package campus.gui;

import campus.common.OperationLogger;
import campus.common.Session;
import campus.gui.component.BrandMark;
import campus.gui.component.FieldLabel;
import campus.gui.component.PrimaryButton;
import campus.user.User;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * 登录 / 注册视图：固定小窗里的整屏登录面板，窗口本身就是这块白底，不再套漂浮卡片。
 * 表单列固定宽度居中，登录成功后同一窗口展开成主界面。
 */
public class LoginPanel extends JPanel {

    private static final int COLUMN = 340;

    private final AppFrame app;
    private final CardLayout cards = new CardLayout();
    /**
     * 面板高度跟随当前显示的表单：CardLayout 默认按最高的那张卡撑开，
     * 登录页就会被推得很空，所以这里让首选高度取当前可见表单。
     */
    private final JPanel formHost = new JPanel(cards) {
        @Override
        public Dimension getPreferredSize() {
            for (java.awt.Component child : getComponents()) {
                if (child.isVisible()) {
                    return child.getPreferredSize();
                }
            }
            return super.getPreferredSize();
        }
    };
    private final JLabel message = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel formTitle = new JLabel("创建账号", SwingConstants.CENTER);
    /** 登录页不显示标题，整块（标题 + 下方间距）一起隐藏，避免留白。 */
    private final JPanel titleBlock = new JPanel();

    private final JTextField loginName = new JTextField();
    private final JPasswordField loginPassword = new JPasswordField();
    private final JTextField registerName = new JTextField();
    private final JPasswordField registerPassword = new JPasswordField();
    private final JPasswordField registerConfirm = new JPasswordField();
    private final JTextField registerNick = new JTextField();
    private final PrimaryButton loginButton = new PrimaryButton("登录");
    private final PrimaryButton registerButton = new PrimaryButton("注册");
    private final Chip studentChip = new Chip("学生 · xiaowang");
    private final Chip adminChip = new Chip("管理员 · admin");

    public LoginPanel(AppFrame app) {
        this.app = app;
        setLayout(new GridBagLayout());
        setBackground(UiTheme.PAPER);

        JTextField[] fields = {loginName, loginPassword, registerName, registerPassword, registerConfirm, registerNick};
        for (JTextField field : fields) {
            UiTheme.styleField(field);
            // 密码框右侧还有「显示」开关，宽度要让出来，整列才和按钮一样宽。
            int width = field instanceof JPasswordField ? COLUMN - 56 : COLUMN;
            field.setPreferredSize(new Dimension(width, 40));
            field.setMinimumSize(new Dimension(120, 40));
        }

        formHost.setOpaque(false);
        formHost.setAlignmentX(CENTER_ALIGNMENT);
        formHost.add(buildLoginForm(), "login");
        formHost.add(buildRegisterForm(), "register");
        cards.show(formHost, "login");

        JPanel column = new JPanel();
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        column.setOpaque(false);
        column.add(head());
        column.add(formHost);
        add(column);

        fillDemoAccount();
    }

    /**
     * 退出登录后回到这里时重置表单，避免残留上一位用户的信息。
     */
    public void reset() {
        cards.show(formHost, "login");
        titleBlock.setVisible(false);
        message.setText(" ");
        fillDemoAccount();
    }

    public void focusAccount() {
        loginName.requestFocusInWindow();
    }

    /**
     * 预填演示账号，方便课堂演示和老师验收：登录直接回车即可，注册页也备好一组新账号。
     */
    private void fillDemoAccount() {
        loginName.setText("xiaowang");
        loginPassword.setText("123456");
        registerName.setText("demo01");
        registerPassword.setText("123456");
        registerConfirm.setText("123456");
        registerNick.setText("演示同学");
        selectChip(studentChip);
    }

    /**
     * 演示账号快捷切换：点一下就填好账号密码，不用手敲 admin123。
     */
    private void useDemo(String account, String password, Chip chip) {
        loginName.setText(account);
        loginPassword.setText(password);
        message.setText(" ");
        selectChip(chip);
        loginButton.requestFocusInWindow();
    }

    private void selectChip(Chip chip) {
        studentChip.setActive(chip == studentChip);
        adminChip.setActive(chip == adminChip);
    }

    /**
     * 面板顶部：居中的品牌标识、产品名和表单标题，除必要信息外不放宣传文案。
     */
    private JPanel head() {
        JPanel head = new JPanel();
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        head.setOpaque(false);
        head.setAlignmentX(CENTER_ALIGNMENT);

        JPanel mark = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        mark.setOpaque(false);
        mark.setAlignmentX(CENTER_ALIGNMENT);
        mark.add(new BrandMark(46));
        head.add(mark);
        head.add(Box.createVerticalStrut(12));

        JLabel name = new JLabel("青叶");
        name.setFont(UiTheme.font(Font.BOLD, 22));
        name.setForeground(UiTheme.INK);
        name.setAlignmentX(CENTER_ALIGNMENT);
        head.add(name);
        head.add(Box.createVerticalStrut(26));

        formTitle.setFont(UiTheme.font(Font.BOLD, UiTheme.TITLE));
        formTitle.setForeground(UiTheme.INK);
        formTitle.setAlignmentX(CENTER_ALIGNMENT);
        titleBlock.setLayout(new BoxLayout(titleBlock, BoxLayout.Y_AXIS));
        titleBlock.setOpaque(false);
        titleBlock.setAlignmentX(CENTER_ALIGNMENT);
        titleBlock.add(formTitle);
        titleBlock.add(Box.createVerticalStrut(22));
        titleBlock.setVisible(false);
        head.add(titleBlock);
        return head;
    }

    private JPanel buildLoginForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints c = fieldConstraints();

        JPanel chips = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        chips.setOpaque(false);
        chips.add(studentChip);
        chips.add(adminChip);
        studentChip.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                useDemo("xiaowang", "123456", studentChip);
            }
        });
        adminChip.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                useDemo("admin", "admin123", adminChip);
            }
        });
        c.gridy = 0;
        c.insets = new Insets(0, 0, 20, 0);
        form.add(chips, c);

        addField(form, c, 1, "账号", loginName);
        addField(form, c, 3, "密码", passwordRow(loginPassword));

        loginButton.setPreferredSize(new Dimension(COLUMN, 42));
        loginButton.addActionListener(e -> doLogin());
        c.gridy = 5;
        c.insets = new Insets(10, 0, 0, 0);
        form.add(loginButton, c);

        c.gridy = 6;
        c.insets = new Insets(12, 0, 0, 0);
        form.add(switchRow("没有账号？", "注册", new Runnable() {
            @Override
            public void run() {
                showForm("register");
            }
        }), c);

        message.setForeground(UiTheme.DANGER);
        message.setFont(UiTheme.font(Font.PLAIN, UiTheme.META));
        c.gridy = 7;
        c.insets = new Insets(6, 0, 0, 0);
        form.add(message, c);
        return form;
    }

    private JPanel buildRegisterForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints c = fieldConstraints();
        addField(form, c, 0, "账号", registerName);
        addField(form, c, 2, "密码", passwordRow(registerPassword));
        addField(form, c, 4, "确认密码", registerConfirm);
        addField(form, c, 6, "昵称（可空）", registerNick);

        registerButton.setPreferredSize(new Dimension(COLUMN, 42));
        registerButton.addActionListener(e -> doRegister());
        c.gridy = 8;
        c.insets = new Insets(4, 0, 0, 0);
        form.add(registerButton, c);

        c.gridy = 9;
        c.insets = new Insets(12, 0, 0, 0);
        form.add(switchRow("已有账号？", "登录", new Runnable() {
            @Override
            public void run() {
                showForm("login");
            }
        }), c);
        return form;
    }

    /**
     * 在登录与注册之间切换：同步标题与回车默认按钮。
     */
    private void showForm(String key) {
        message.setText(" ");
        cards.show(formHost, key);
        boolean login = "login".equals(key);
        titleBlock.setVisible(!login);
        if (getRootPane() != null) {
            getRootPane().setDefaultButton(login ? loginButton : registerButton);
        }
        formHost.getParent().revalidate();
        formHost.getParent().repaint();
    }

    private JPanel passwordRow(final JPasswordField field) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 1, 1, 0, UiTheme.LINE),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        final JLabel toggle = new JLabel("显示", SwingConstants.CENTER);
        toggle.setPreferredSize(new Dimension(56, 40));
        toggle.setOpaque(true);
        toggle.setBackground(UiTheme.PAPER);
        toggle.setForeground(UiTheme.PRIMARY);
        toggle.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        toggle.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 1, UiTheme.LINE));
        toggle.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        toggle.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (field.getEchoChar() == 0) {
                    field.setEchoChar('\u2022');
                    toggle.setText("显示");
                } else {
                    field.setEchoChar((char) 0);
                    toggle.setText("隐藏");
                }
            }
        });
        row.add(field, BorderLayout.CENTER);
        row.add(toggle, BorderLayout.EAST);
        return row;
    }

    private void addField(JPanel form, GridBagConstraints c, int row, String label, JComponent field) {
        c.gridy = row;
        c.insets = new Insets(0, 0, 6, 0);
        form.add(new FieldLabel(label), c);
        c.gridy = row + 1;
        c.insets = new Insets(0, 0, 14, 0);
        form.add(field, c);
    }

    private JPanel switchRow(String question, String action, final Runnable go) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        row.setOpaque(false);
        JLabel q = new JLabel(question);
        q.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        q.setForeground(UiTheme.MUTED);
        JLabel a = new JLabel(action);
        a.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        a.setForeground(UiTheme.PRIMARY);
        a.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        a.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                go.run();
            }
        });
        row.add(q);
        row.add(a);
        return row;
    }

    private GridBagConstraints fieldConstraints() {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        return c;
    }

    private void doLogin() {
        try {
            enter(Services.get().users().login(loginName.getText(), new String(loginPassword.getPassword())));
        } catch (RuntimeException ex) {
            message.setText(ex.getMessage());
        }
    }

    private void doRegister() {
        try {
            User user = Services.get().users().register(
                    registerName.getText(),
                    new String(registerPassword.getPassword()),
                    new String(registerConfirm.getPassword()));
            String nick = registerNick.getText() == null ? "" : registerNick.getText().trim();
            if (!nick.isEmpty()) {
                Services.get().users().updateUserInfo(user.getId(), nick, user.getPhone(), user.getEmail());
            }
            Ui.showInfo(this, "注册成功，请登录");
            showForm("login");
            loginName.setText(user.getUsername());
            loginPassword.setText("");
            message.setText(" ");
        } catch (RuntimeException ex) {
            Ui.showError(this, ex.getMessage());
        }
    }

    private void enter(User user) {
        Session.getInstance().login(user);
        OperationLogger.getInstance().login(user.getUsername());
        app.showMain();
    }

    /**
     * 演示账号胶囊：选中态用浅绿底 + 主色文字，和登录按钮同一套色。
     */
    private static final class Chip extends JLabel {

        private boolean active;
        private boolean hover;

        private Chip(String text) {
            super(text, SwingConstants.CENTER);
            setFont(UiTheme.font(Font.PLAIN, UiTheme.META));
            setForeground(UiTheme.MUTED);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 16));
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseEntered(java.awt.event.MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(java.awt.event.MouseEvent e) {
                    hover = false;
                    repaint();
                }
            });
        }

        private void setActive(boolean active) {
            this.active = active;
            setForeground(active ? UiTheme.PRIMARY : UiTheme.MUTED);
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension size = super.getPreferredSize();
            return new Dimension(size.width, 32);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                    java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(active ? UiTheme.TINT : hover ? UiTheme.HOVER : UiTheme.PAPER);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
            g2.setColor(active ? UiTheme.ACCENT : UiTheme.LINE);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }
}