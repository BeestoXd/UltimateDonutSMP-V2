package com.bx.ultimateDonutSmp2.managers;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLSyntaxErrorException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Two servers that start together both find a column or an index missing, and the slower one gets an
 * error for adding it again. That error used to turn the whole plugin off (#384). The same database
 * also refused orders for enchanted items, because their data didn't fit the column (#385).
 */
class SharedSchemaSetupTest {

    @Test
    void aColumnAddedByAnotherServerMeanwhileIsFine() throws Exception {
        DatabaseManager database = mysql(List.of(), new SQLSyntaxErrorException(
                "Duplicate column name 'server_id'", "42S21", 1060), new ArrayList<>());
        assertDoesNotThrow(() -> addColumn(database));
    }

    @Test
    void anIndexAddedByAnotherServerMeanwhileIsFine() throws Exception {
        DatabaseManager database = mysql(List.of(), new SQLSyntaxErrorException(
                "Duplicate key name 'idx_hide_states_alias'", "42000", 1061), new ArrayList<>());
        assertDoesNotThrow(() -> database.createIndexIfMissing(
                "idx_hide_states_alias", "hide_states", "alias_normalized"));
    }

    @Test
    void otherSchemaErrorsStillStopTheStart() throws Exception {
        DatabaseManager database = mysql(List.of(), new SQLSyntaxErrorException(
                "ALTER command denied to user", "42000", 1142), new ArrayList<>());
        assertThrows(SQLException.class, () -> addColumn(database));
    }

    @Test
    void itemColumnsStayTextOnMySql() throws Exception {
        String adapted = mysql(List.of(), null, new ArrayList<>()).adaptSchemaSql(
                "CREATE TABLE orders (owner_name TEXT NOT NULL, requested_item_data TEXT NOT NULL,"
                        + " requested_material_key TEXT NOT NULL, enter_message TEXT)");
        assertTrue(adapted.contains("requested_item_data TEXT NOT NULL"), adapted);
        assertTrue(adapted.contains("requested_material_key TEXT NOT NULL"), adapted);
        assertTrue(adapted.contains("enter_message TEXT"), adapted);
        assertTrue(adapted.contains("owner_name VARCHAR(191) NOT NULL"), adapted);
    }

    @Test
    void aColumnCreatedTooNarrowIsWidenedOnce() throws Exception {
        List<String> statements = new ArrayList<>();
        mysql(List.of(Map.of("TYPE_NAME", "VARCHAR", "IS_NULLABLE", "NO")), null, statements)
                .widenToText("orders", "requested_item_data");
        assertEquals(List.of("ALTER TABLE orders MODIFY requested_item_data TEXT NOT NULL"), statements);

        statements.clear();
        mysql(List.of(Map.of("TYPE_NAME", "TEXT", "IS_NULLABLE", "NO")), null, statements)
                .widenToText("orders", "requested_item_data");
        assertTrue(statements.isEmpty(), "already wide enough");
    }

    private static void addColumn(DatabaseManager database) throws Throwable {
        Method method = DatabaseManager.class.getDeclaredMethod(
                "ensureColumnExists", String.class, String.class, String.class);
        method.setAccessible(true);
        try {
            method.invoke(database, "homes", "server_id", "VARCHAR(64) DEFAULT ''");
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }

    /** A MySQL database that reports these columns, and answers every statement with {@code failure}. */
    private static DatabaseManager mysql(
            List<Map<String, String>> columns,
            SQLException failure,
            List<String> statements
    ) throws Exception {
        Statement statement = proxy(Statement.class, (method, args) -> {
            if (method.equals("execute")) {
                if (failure != null) {
                    throw failure;
                }
                statements.add(String.valueOf(args[0]));
                return false;
            }
            return null;
        });
        DatabaseMetaData metaData = proxy(DatabaseMetaData.class, (method, args) -> rows(
                method.equals("getColumns") ? columns : List.of()));
        Connection connection = proxy(Connection.class, (method, args) -> switch (method) {
            case "getMetaData" -> metaData;
            case "createStatement" -> statement;
            default -> null;
        });
        DatabaseManager database = new DatabaseManager(null);
        set(database, "databaseType", DatabaseManager.DatabaseType.MYSQL);
        set(database, "connection", connection);
        return database;
    }

    private static ResultSet rows(List<Map<String, String>> rows) {
        int[] at = {-1};
        return proxy(ResultSet.class, (method, args) -> switch (method) {
            case "next" -> ++at[0] < rows.size();
            case "getString" -> rows.get(at[0]).get(String.valueOf(args[0]));
            default -> null;
        });
    }

    private interface Answer {
        Object of(String method, Object[] args) throws Throwable;
    }

    private static <T> T proxy(Class<T> type, Answer answer) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (self, method, args) -> answer.of(method.getName(), args)));
    }

    private static void set(DatabaseManager database, String field, Object value) throws Exception {
        Field declared = DatabaseManager.class.getDeclaredField(field);
        declared.setAccessible(true);
        declared.set(database, value);
    }
}
