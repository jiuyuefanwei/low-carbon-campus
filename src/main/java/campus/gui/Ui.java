package campus.gui;

import campus.common.BusinessException;
import campus.gui.component.Toast;

import javax.swing.JOptionPane;
import java.awt.Component;

public final class Ui {

    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "无法完成操作", JOptionPane.ERROR_MESSAGE);
    }

    public static void showInfo(Component parent, String message) {
        Toast.show(parent, message);
    }

    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "请确认",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    public static String input(Component parent, String title, String message) {
        return JOptionPane.showInputDialog(parent, message, title, JOptionPane.PLAIN_MESSAGE);
    }

    public static void handle(Component parent, RuntimeException exception) {
        if (exception instanceof BusinessException) {
            showError(parent, exception.getMessage());
            return;
        }
        showError(parent, exception.getMessage() == null ? "发生未知错误" : exception.getMessage());
    }

    public static Double parsePrice(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            return Double.parseDouble(text.trim());
        } catch (NumberFormatException ex) {
            throw new BusinessException("价格必须是非负数字");
        }
    }

    private Ui() {
    }
}
