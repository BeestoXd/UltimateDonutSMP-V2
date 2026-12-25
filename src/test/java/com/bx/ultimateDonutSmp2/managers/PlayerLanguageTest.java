package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.utils.Viewer;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/** Every player reads the plugin in the language of their client. */
class PlayerLanguageTest {

    private static final String PATH = "MESSAGES.SOCIAL.DISCORD";

    private final YamlConfiguration english = language("&fJoin us", "Auction");
    private final YamlConfiguration german = language("&fKomm zu uns", "Auktion");
    private final YamlConfiguration russian = language("&fЗаходите", "Аукцион");
    private LanguageManager manager;

    @BeforeEach
    void setUp() throws Exception {
        manager = new LanguageManager(null);
        set("languages", Map.of("en_US", english, "de_DE", german, "ru_RU", russian));
        set("bundledLanguages", Map.of(
                "en_us", language("&fJoin us", "Auction"),
                "de_de", language("&fKomm zu uns", "Auktion"),
                "ru_ru", language("&fЗаходите", "Аукцион")));
        set("perPlayer", true);
    }

    @Test
    void theLanguageOfTheClientIsUsed() {
        assertEquals("&fKomm zu uns", textFor("de_de"));
        assertEquals("&fKomm zu uns", textFor("de_at"), "another region of the language");
        assertEquals("&fЗаходите", textFor("ru_ru"));
        assertEquals("&fJoin us", textFor("ja_jp"), "a language there is no file for");
        assertEquals("&fJoin us", manager.text(PATH), "the console");
    }

    @Test
    void theRegionOfTheActiveLanguageComesFirst() throws Exception {
        set("languages", Map.of("en_US", english, "de_DE", german, "de_AT", language("&fKemmts", "Auktion")));
        assertEquals("de_AT", manager.localeOfClient("de_at"));

        set("activeLocale", "de_AT");
        assertEquals("de_AT", manager.localeOfClient("de_ch"));
        assertEquals("de_DE", manager.localeOfClient("de_de"));
    }

    @Test
    void withoutTheSettingEverybodyGetsTheOneOfTheServer() throws Exception {
        set("perPlayer", false);

        assertEquals("&fJoin us", textFor("de_de"));
    }

    @Test
    void aTextTheOwnerWroteIsShownToEverybodyWhoHasNoOwnTranslationOfIt() {
        english.set(PATH, "&fOur own server");
        russian.set(PATH, "&fНаш сервер");

        assertEquals("&fOur own server", textFor("de_de"));
        assertEquals("&fНаш сервер", textFor("ru_ru"));
        assertEquals("&fOur own server", textFor("en_gb"));
    }

    @Test
    void menusFollowThePlayerAsWell() {
        YamlConfiguration menus = new YamlConfiguration();
        menus.set("AUCTION.TITLE", "Auction");

        assertEquals("Auktion", Viewer.call(player("de_de"), () -> manager.localize("MENUS", menus))
                .getString("AUCTION.TITLE"));
        assertEquals("Auction", manager.localize("MENUS", menus).getString("AUCTION.TITLE"));

        YamlConfiguration own = new YamlConfiguration();
        own.set("AUCTION.TITLE", "My shop");
        assertEquals("My shop", Viewer.call(player("de_de"), () -> manager.localize("MENUS", own))
                .getString("AUCTION.TITLE"));
    }

    @Test
    void aMenuTextTheOwnerWroteInTheLanguageFileIsShownToEverybody() {
        YamlConfiguration menus = new YamlConfiguration();
        menus.set("AUCTION.TITLE", "Auction");
        english.set("MENUS.AUCTION.TITLE", "Market");

        assertEquals("Market", Viewer.call(player("ru_ru"), () -> manager.localize("MENUS", menus))
                .getString("AUCTION.TITLE"));
    }

    @Test
    void aConfigTextWithPlaceholdersIsTranslatedByWhatItSays() throws Exception {
        german.set("BUILTIN.a", "&7Seite {page}");
        YamlConfiguration shipped = new YamlConfiguration();
        shipped.set("BUILTIN.a", "&7Page {page}");
        set("bundledLanguages", Map.of("en_us", shipped));
        YamlConfiguration pvp = new YamlConfiguration();
        pvp.set("LINE", "&7Page {page}");
        pvp.set("LORE", List.of("&7Page {page}", "&7My page {page}"));

        FileConfiguration shown = Viewer.call(player("de_de"), () -> manager.localize("CONFIG.PVP", pvp));

        assertEquals("&7Seite {page}", shown.getString("LINE"));
        assertEquals(List.of("&7Seite {page}", "&7My page {page}"), shown.getStringList("LORE"));
        assertSame(pvp, manager.localize("CONFIG.PVP", pvp), "nothing to translate for the console");
    }

    @Test
    void theEnglishFileFromBeforeAnUpdateDoesNotReplaceWhatTheMenusSay() throws Exception {
        String path = "PREFERENCES-MENU.BUTTONS.PUBLIC_CHAT.DISPLAY-NAME";
        YamlConfiguration shipped = new YamlConfiguration();
        shipped.set("MENUS." + path, "&#6BF18DPublic Chat");
        set("bundledLanguages", Map.of("en_us", shipped));
        english.set("MENUS." + path, "&#6BF18DPublic chat");
        YamlConfiguration menus = new YamlConfiguration();
        menus.set(path, "&#6BF18DPublic Chat");

        assertEquals("&#6BF18DPublic Chat", manager.localize("MENUS", menus).getString(path));

        english.set("MENUS." + path, "&aTalk to everybody");
        manager.clearLocalizedConfigurations();
        assertEquals("&aTalk to everybody", manager.localize("MENUS", menus).getString(path));
    }

    @Test
    void whoeverIsToldSomethingInBetweenGetsTheirOwnLanguage() {
        AtomicReference<String> between = new AtomicReference<>();
        AtomicReference<String> later = new AtomicReference<>();
        Runnable task = Viewer.call(player("de_de"), () -> {
            Viewer.run(player("ru_ru"), () -> between.set(manager.text(PATH)));
            return Viewer.keep(() -> later.set(manager.text(PATH)));
        });

        assertEquals("&fЗаходите", between.get());
        assertNull(Viewer.current());
        task.run();
        assertEquals("&fKomm zu uns", later.get(), "a task goes on for whoever started it");
        assertNull(Viewer.current());
    }

    private String textFor(String clientLocale) {
        return Viewer.call(player(clientLocale), () -> manager.text(PATH));
    }

    private static Player player(String clientLocale) {
        return (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getLocale" -> clientLocale;
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    default -> null;
                });
    }

    private static YamlConfiguration language(String discord, String auction) {
        YamlConfiguration language = new YamlConfiguration();
        language.set(PATH, discord);
        language.set("MENUS.AUCTION.TITLE", auction);
        language.set("MENUS.AUCTION.LORE", List.of());
        return language;
    }

    private void set(String name, Object value) throws Exception {
        Field field = LanguageManager.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(manager, value);
    }
}
