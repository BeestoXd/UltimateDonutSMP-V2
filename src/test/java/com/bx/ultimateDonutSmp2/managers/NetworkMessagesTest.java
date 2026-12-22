package com.bx.ultimateDonutSmp2.managers;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Private messages between servers (#373), and mutes that cover them (#377). */
class NetworkMessagesTest {

    private static final Path MAIN = Path.of("src/main/java/com/bx/ultimateDonutSmp2");

    private static String read(String file) throws IOException {
        return Files.readString(MAIN.resolve(file)).replace("\r\n", "\n");
    }

    private static String body(String source, String signature) {
        int start = source.indexOf(signature);
        assertTrue(start >= 0, "missing " + signature);
        int depth = 0;
        for (int i = source.indexOf('{', start); i < source.length(); i++) {
            char c = source.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}' && --depth == 0) {
                return source.substring(start, i + 1);
            }
        }
        throw new AssertionError("unbalanced braces after " + signature);
    }

    @Test
    void everyWayToSendAMessageChecksTheMuteFirst() throws IOException {
        String command = read("commands/MessageCommand.java");
        String send = body(command, "public boolean onCommand(");
        assertTrue(send.contains("refuseMuted(sender)"));
        assertTrue(send.lastIndexOf("refuseMuted(sender)") < send.indexOf(".sendPrivateMessage("));
        String reply = body(command, "private boolean handleReply(");
        assertTrue(reply.indexOf("refuseMuted(player)") >= 0
                && reply.indexOf("refuseMuted(player)") < reply.indexOf(".reply(player"));
    }

    @Test
    void mutesCoverMessagesByDefault() {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(Path.of("src/main/resources/config.yml").toFile());
        assertTrue(config.getBoolean("CHAT.MUTE-BLOCKS-PRIVATE-MESSAGES"));
    }

    @Test
    void theReceivingServerAppliesThePlayersOwnRules() throws IOException {
        String messages = read("managers/PrivateMessageManager.java");
        String judge = body(messages, "private RemoteResult judge(");
        for (String rule : new String[] {"isIgnoring(", "isMessageBlocked(", "ThreeChoice.OFF", "ThreeChoice.FRIENDS_FOLLOWED"}) {
            assertTrue(judge.contains(rule), "missing " + rule);
        }
        assertEquals(5, PrivateMessageManager.RemoteResult.values().length, "receiveRemoteResult answers each of them");
    }

    @Test
    void aConversationSurvivesAServerSwitch() throws IOException {
        assertTrue(body(read("managers/CrossServerManager.java"), "public void noteArrival(").contains("replyKey(uuid)"));
        assertTrue(body(read("managers/PrivateMessageManager.java"), "public boolean reply(").contains("sendRemotePrivateMessage("));
    }
}
