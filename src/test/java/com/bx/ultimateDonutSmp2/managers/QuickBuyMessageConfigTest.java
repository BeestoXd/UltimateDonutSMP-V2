package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import sun.reflect.ReflectionFactory;

import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class QuickBuyMessageConfigTest {

    @Test
    void customPurchaseMessageInShopYmlOverridesLanguageDefault() throws Exception {
        Harness h = harness();
        h.shop.set("QUICK-BUY.PURCHASE-MESSAGE", "&eBought {amount} {item} for ${price} ({price_formatted}, {price_nice})");

        String resolved = h.shopManager.resolveQuickBuyPurchaseMessage("Diamond", 16, 2500.0);
        assertEquals("&eBought 16 Diamond for $2,500 (&a$&a2.5K, 2.5K)", resolved);
    }

    @Test
    void blankOrNonePurchaseMessageDisablesChatLine() throws Exception {
        Harness h = harness();
        h.shop.set("QUICK-BUY.PURCHASE-MESSAGE", "");
        assertNull(h.shopManager.resolveQuickBuyPurchaseMessage("Diamond", 1, 100.0));

        h.shop.set("QUICK-BUY.PURCHASE-MESSAGE", "none");
        assertNull(h.shopManager.resolveQuickBuyPurchaseMessage("Diamond", 1, 100.0));

        h.shop.set("QUICK-BUY.PURCHASE-MESSAGE", "disabled");
        assertNull(h.shopManager.resolveQuickBuyPurchaseMessage("Diamond", 1, 100.0));
    }

    @Test
    void unmodifiedShippedDefaultUsesMessagesQuickBuyBought() throws Exception {
        Harness h = harness();
        h.messages.set("QUICK_BUY.BOUGHT", "&bCustom lang bought {amount}x {item} for ${price}");

        String resolved = h.shopManager.resolveQuickBuyPurchaseMessage("Emerald", 8, 400.0);
        assertEquals("&bCustom lang bought 8x Emerald for $400", resolved);
    }

    private static Harness harness() throws Exception {
        UltimateDonutSmp2 plugin = allocate(UltimateDonutSmp2.class);
        ConfigManager configs = new ConfigManager(null);
        YamlConfiguration shop = YamlConfiguration.loadConfiguration(new File("src/main/resources/shop.yml"));
        YamlConfiguration messages = new YamlConfiguration();
        YamlConfiguration mainConfig = YamlConfiguration.loadConfiguration(new File("src/main/resources/config.yml"));
        setField(configs, "shop", shop);
        setField(configs, "messages", messages);
        setField(configs, "config", mainConfig);

        CurrencyManager currency = new CurrencyManager(plugin);
        setField(plugin, "configManager", configs);
        setField(plugin, "currencyManager", currency);

        ShopManager shopManager = allocate(ShopManager.class);
        setField(shopManager, "plugin", plugin);
        return new Harness(shopManager, shop, messages);
    }

    private record Harness(ShopManager shopManager, YamlConfiguration shop, YamlConfiguration messages) {}

    @SuppressWarnings("unchecked")
    private static <T> T allocate(Class<T> type) throws Exception {
        ReflectionFactory rf = ReflectionFactory.getReflectionFactory();
        Constructor<?> objCtor = Object.class.getDeclaredConstructor();
        Constructor<?> ctor = rf.newConstructorForSerialization(type, objCtor);
        return (T) ctor.newInstance();
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Class<?> c = target.getClass();
        while (c != null) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                f.set(target, value);
                return;
            } catch (NoSuchFieldException ignored) {
                c = c.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }
}
