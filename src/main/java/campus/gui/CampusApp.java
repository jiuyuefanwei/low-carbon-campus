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
            final String message = databaseErrorMessage(ex);
            SwingUtilities.invokeLater(new Runnable() {
                @Override
                public void run() {
                    Ui.showError(null, message);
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

    private static String databaseErrorMessage(AppException exception) {
        Throwable cause = exception;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        String detail = cause.getMessage();
        if (cause == exception || detail == null || detail.trim().isEmpty()) {
            return exception.getMessage();
        }
        return exception.getMessage() + "：" + detail;
    }

    private CampusApp() {
    }
}
