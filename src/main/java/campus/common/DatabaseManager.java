package campus.common;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * 进程内唯一的 SQLite 连接。桌面程序一次只打开一个库文件。
 */
public final class DatabaseManager {

    public static final Path DEFAULT_DATABASE = Paths.get("data", "campus_resource.db");
    public static final Path DEFAULT_SCRIPT = Paths.get("sql", "init.sql");

    private static DatabaseManager instance;

    private Connection connection;

    private DatabaseManager() {
    }

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    public synchronized Connection open() {
        return open(DEFAULT_DATABASE, DEFAULT_SCRIPT);
    }

    public synchronized Connection open(Path databaseFile, Path initScript) {
        closeQuietly();
        try {
            Path parent = databaseFile.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            connection = DriverManager.getConnection("jdbc:sqlite:" + databaseFile.toAbsolutePath());
            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = ON");
            }
            runScript(initScript);
            return connection;
        } catch (Exception ex) {
            closeQuietly();
            throw new AppException("无法打开数据库", ex);
        }
    }

    public synchronized Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                throw new AppException("数据库尚未打开");
            }
        } catch (SQLException ex) {
            throw new AppException("数据库连接不可用", ex);
        }
        return connection;
    }

    public synchronized void close() {
        closeQuietly();
    }

    private void closeQuietly() {
        if (connection == null) {
            return;
        }
        try {
            if (!connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException ignored) {
            // 关闭失败不影响下一次打开。
        } finally {
            connection = null;
        }
    }

    private void runScript(Path script) throws Exception {
        String sql = readScript(script).replaceAll("(?m)^--.*$", "");
        for (String part : sql.split(";")) {
            String statementText = part.trim();
            if (statementText.isEmpty()) {
                continue;
            }
            try (Statement statement = connection.createStatement()) {
                statement.execute(statementText);
            }
        }
    }

    /**
     * 优先读取外部 sql/init.sql，方便开发时修改；打包后从 jar 内读取同名资源。
     */
    private String readScript(Path script) throws Exception {
        if (Files.exists(script)) {
            return new String(Files.readAllBytes(script), StandardCharsets.UTF_8);
        }
        try (java.io.InputStream input = DatabaseManager.class.getResourceAsStream("/sql/init.sql")) {
            if (input == null) {
                throw new AppException("找不到数据库初始化脚本：" + script);
            }
            java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int length;
            while ((length = input.read(buffer)) != -1) {
                output.write(buffer, 0, length);
            }
            return new String(output.toByteArray(), StandardCharsets.UTF_8);
        }
    }
}
