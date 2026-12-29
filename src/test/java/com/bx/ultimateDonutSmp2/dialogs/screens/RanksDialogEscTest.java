package com.bx.ultimateDonutSmp2.dialogs.screens;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.dialogs.DialogConfig;
import com.bx.ultimateDonutSmp2.dialogs.DialogFactory;
import com.bx.ultimateDonutSmp2.dialogs.DialogSession;
import com.bx.ultimateDonutSmp2.managers.ConfigManager;
import io.papermc.paper.dialog.Dialog;
import net.kyori.adventure.text.Component;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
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

class RanksDialogEscTest {

    @Test
    void storeLinkUsesButtonInsteadOfExitActionSoEscapeClosesCleanly() throws Exception {
        ReflectionFactory rf = ReflectionFactory.getReflectionFactory();
        UltimateDonutSmp2 plugin = (UltimateDonutSmp2) rf
                .newConstructorForSerialization(UltimateDonutSmp2.class, Object.class.getConstructor())
                .newInstance();
        ConfigManager configManager = new ConfigManager(plugin);
        setField(configManager, "dialog", YamlConfiguration.loadConfiguration(new File("src/main/resources/dialog.yml")));
        setField(plugin, "configManager", configManager);

        RanksDialog dialog = new RanksDialog(plugin, new DialogConfig(plugin), new DialogSession.Store());

        RecordingScreen screen = new RecordingScreen();
        Player player = (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class},
                (proxy, method, args) -> "getName".equals(method.getName()) ? "ZarxND" : null
        );

        dialog.populate(player, screen, List.of(List.of("&bDonut+", "&7Perks")), "https://store.yourserver.net");

        assertEquals(List.of("https://store.yourserver.net"), screen.linkButtons);
        assertTrue(screen.linkExits.isEmpty(), "RanksDialog must not bind store URL to exitAction");
        assertFalse(screen.exitCalled, "RanksDialog must leave exitAction unset so ESC closes cleanly");
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Class<?> current = target.getClass();
        while (current != null) {
            try {
                Field field = current.getDeclaredField(name);
                field.setAccessible(true);
                field.set(target, value);
                return;
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }

    private static final class RecordingScreen extends DialogFactory.Screen {
        final List<String> linkButtons = new ArrayList<>();
        final List<String> linkExits = new ArrayList<>();
        boolean exitCalled;

        @Override public DialogFactory.Screen title(String raw) { return this; }
        @Override public DialogFactory.Screen externalTitle(String raw) { return this; }
        @Override public DialogFactory.Screen columns(int columns) { return this; }
        @Override public DialogFactory.Screen canCloseWithEscape(boolean value) { return this; }
        @Override public DialogFactory.Screen pause(boolean value) { return this; }
        @Override public DialogFactory.Screen afterAction(String raw) { return this; }
        @Override public DialogFactory.Screen text(String raw, int width) { return this; }
        @Override public DialogFactory.Screen text(Component component) { return this; }
        @Override public DialogFactory.Screen item(ItemStack stack) { return this; }
        @Override public DialogFactory.Screen boolInput(String id, String label, boolean initial) { return this; }
        @Override public DialogFactory.Screen textInput(String id, String label, String initial, int maxLength, boolean multiline) { return this; }
        @Override public DialogFactory.Screen input(DialogConfig.InputSpec spec) { return this; }
        @Override public DialogFactory.Screen button(DialogConfig.ButtonSpec spec) { return this; }
        @Override public DialogFactory.Screen button(Component label, Component tooltip, int width, String action) { return this; }
        @Override public DialogFactory.Screen inertButton(String label, String tooltip, int width) { return this; }
        @Override public DialogFactory.Screen linkButton(String label, int width, String url) { linkButtons.add(url); return this; }
        @Override public DialogFactory.Screen linkExit(String label, int width, String url) { linkExits.add(url); return this; }
        @Override public DialogFactory.Screen exit(DialogConfig.ButtonSpec spec) { exitCalled = true; return this; }
        @Override public boolean isEmpty() { return linkButtons.isEmpty(); }
        @Override public Dialog build() { return null; }
        @Override public Dialog buildConfirmation(DialogConfig.ButtonSpec yes, DialogConfig.ButtonSpec no) { return null; }
    }
}
