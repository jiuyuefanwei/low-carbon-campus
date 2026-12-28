package campus.common;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 登录、发布、下架、流转状态变化和评价的操作记录。
 */
public final class OperationLogger {

    private static final OperationLogger INSTANCE = new OperationLogger();
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final List<String> entries = new ArrayList<String>();
    private Path logFile = Paths.get("logs", "operation.log");

    private OperationLogger() {
    }

    public static OperationLogger getInstance() {
        return INSTANCE;
    }

    public void login(String username) {
        record("登录", username);
    }

    public void publish(long itemId, String itemName) {
        record("发布", itemId + " " + itemName);
    }

    public void takeDown(long itemId) {
        record("下架", String.valueOf(itemId));
    }

    public void tradeStatus(long tradeId, String status) {
        record("流转", tradeId + " " + status);
    }

    public void review(long tradeId, int rating) {
        record("评价", tradeId + " " + rating);
    }

    public void admin(String action, String detail) {
        record("管理", action + " " + safe(detail));
    }

    public synchronized List<String> entries() {
        return Collections.unmodifiableList(new ArrayList<String>(entries));
    }

    public synchronized void clear() {
        entries.clear();
    }

    synchronized void setLogFile(Path logFile) {
        this.logFile = logFile;
    }

    private void record(String action, String detail) {
        String line = LocalDateTime.now().format(TIME) + " " + action + " " + safe(detail);
        synchronized (this) {
            entries.add(line);
            write(line);
        }
    }

    private void write(String line) {
        try {
            Path parent = logFile.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.write(logFile, (line + System.lineSeparator()).getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ex) {
            throw new AppException("无法写入操作日志", ex);
        }
    }

    private static String safe(String detail) {
        return detail == null ? "" : detail;
    }
}
