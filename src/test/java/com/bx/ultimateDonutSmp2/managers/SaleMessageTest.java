package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.migration.UpdatedServerDefaults;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import sun.reflect.ReflectionFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** What a sale paid goes to the chat as well as above the hotbar (#565). */
class SaleMessageTest {

    private static final List<String> SHIPPED = shippedLines();

    @Test
    void aNewServerSendsTheAmountToTheChat() throws Exception {
        YamlConfiguration config = config(SHIPPED);

        assertEquals("&a$ &f%price%", config.getString("SETTINGS.SALE-MESSAGE"));
        assertEquals(List.of(ColorUtils.toComponent("&a$ &f250"), "hotbar 250.0"), shownAfterSale(config));
    }

    @Test
    void aServerThatIsUpdatedKeepsItsChatQuiet() throws Exception {
        YamlConfiguration config = config(UpdatedServerDefaults.bundled().applyTo("config.yml", SHIPPED));

        assertEquals("", config.getString("SETTINGS.SALE-CHAT-MESSAGE"));
        assertEquals(List.of("hotbar 250.0"), shownAfterSale(config));

        config.set("SETTINGS.SALE-CHAT-MESSAGE", null);
        assertEquals(List.of("hotbar 250.0"), shownAfterSale(config));
    }

    private static List<String> shownAfterSale(YamlConfiguration config) throws Exception {
        List<String> shown = new ArrayList<>();
        UltimateDonutSmp2 plugin = allocate(UltimateDonutSmp2.class);
        ConfigManager configs = new ConfigManager(plugin);
        setField(ConfigManager.class, configs, "config", config);
        setField(UltimateDonutSmp2.class, plugin, "configManager", configs);
        setField(UltimateDonutSmp2.class, plugin, "currencyManager", allocate(Currency.class));
        Shop shop = allocate(Shop.class);
        shop.shown = shown;
        setField(ShopManager.class, shop, "plugin", plugin);
        Player player = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
                (self, method, args) -> {
                    if (method.getName().equals("sendMessage")) {
                        shown.add((String) args[0]);
                    }
                    return null;
                });

        Method feedback = ShopManager.class.getDeclaredMethod("sendSellFeedback", Player.class, double.class);
        feedback.setAccessible(true);
        feedback.invoke(shop, player, 250D);
        return shown;
    }

    private static List<String> shippedLines() {
        try {
            return Files.readAllLines(Path.of("src/main/resources/config.yml"));
        } catch (java.io.IOException exception) {
            throw new java.io.UncheckedIOException(exception);
        }
    }

    private static YamlConfiguration config(List<String> lines) throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString(String.join("\n", lines));
        return config;
    }

    @SuppressWarnings("unchecked")
    private static <T> T allocate(Class<T> type) throws Exception {
        return (T) ReflectionFactory.getReflectionFactory()
                .newConstructorForSerialization(type, Object.class.getDeclaredConstructor()).newInstance();
    }

    private static void setField(Class<?> owner, Object target, String name, Object value) throws Exception {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    static class Shop extends ShopManager {
        List<String> shown;

        Shop() {
            super(null);
        }

        @Override
        public void showSaleAboveHotbar(Player player, double totalPayout) {
            shown.add("hotbar " + totalPayout);
        }
    }

    static class Currency extends CurrencyManager {
        Currency() {
            super(null);
        }

        @Override
        public String formatCompactAmount(CurrencyType type, double amount) {
            return String.valueOf((int) amount);
        }

        @Override
        public String formatMoney(double amount) {
            return String.valueOf(amount);
        }
    }
}
