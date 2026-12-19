package com.bx.ultimateDonutSmp2.models;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerDataBalanceSyncTest {

    @Test
    void snapshotReportsTheChangeSinceTheLastSync() {
        PlayerData data = synced(100D, 4L);
        data.addMoney(25D);
        data.removeShards(1L);

        PlayerData.BalanceSnapshot snapshot = data.balanceSnapshot();

        assertEquals(125D, snapshot.money(), 0.0001D);
        assertEquals(25D, snapshot.moneyDelta(), 0.0001D);
        assertEquals(-1L, snapshot.shardsDelta());
        assertTrue(snapshot.hasChanges());
    }

    @Test
    void spendingDuringASaveIsKeptOnTopOfTheSavedValue() {
        PlayerData data = synced(100D, 0L);
        data.addMoney(50D);
        PlayerData.BalanceSnapshot snapshot = data.balanceSnapshot();

        // The player buys something while the save is still running.
        data.removeMoney(20D);
        // The database had a 10 payment from another server as well: 100 + 10 + 50.
        data.applySyncedBalances(snapshot, 160D, 0L);

        assertEquals(140D, data.getMoney(), 0.0001D);
        assertEquals(-20D, data.balanceSnapshot().moneyDelta(), 0.0001D, "only the purchase is left to save");
    }

    @Test
    void refreshTakesTheDatabaseValueAndKeepsUnsavedChanges() {
        PlayerData data = synced(100D, 2L);
        data.addShards(3L);

        data.refreshSyncedBalances(400D, 10L);

        assertEquals(400D, data.getMoney(), 0.0001D);
        assertEquals(13L, data.getShards());
        assertEquals(3L, data.balanceSnapshot().shardsDelta());
    }

    @Test
    void nothingChangedMeansNothingToSave() {
        assertFalse(synced(5D, 5L).balanceSnapshot().hasChanges());
    }

    private static PlayerData synced(double money, long shards) {
        PlayerData data = new PlayerData(UUID.randomUUID(), "Tester");
        data.setMoney(money);
        data.setShards(shards);
        data.markBalancesSynced();
        return data;
    }
}
