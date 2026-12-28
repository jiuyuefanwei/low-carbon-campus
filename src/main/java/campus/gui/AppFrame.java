package campus.gui;

import campus.common.Session;

import javax.swing.JFrame;
import javax.swing.JPanel;
import java.awt.CardLayout;
import java.awt.Dimension;

/**
 * 程序唯一的窗口：登录页和主界面在同一个窗口里用卡片切换，
 * 登录成功后不再弹新窗口，只在原地过渡到主界面。
 */
public class AppFrame extends JFrame {

    /** 登录窗固定小尺寸、不可缩放；登录后换成主界面的常规尺寸。 */
    private static final Dimension LOGIN_SIZE = new Dimension(480, 680);
    private static final Dimension MAIN_SIZE = new Dimension(1200, 760);
    private static final Dimension MAIN_MIN = new Dimension(1000, 660);

    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    private LoginPanel login;
    private MainFrame main;

    public AppFrame() {
        setTitle("青叶 · 校园闲置流转");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        root.setBackground(UiTheme.CANVAS);
        setContentPane(root);
        showLogin();
    }

    /**
     * 回到登录页：清掉上一个账号的页面与事件监听，只保留一个登录视图。
     */
    public void showLogin() {
        DataChangeBus.get().clear();
        Session.getInstance().logout();
        if (main != null) {
            root.remove(main);
            main = null;
        }
        if (login == null) {
            login = new LoginPanel(this);
            root.add(login, "login");
        } else {
            login.reset();
        }
        cards.show(root, "login");
        setResizable(false);
        setMinimumSize(LOGIN_SIZE);
        restore(LOGIN_SIZE);
        setLocationRelativeTo(null);
        root.revalidate();
        root.repaint();
        login.focusAccount();
    }

    /**
     * 登录成功后原地切到主界面：窗口从固定小窗展开成可缩放的主界面尺寸，位置重新居中。
     */
    public void showMain() {
        if (main != null) {
            root.remove(main);
        }
        main = new MainFrame(this);
        root.add(main, "main");
        cards.show(root, "main");
        setResizable(true);
        setMinimumSize(MAIN_MIN);
        restore(MAIN_SIZE);
        setLocationRelativeTo(null);
        root.revalidate();
        root.repaint();
    }

    /**
     * 先取消最大化再改尺寸，否则最大化状态下 setSize 不生效。
     */
    private void restore(Dimension size) {
        if (getExtendedState() != JFrame.NORMAL) {
            setExtendedState(JFrame.NORMAL);
        }
        setSize(size);
    }

    public void logout() {
        showLogin();
    }
}