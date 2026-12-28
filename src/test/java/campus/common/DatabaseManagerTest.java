package campus.common;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseManagerTest {

    @AfterEach
    void closeDatabase() {
        DatabaseManager.getInstance().close();
    }

    @Test
    void initCreatesEightTablesAndFiveCategories() throws Exception {
        Path directory = Files.createTempDirectory("campus-db-");
        Path database = directory.resolve("campus.db");
        Connection connection = DatabaseManager.getInstance().open(database, DatabaseManager.DEFAULT_SCRIPT);

        Set<String> tables = new HashSet<String>();
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(
                     "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%'")) {
            while (resultSet.next()) {
                tables.add(resultSet.getString(1));
            }
        }
        assertTrue(tables.contains("user"));
        assertTrue(tables.contains("category"));
        assertTrue(tables.contains("item"));
        assertTrue(tables.contains("favorite"));
        assertTrue(tables.contains("trade"));
        assertTrue(tables.contains("review"));
        assertTrue(tables.contains("conversation"));
        assertTrue(tables.contains("conversation_message"));
        assertEquals(8, tables.size());

        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT COUNT(*) FROM category")) {
            assertTrue(resultSet.next());
            assertEquals(5, resultSet.getInt(1));
        }
    }
}
