package com.bx.ultimateDonutSmp2.managers;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Found while playing on a two server network: #361 to #367. */
class NetworkPlaytestFixesTest {

    private static final Path MAIN = Path.of("src/main/java/com/bx/ultimateDonutSmp2");
    private static final Path RESOURCES = Path.of("src/main/resources");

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
    void anOrderElsewhereOnlyRefreshesTheOrderList() throws IOException {
        String handler = body(read("managers/OrdersManager.java"), "private void handleNetworkEvent(");
        assertTrue(handler.contains("instanceof OrdersBrowseMenu"));
        assertFalse(handler.contains("startsWith(\"Orders\")"), "that matched the delivery menu too");
    }

    @Test
    void deliveryMessagesLeaveTheCurrencySymbolToTheAmount() throws IOException {
        try (Stream<Path> files = Files.list(RESOURCES.resolve("languages"))) {
            List<Path> languages = files.filter(file -> file.toString().endsWith(".yml")).toList();
            assertEquals(8, languages.size());
            for (Path language : languages) {
                assertFalse(Files.readString(language).contains("${payout}"), language + " prints $$");
            }
        }
    }

    @Test
    void quittingDoesNotForgetTeamChatForTheNextServer() throws IOException {
        assertTrue(body(read("listeners/PlayerJoinQuitListener.java"), "public void onQuit(").contains("dropTeamChatOnQuit("));
        assertFalse(body(read("managers/TeamManager.java"), "public void dropTeamChatOnQuit(").contains("rememberTeamChat("));
        assertTrue(body(read("managers/CrossServerManager.java"), "public void noteArrival(").contains("teamChatKey(uuid)"));
    }

    @Test
    void theAmethystBucketLooksThroughToTheWater() throws IOException {
        String listener = read("amethyst/AmethystToolsListener.java");
        assertTrue(body(listener, "public void onPlayerInteract(").contains("FluidCollisionMode.ALWAYS"));
        String fill = body(listener, "public void onBucketFill(");
        assertTrue(fill.indexOf("event.setCancelled(true)") < fill.indexOf("handleBucket("),
                "a vanilla fill would swap the tool for a water bucket");
    }

    @Test
    void keyAllOnlyNamesCratesThatShip() {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(RESOURCES.resolve("config.yml").toFile());
        YamlConfiguration crates = YamlConfiguration.loadConfiguration(RESOURCES.resolve("crates.yml").toFile());
        for (String key : config.getConfigurationSection("KEY-GIVEAWAY.RANDOM.KEYS").getKeys(false)) {
            assertTrue(crates.isConfigurationSection("CRATES." + key), "no such crate: " + key);
        }
    }

    @Test
    void skinsFromALookupAreAppliedOnThePlayersThread() throws IOException {
        String update = body(read("managers/TablistManager.java"), "public void updateSkinTexture(");
        assertTrue(update.contains("Bukkit.isPrimaryThread()"));
        assertTrue(update.contains("runEntity(player, apply)"));
    }

    @Test
    void joiningPlayersAreRedirectedBeforeTheKick() throws IOException {
        for (long redirect : MaintenanceManager.JOIN_REDIRECT_TICKS) {
            assertTrue(redirect > 0L, "the proxy ignores a request sent during the join");
            assertTrue(MaintenanceManager.JOIN_KICK_TICKS >= redirect + 40L, "leave the last request time to work");
        }
        assertFalse(body(read("listeners/PlayerJoinQuitListener.java"), "public void onJoin(").contains("sendToLobby("));
    }
}
