package com.bx.ultimateDonutSmp2.dialogs.screens;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.dialogs.DialogConfig;
import com.bx.ultimateDonutSmp2.dialogs.DialogFactory;
import com.bx.ultimateDonutSmp2.dialogs.DialogSession;
import com.bx.ultimateDonutSmp2.managers.ConfigManager;
import com.bx.ultimateDonutSmp2.managers.CurrencyManager;
import io.papermc.paper.dialog.Dialog;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ObjectComponent;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sun.reflect.ReflectionFactory;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The page behind the amethyst shard of the shard shop, as it was on donutsmp.net on 2 January 2027. */
class ShardsDialogTest {

    private static final String STORE = "https://store.yourserver.net";

    private final YamlConfiguration dialogYml =
            YamlConfiguration.loadConfiguration(new File("src/main/resources/dialog.yml"));
    private final RecordingScreen screen = new RecordingScreen();
    private UltimateDonutSmp2 plugin;

    @BeforeEach
    void plugin() throws Exception {
        plugin = (UltimateDonutSmp2) ReflectionFactory.getReflectionFactory()
                .newConstructorForSerialization(UltimateDonutSmp2.class, Object.class.getConstructor())
                .newInstance();
        ConfigManager configManager = new ConfigManager(plugin);
        setField(configManager, "dialog", dialogYml);
        setField(configManager, "config",
                YamlConfiguration.loadConfiguration(new File("src/main/resources/config.yml")));
        setField(plugin, "configManager", configManager);
        setField(plugin, "currencyManager", new CurrencyManager(plugin));
    }

    private void open() {
        Player player = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
                (proxy, method, args) -> "getName".equals(method.getName()) ? "Steve" : null);
        new ShardsDialog(plugin, new DialogConfig(plugin), new DialogSession.Store()).populate(player, screen, STORE);
    }

    @Test
    void itSaysTheSameLineByLine() {
        open();
        assertEquals("Shards", screen.title);
        assertEquals(List.of("&7Get more shards"), screen.texts);
        assertEquals(List.of(" 400", " 2,500", " 5,500  +10% Bonus", " 12,000  +20% Bonus", " 32,000  +28% Bonus",
                " 70,000  +40% Bonus"), screen.packs.stream().map(ShardsDialogTest::plain).toList());
        assertEquals(List.of("Visit the Store|150|" + STORE), screen.linkButtons);
    }

    @Test
    void everyPackIsALinkWithAPictureInFront() {
        open();
        for (Component pack : screen.packs) {
            assertTrue(pack.children().getFirst() instanceof ObjectComponent, pack.toString());
            assertEquals(ClickEvent.openUrl(STORE), pack.clickEvent());
            Component tooltip = (Component) pack.hoverEvent().value();
            assertEquals("Click to buy", plain(tooltip));
            assertEquals(NamedTextColor.GRAY, tooltip.color());
        }
    }

    @Test
    void escapeClosesItInsteadOfOpeningTheStore() {
        open();
        assertFalse(screen.exitCalled, "Minecraft runs the exit action on ESC (#546)");
    }

    @Test
    void aPackCanHaveAPageOfItsOwnAndNonsenseIsSkipped() throws Exception {
        dialogYml.loadFromString("""
                SHARDS-SCREEN:
                  PACK-TOOLTIP: ""
                  PACKS:
                    - AMOUNT: 500
                      URL: store.yourserver.net/package/1
                    - AMOUNT: nothing
                    - BONUS: 5
                    - AMOUNT: 1000
                      BONUS: 0
                """);
        open();
        assertEquals(List.of(" 500", " 1,000"), screen.packs.stream().map(ShardsDialogTest::plain).toList());
        assertEquals(ClickEvent.openUrl(STORE + "/package/1"), screen.packs.get(0).clickEvent());
        assertEquals(ClickEvent.openUrl(STORE), screen.packs.get(1).clickEvent());
        assertEquals(null, screen.packs.get(0).hoverEvent());
    }

    private static String plain(Component component) {
        StringBuilder text = new StringBuilder(component instanceof TextComponent own ? own.content() : "");
        component.children().forEach(child -> text.append(plain(child)));
        return text.toString();
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static final class RecordingScreen extends DialogFactory.Screen {
        String title;
        final List<String> texts = new ArrayList<>();
        final List<Component> packs = new ArrayList<>();
        final List<String> linkButtons = new ArrayList<>();
        boolean exitCalled;

        @Override public DialogFactory.Screen title(String raw) { title = raw; return this; }
        @Override public DialogFactory.Screen externalTitle(String raw) { return this; }
        @Override public DialogFactory.Screen columns(int columns) { return this; }
        @Override public DialogFactory.Screen canCloseWithEscape(boolean value) { return this; }
        @Override public DialogFactory.Screen pause(boolean value) { return this; }
        @Override public DialogFactory.Screen afterAction(String raw) { return this; }
        @Override public DialogFactory.Screen text(String raw, int width) { texts.add(raw); return this; }
        @Override public DialogFactory.Screen text(Component component) { packs.add(component); return this; }
        @Override public DialogFactory.Screen item(ItemStack stack) { return this; }
        @Override public DialogFactory.Screen boolInput(String id, String label, boolean initial) { return this; }
        @Override public DialogFactory.Screen textInput(String id, String label, String initial, int maxLength, boolean multiline) { return this; }
        @Override public DialogFactory.Screen input(DialogConfig.InputSpec spec) { return this; }
        @Override public DialogFactory.Screen button(DialogConfig.ButtonSpec spec) { return this; }
        @Override public DialogFactory.Screen button(Component label, Component tooltip, int width, String action) { return this; }
        @Override public DialogFactory.Screen inertButton(String label, String tooltip, int width) { return this; }
        @Override public DialogFactory.Screen linkButton(String label, int width, String url) { linkButtons.add(label + "|" + width + "|" + url); return this; }
        @Override public DialogFactory.Screen linkExit(String label, int width, String url) { exitCalled = true; return this; }
        @Override public DialogFactory.Screen exit(DialogConfig.ButtonSpec spec) { exitCalled = true; return this; }
        @Override public boolean isEmpty() { return linkButtons.isEmpty(); }
        @Override public Dialog build() { return null; }
        @Override public Dialog buildConfirmation(DialogConfig.ButtonSpec yes, DialogConfig.ButtonSpec no) { return null; }
    }
}
