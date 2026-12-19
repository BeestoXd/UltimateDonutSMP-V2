package com.bx.ultimateDonutSmp2.managers;

import org.junit.jupiter.api.Test;

import java.net.ConnectException;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseManagerStartupFailureTest {

    @Test
    void aManagerThatNeverInitializedIsNotReady() {
        assertFalse(new DatabaseManager(null).isReady());
    }

    @Test
    void theInnermostReasonIsReported() {
        Exception failure = new RuntimeException("Failed to initialize pool: Communications link failure",
                new SQLException("Communications link failure\n\nThe last packet sent successfully...",
                        new ConnectException("Connection refused: getsockopt")));

        assertEquals("Connection refused: getsockopt", DatabaseManager.rootCauseMessage(failure));
    }

    @Test
    void aCauseWithoutAMessageFallsBackToTheLastOneThatHadOne() {
        Exception failure = new RuntimeException("Access denied for user 'uds'.", new IllegalStateException());

        assertEquals("Access denied for user 'uds'", DatabaseManager.rootCauseMessage(failure));
    }

    @Test
    void aFailureWithNoMessageAtAllIsNamedByItsType() {
        assertEquals("IllegalStateException", DatabaseManager.rootCauseMessage(new IllegalStateException()));
    }

    @Test
    void everyDatabaseTypePointsAtItsOwnSettings() {
        assertTrue(DatabaseManager.failureHint(DatabaseManager.DatabaseType.MYSQL).contains("DATABASE.MYSQL"));
        assertTrue(DatabaseManager.failureHint(DatabaseManager.DatabaseType.MONGODB).contains("DATABASE.MONGODB.URI"));
        assertTrue(DatabaseManager.failureHint(DatabaseManager.DatabaseType.SQLITE).contains("DATABASE.SQLITE.FILE"));
    }
}
