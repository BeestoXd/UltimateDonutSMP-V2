package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.managers.NetworkRoster.RemotePlayer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Staff commands and friends that work across the network (#376). */
class NetworkStaffCommandsTest {

    private static final UUID MOD = UUID.fromString("00000000-0000-0000-0000-0000000000ad");
    private static final Path MAIN = Path.of("src/main/java/com/bx/ultimateDonutSmp2");

    private static String read(String file) throws IOException {
        return Files.readString(MAIN.resolve(file)).replace("\r\n", "\n");
    }

    @Test
    void theRosterCarriesWhoIsProtected() {
        NetworkRoster roster = new NetworkRoster();
        roster.update("t", NetworkRoster.format("beta", List.of(
                new RemotePlayer(MOD, "Mod", "Mod", false, "beta", true, false))), 1L);
        RemotePlayer mod = roster.byUuid(MOD);
        assertTrue(mod.punishExempt());
        assertFalse(mod.freezeExempt());
        assertFalse(mod.vanished());

        roster.update("t", NetworkRoster.format("beta", List.of(
                new RemotePlayer(MOD, "Mod", "Mod", true, "beta", false, true))), 2L);
        assertTrue(roster.byUuid(MOD).vanished());
        assertTrue(roster.byUuid(MOD).freezeExempt());
        assertFalse(roster.byUuid(MOD).punishExempt());
    }

    @Test
    void exemptionsHoldOnOtherServers() throws IOException {
        String freeze = read("managers/FreezeManager.java");
        String remote = freeze.substring(freeze.indexOf("public FreezeToggleResult freezeRemote("));
        assertTrue(remote.indexOf("target.freezeExempt() && !canAdmin(actor)") < remote.indexOf("saveFreezeState("));

        String punish = read("commands/PunishmentCommand.java");
        String create = punish.substring(punish.indexOf("private boolean handleCreate("), punish.indexOf("private boolean handleRemove("));
        assertTrue(create.indexOf("remoteTarget.punishExempt()") < create.indexOf("createRecord("));
    }

    @Test
    void aKickIsStillActiveWhenTheOtherServerReadsIt() throws IOException {
        // deliverPunishment skips records that no longer apply, and a kick has nothing to expire.
        String crossServer = read("managers/CrossServerManager.java");
        String deliver = crossServer.substring(crossServer.indexOf("private void deliverPunishment("));
        assertTrue(deliver.contains("!punishments.isActive(record)"));
        String manager = read("managers/PunishmentManager.java");
        String state = manager.substring(manager.indexOf("public PunishmentState getState("), manager.indexOf("public boolean isActive("));
        assertFalse(state.contains("KICK"));
    }
}
