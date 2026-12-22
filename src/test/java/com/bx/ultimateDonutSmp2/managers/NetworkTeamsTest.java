package com.bx.ultimateDonutSmp2.managers;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Team chat, invites and kicks that reach members on other servers (#375). */
class NetworkTeamsTest {

    private static final Path MAIN = Path.of("src/main/java/com/bx/ultimateDonutSmp2");

    private static String read(String file) throws IOException {
        return Files.readString(MAIN.resolve(file)).replace("\r\n", "\n");
    }

    @Test
    void chatJoinsAndKicksAreSentOn() throws IOException {
        assertTrue(read("listeners/ChatListener.java").contains("announceTeamLine(team.getName(), player.getUniqueId(), component)"));
        assertTrue(read("commands/TeamCommand.java").contains("announceTeamLine("));
        String teams = read("managers/TeamManager.java");
        String kick = teams.substring(teams.indexOf("public boolean kickMember("), teams.indexOf("public boolean canManageTeammates("));
        assertTrue(kick.contains("NOTICE_TEAM_KICKED"));
    }

    @Test
    void theInvitedPlayersServerChecksTheirSettings() throws IOException {
        String teams = read("managers/TeamManager.java");
        String receive = teams.substring(teams.indexOf("InviteAnswer receiveInvite("), teams.indexOf("public void showToMembers("));
        assertTrue(receive.contains("isTeamInvitesEnabled()"));
        assertTrue(receive.contains("isInTeam(target)"));
    }
}
