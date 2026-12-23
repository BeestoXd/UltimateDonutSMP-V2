package com.bx.ultimateDonutSmp2.storage;

import java.sql.SQLException;

/**
 * Tells "somebody else already made that change" apart from a real schema problem.
 *
 * <p>Servers of a network share one database and usually start together. Both look for a column or an
 * index, both find it missing, and the slower one is told it exists by the time it adds it (#384).
 */
public final class SchemaErrors {

    private static final int MYSQL_TABLE_EXISTS = 1050;
    private static final int MYSQL_DUPLICATE_COLUMN = 1060;
    private static final int MYSQL_DUPLICATE_KEY_NAME = 1061;

    private SchemaErrors() {
    }

    public static boolean isAlreadyDone(SQLException exception) {
        if (exception == null) {
            return false;
        }
        int code = exception.getErrorCode();
        return code == MYSQL_TABLE_EXISTS || code == MYSQL_DUPLICATE_COLUMN || code == MYSQL_DUPLICATE_KEY_NAME;
    }

    /** Swallows {@code exception} when the change is already in place, and throws it otherwise. */
    public static void ignoreIfAlreadyDone(SQLException exception) throws SQLException {
        if (!isAlreadyDone(exception)) {
            throw exception;
        }
    }
}
