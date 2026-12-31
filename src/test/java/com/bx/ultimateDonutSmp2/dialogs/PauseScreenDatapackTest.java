package com.bx.ultimateDonutSmp2.dialogs;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import io.papermc.paper.datapack.Datapack;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The generated pack is the only part of the interface Minecraft parses directly rather than
 * Paper building it for us, so its shape is pinned here: a wrong field name would show up as a
 * datapack that silently fails to load on someone's server.
 */
class PauseScreenDatapackTest {

    private static YamlConfiguration dialogConfig;

    @BeforeAll
    static void loadConfig() throws Exception {
        dialogConfig = new YamlConfiguration();
        dialogConfig.load(Path.of("src/main/resources/dialog.yml").toFile());
    }

    @BeforeEach
    void startTheServerAgain() {
        PauseScreenDatapack.restartNeeded = false;
    }

    @Test
    void theTagPointsAtTheGeneratedDialog() {
        String key = PauseScreenDatapack.dialogKey(dialogConfig);
        JsonObject tag = PauseScreenDatapack.tag(key);

        assertFalse(tag.get("replace").getAsBoolean(), "replacing the tag would drop vanilla's own entries");
        JsonArray values = tag.getAsJsonArray("values");
        assertEquals(1, values.size());
        JsonObject entry = values.get(0).getAsJsonObject();
        assertEquals(key, entry.get("id").getAsString());
        assertFalse(entry.get("required").getAsBoolean(),
                "a required tag entry kicks Fabric clients when the dialog itself fails to parse");
    }

    @Test
    void theKeyFallsBackWhenTheConfigIsBroken() {
        YamlConfiguration broken = new YamlConfiguration();

        broken.set("PAUSE-SCREEN.KEY", "no_namespace");
        assertEquals(PauseScreenDatapack.DEFAULT_KEY, PauseScreenDatapack.dialogKey(broken));

        broken.set("PAUSE-SCREEN.KEY", "trailing:");
        assertEquals(PauseScreenDatapack.DEFAULT_KEY, PauseScreenDatapack.dialogKey(broken));

        broken.set("PAUSE-SCREEN.KEY", "Some:Menu");
        assertEquals("some:menu", PauseScreenDatapack.dialogKey(broken),
                "a resource location cannot hold capitals, so they are folded rather than rejected");
    }

    @Test
    void thePackMetaAcceptsAnyPackFormat() {
        JsonObject pack = PauseScreenDatapack
                .packMeta(PauseScreenDatapack.DEFAULT_PACK_FORMAT)
                .getAsJsonObject("pack");

        assertNotNull(pack.get("description"));
        assertNotNull(pack.get("pack_format"), "a loader that ignores supported_formats reads this instead");
        JsonObject supported = pack.getAsJsonObject("supported_formats");
        assertEquals(1, supported.get("min_inclusive").getAsInt());
        assertTrue(supported.get("max_inclusive").getAsInt() > 100);
        assertEquals(1, pack.get("min_format").getAsInt());
        assertTrue(pack.get("max_format").getAsInt() > 100);
    }

    @Test
    void thePackFormatCanBeOverriddenWhenAVersionRefusesTheDefault() {
        JsonObject pack = PauseScreenDatapack.packMeta(123).getAsJsonObject("pack");

        assertEquals(123, pack.get("pack_format").getAsInt());
    }

    @Test
    void theDialogIsAMultiActionGrid() {
        JsonObject dialog = PauseScreenDatapack.dialog(dialogConfig);

        assertEquals("minecraft:multi_action", dialog.get("type").getAsString());
        assertNotNull(dialog.get("title"), "a dialog with no title does not load");
        assertNotNull(dialog.get("external_title"), "external_title is used for the pause screen button label");
        assertEquals("UltimateDonutSmp V2", dialog.getAsJsonObject("external_title").get("text").getAsString());
        assertTrue(dialog.get("columns").getAsInt() >= 1);
        assertTrue(dialog.getAsJsonArray("actions").size() > 0);
    }

    @Test
    void externalTitleUsesConfiguredExternalTitle() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("MAIN-SCREEN.TITLE", "Main Menu");
        config.set("MAIN-SCREEN.EXTERNAL-TITLE", "Server Menu");

        JsonObject dialog = PauseScreenDatapack.dialog(config);
        assertNotNull(dialog.get("external_title"));
        assertEquals("Server Menu", dialog.getAsJsonObject("external_title").get("text").getAsString());
    }

    @Test
    void externalTitleFallsBackToTitleWhenNotSpecified() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("MAIN-SCREEN.TITLE", "Main Menu");

        JsonObject dialog = PauseScreenDatapack.dialog(config);
        assertNotNull(dialog.get("external_title"));
        assertEquals("Main Menu", dialog.getAsJsonObject("external_title").get("text").getAsString());
    }

    @Test
    void everyGeneratedButtonIsACustomClickBackIntoThePlugin() {
        JsonArray actions = PauseScreenDatapack.dialog(dialogConfig).getAsJsonArray("actions");

        for (var element : actions) {
            JsonObject button = element.getAsJsonObject();
            assertNotNull(button.get("label"));
            assertTrue(button.get("width").getAsInt() >= 1);

            JsonObject action = button.getAsJsonObject("action");
            assertEquals(
                    "minecraft:custom",
                    action.get("type").getAsString(),
                    "pause-screen buttons have no inputs, so the static custom click is the datapack codec"
            );
            assertTrue(
                    action.get("id").getAsString().startsWith(DialogActions.NAMESPACE + ':'),
                    "a generated button must route back to this plugin, not somewhere else"
            );
        }
    }

    @Test
    void aCommandButtonCarriesItsPositionSoTheLiveConfigStaysInCharge() {
        List<?> buttons = dialogConfig.getMapList("MAIN-SCREEN.BUTTONS");
        JsonArray actions = PauseScreenDatapack.dialog(dialogConfig).getAsJsonArray("actions");

        boolean sawCommandButton = false;
        for (var element : actions) {
            String id = element.getAsJsonObject().getAsJsonObject("action").get("id").getAsString();
            String value = id.substring(id.indexOf(':') + 1);
            String index = DialogActions.argument(value, DialogActions.MAIN_COMMAND);
            if (index == null) {
                continue;
            }
            sawCommandButton = true;
            int position = Integer.parseInt(index);
            assertTrue(position >= 0 && position < buttons.size(),
                    "index " + position + " is outside the configured button list");
        }
        assertTrue(sawCommandButton, "the shipped main menu has COMMAND buttons, so one must be generated");
    }

    @Test
    void thePackGoesBesideLevelDatRatherThanInsideADimension(@TempDir Path container) throws Exception {
        // The layout that caused the bug: level.dat at the root, the overworld a folder deeper.
        Path level = container.resolve("world");
        Files.createDirectories(level.resolve("dimensions").resolve("minecraft").resolve("overworld"));
        Files.writeString(level.resolve("level.dat"), "");

        Path root = PauseScreenDatapack.packRootIn(container, "world");

        assertEquals(level.resolve("datapacks").resolve(PauseScreenDatapack.PACK_NAME), root);
        assertFalse(root.toString().contains("dimensions"),
                "Minecraft only reads datapacks from the level root, never from a dimension folder");
    }

    @Test
    void aRenamedLevelIsFoundByItsLevelDat(@TempDir Path container) throws Exception {
        Path level = container.resolve("survival");
        Files.createDirectories(level);
        Files.writeString(level.resolve("level.dat"), "");

        Path root = PauseScreenDatapack.packRootIn(container, "world");

        assertEquals(level.resolve("datapacks").resolve(PauseScreenDatapack.PACK_NAME), root,
                "a server.properties the plugin could not read must not send the pack to a dead path");
    }

    @Test
    void withNoLevelAtAllTheConfiguredNameIsKept(@TempDir Path container) {
        Path root = PauseScreenDatapack.packRootIn(container, "world");

        assertEquals(
                container.resolve("world").resolve("datapacks").resolve(PauseScreenDatapack.PACK_NAME),
                root
        );
    }

    @Test
    void theTitleIsSerialisedAsAComponentRatherThanRawText() {
        JsonObject dialog = PauseScreenDatapack.dialog(dialogConfig);

        assertTrue(
                dialog.get("title").isJsonObject() || dialog.get("title").isJsonPrimitive(),
                "the client parses this with the component codec"
        );
    }

    @Test
    void theFirstStartSaysThatTheButtonNeedsARestart(@TempDir Path world) {
        // Paper can switch the pack on while it runs, but the dialog in it only loads on a start.
        AtomicBoolean enabled = new AtomicBoolean(false);
        List<String> log = new ArrayList<>();
        PauseScreenDatapack pack = new PauseScreenDatapack(plugin(log));

        pack.write(dialogConfig, world.resolve("pack"));
        pack.reportStatus(dialogConfig, datapack(enabled));

        assertTrue(enabled.get(), "the pack has to be on, or the next start skips it");
        assertTrue(log.getLast().contains("Restart the server once"), log.toString());
    }

    @Test
    void aStartThatLoadedThePackSaysNothing(@TempDir Path world) {
        List<String> log = new ArrayList<>();
        new PauseScreenDatapack(plugin(log)).write(dialogConfig, world.resolve("pack"));
        startTheServerAgain();
        log.clear();

        PauseScreenDatapack pack = new PauseScreenDatapack(plugin(log));
        pack.write(dialogConfig, world.resolve("pack"));
        pack.reportStatus(dialogConfig, datapack(new AtomicBoolean(true)));

        assertEquals(List.of(), log);
    }

    @Test
    void aNewLabelSaysThatItNeedsARestart(@TempDir Path world) throws Exception {
        List<String> log = new ArrayList<>();
        new PauseScreenDatapack(plugin(log)).write(dialogConfig, world.resolve("pack"));
        startTheServerAgain();
        log.clear();
        YamlConfiguration renamed = YamlConfiguration.loadConfiguration(Path.of("src/main/resources/dialog.yml").toFile());
        renamed.set("MAIN-SCREEN.EXTERNAL-TITLE", "Server Menu");

        PauseScreenDatapack pack = new PauseScreenDatapack(plugin(log));
        pack.write(renamed, world.resolve("pack"));
        pack.reportStatus(renamed, datapack(new AtomicBoolean(true)));

        assertTrue(log.getLast().contains("Restart the server once"), log.toString());
    }

    @Test
    void aServerThatSwitchedTheButtonOffHearsNothingAboutIt() {
        YamlConfiguration off = new YamlConfiguration();
        off.set("PAUSE-SCREEN.ENABLED", false);
        List<String> log = new ArrayList<>();

        new PauseScreenDatapack(plugin(log)).reportStatus(off, null);

        assertEquals(List.of(), log);
    }

    @Test
    void theButtonNeedsBothSwitches(@TempDir Path world) {
        // With ENABLED off every click is ignored, so the button would open a menu that does nothing.
        for (String off : List.of("ENABLED", "PAUSE-SCREEN.ENABLED")) {
            Path root = world.resolve(off);
            PauseScreenDatapack pack = new PauseScreenDatapack(plugin(new ArrayList<>()));
            pack.write(dialogConfig, root);
            assertTrue(Files.isRegularFile(root.resolve("pack.mcmeta")));
            YamlConfiguration switchedOff = new YamlConfiguration();
            switchedOff.set(off, false);

            pack.write(switchedOff, root);

            assertFalse(Files.exists(root), off + ": false has to remove the pack");
        }
    }

    @Test
    void aFileWithoutTheSwitchesKeepsTheButton(@TempDir Path world) {
        Path root = world.resolve("pack");

        new PauseScreenDatapack(plugin(new ArrayList<>())).write(new YamlConfiguration(), root);

        assertTrue(Files.isRegularFile(root.resolve("pack.mcmeta")));
    }

    @Test
    void aNewServerOpensTheMenuWithTheQuickActionsKeyToo(@TempDir Path world) throws Exception {
        new PauseScreenDatapack(plugin(new ArrayList<>())).write(dialogConfig, world);

        String expected = Files.readString(tag(world, "pause_screen_additions"));
        assertTrue(expected.contains(PauseScreenDatapack.dialogKey(dialogConfig)), expected);
        assertEquals(expected, Files.readString(tag(world, "quick_actions")));
    }

    @Test
    void theEscScreenAndTheKeyAreSwitchedOnTheirOwn(@TempDir Path world) {
        PauseScreenDatapack pack = new PauseScreenDatapack(plugin(new ArrayList<>()));
        pack.write(dialogConfig, world);

        pack.write(switches(false, true), world);
        assertFalse(Files.exists(tag(world, "pause_screen_additions")));
        assertTrue(Files.isRegularFile(tag(world, "quick_actions")));

        pack.write(switches(true, false), world);
        assertTrue(Files.isRegularFile(tag(world, "pause_screen_additions")));
        assertFalse(Files.exists(tag(world, "quick_actions")));

        pack.write(switches(false, false), world);
        assertFalse(Files.exists(world), "nothing leads to the menu any more, so the pack has to go");
    }

    @Test
    void theMasterSwitchTakesTheMenuOffTheKey(@TempDir Path world) {
        PauseScreenDatapack pack = new PauseScreenDatapack(plugin(new ArrayList<>()));
        pack.write(dialogConfig, world);
        YamlConfiguration off = switches(true, true);
        off.set("ENABLED", false);

        pack.write(off, world);

        assertFalse(Files.exists(world));
    }

    @Test
    void aFileFromBeforeTheSettingLeavesTheKeyAlone(@TempDir Path world) {
        // The pack is written before an update adds the setting to the file, and it adds it as false.
        new PauseScreenDatapack(plugin(new ArrayList<>())).write(new YamlConfiguration(), world);

        assertTrue(Files.isRegularFile(tag(world, "pause_screen_additions")));
        assertFalse(Files.exists(tag(world, "quick_actions")));
    }

    @Test
    void switchingTheKeyOnOrOffSaysThatItNeedsARestart(@TempDir Path world) {
        List<String> log = new ArrayList<>();
        PauseScreenDatapack pack = new PauseScreenDatapack(plugin(log));
        pack.write(switches(true, false), world);
        startTheServerAgain();

        for (boolean on : List.of(true, false)) {
            log.clear();
            YamlConfiguration config = switches(true, on);
            pack.write(config, world);
            pack.reportStatus(config, datapack(new AtomicBoolean(true)));

            assertTrue(log.getLast().contains("Restart the server once"), log.toString());
            assertEquals(on, log.getLast().contains("the G key"), log.toString());
            startTheServerAgain();
        }
    }

    private static Path tag(Path packRoot, String name) {
        return packRoot.resolve("data/minecraft/tags/dialog").resolve(name + ".json");
    }

    private static YamlConfiguration switches(boolean escScreen, boolean key) {
        YamlConfiguration config = new YamlConfiguration();
        config.set("PAUSE-SCREEN.ENABLED", escScreen);
        config.set("QUICK-ACTIONS.ENABLED", key);
        return config;
    }

    @Test
    void aServerWithoutDialogsLeavesThePackOff() {
        YamlConfiguration off = new YamlConfiguration();
        off.set("ENABLED", false);
        AtomicBoolean enabled = new AtomicBoolean(false);
        List<String> log = new ArrayList<>();

        new PauseScreenDatapack(plugin(log)).reportStatus(off, datapack(enabled));

        assertFalse(enabled.get());
        assertEquals(List.of(), log);
    }

    @Test
    void aPackThatCannotBeSwitchedOffWhileTheServerRunsNeedsARestart() {
        // Folia refuses to switch a datapack off, so players keep the button until the next start.
        YamlConfiguration off = new YamlConfiguration();
        off.set("ENABLED", false);
        List<String> log = new ArrayList<>();

        new PauseScreenDatapack(plugin(log)).reportStatus(off, datapack(new AtomicBoolean(true)));

        assertEquals(1, log.size(), log.toString());
        assertTrue(log.getFirst().contains("Restart the server once"), log.toString());
    }

    private static Plugin plugin(List<String> log) {
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        logger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord record) {
                log.add(record.getMessage());
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        });
        return (Plugin) Proxy.newProxyInstance(Plugin.class.getClassLoader(), new Class<?>[]{Plugin.class},
                (proxy, method, arguments) -> method.getName().equals("getLogger") ? logger : null);
    }

    private static Datapack datapack(AtomicBoolean enabled) {
        return (Datapack) Proxy.newProxyInstance(Datapack.class.getClassLoader(), new Class<?>[]{Datapack.class},
                (proxy, method, arguments) -> switch (method.getName()) {
                    case "isEnabled" -> enabled.get();
                    case "setEnabled" -> {
                        enabled.set((Boolean) arguments[0]);
                        yield null;
                    }
                    default -> null;
                });
    }
}
