package campus.gui;

import campus.common.AppException;
import campus.common.DatabaseManager;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * 桌面程序入口。先打开数据库，再进入登录界面。
 */
public final class CampusApp {

    public static void main(String[] args) {
        UiTheme.install();
        try {
            DatabaseManager.getInstance().open();
            DemoData.seed(DatabaseManager.getInstance().getConnection());
        } catch (AppException ex) {
            SwingUtilities.invokeLater(new Runnable() {
                @Override
                public void run() {
                    Ui.showError(null, "无法打开数据库：" + ex.getMessage());
                }
            });
            return;
        }
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                try {
                    UIManager.put("OptionPane.background", UiTheme.PAPER);
                    new AppFrame().setVisible(true);
                } catch (RuntimeException ex) {
                    Ui.showError(null, ex.getMessage());
                }
            }
        });
    }

    private CampusApp() {
    }
}
