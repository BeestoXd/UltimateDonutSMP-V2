package com.bx.ultimateDonutSmp2.utils;

import com.bx.ultimateDonutSmp2.managers.LanguageManager;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.OfflinePlayer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.profile.PlayerProfile;
import org.bukkit.profile.PlayerTextures;

import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class ItemUtils {

    public static List<String> cleanLoreList(List<String> rawLore) {
        if (rawLore == null) return null;
        List<String> cleaned = new ArrayList<>(rawLore.size());
        for (String line : rawLore) {
            if (line == null) continue;
            String trimmed = line.trim();
            if (trimmed.startsWith("[") && trimmed.endsWith("]") && !trimmed.contains("\n")) {
                String inner = trimmed.substring(1, trimmed.length() - 1).trim();
                if (inner.isEmpty()) continue;
                if (inner.contains(",")) {
                    for (String part : inner.split(",")) {
                        cleaned.add(part.trim());
                    }
                } else {
                    cleaned.add(inner);
                }
            } else {
                cleaned.add(line);
            }
        }
        return cleaned;
    }

    public static List<String> readLore(ConfigurationSection config, String path, List<String> fallback) {
        if (config == null || path == null) {
            return fallback != null ? new ArrayList<>(fallback) : new ArrayList<>();
        }
        if (config.isList(path)) {
            List<String> list = config.getStringList(path);
            if (!list.isEmpty()) {
                return cleanLoreList(list);
            }
        }
        String single = config.getString(path);
        if (single != null && !single.isBlank()) {
            return cleanLoreList(List.of(single));
        }
        return fallback != null ? new ArrayList<>(fallback) : new ArrayList<>();
    }

    public static ItemStack createItem(Material material, String displayName, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        if (displayName != null && !displayName.isEmpty()) {
            applyDisplayName(meta, displayName);
        } else {
            meta.setDisplayName("");
        }

        boolean hasLore = lore != null && !lore.isEmpty();
        if (hasLore) {
            applyLore(meta, cleanLoreList(lore));
        }
        if (!hasLore && isBlankLabel(displayName)) {
            hideTooltip(meta);
        }

        item.setItemMeta(meta);
        return item;
    }

    /**
     * A name that shows nothing once colour codes are gone ("", " ", "&7 "). Recent servers treat
     * an empty custom name as no name at all, so such an item would otherwise show its vanilla
     * name ("Gray Stained Glass Pane") when hovered (#306).
     */
    static boolean isBlankLabel(String displayName) {
        if (displayName == null) {
            return true;
        }
        String plain = ColorUtils.strip(displayName)
                .replaceAll("(?i)[&\u00A7]#[0-9a-f]{6}", "")
                .replaceAll("(?i)[&\u00A7]x([&\u00A7][0-9a-f]){6}", "")
                .replaceAll("(?i)[&\u00A7][0-9a-fk-or]", "");
        return plain.isBlank();
    }

    /** Hides the whole tooltip of a decoration item; ignored where the API is missing. */
    static void hideTooltip(ItemMeta meta) {
        if (meta == null) {
            return;
        }
        try {
            meta.setHideTooltip(true);
        } catch (Throwable ignored) {
            // older API or a headless test without a server
        }
    }

    public static ItemStack createItem(Material material, String displayName) {
        return createItem(material, displayName, null);
    }

    /**
     * Puts a menu name and lore on a copy of an existing item, leaving everything else about it
     * alone. Used where the icon has to stay the real item but still read as a menu entry.
     */
    public static ItemStack withDisplay(ItemStack item, String displayName, List<String> lore) {
        if (item == null) return null;

        ItemStack copy = item.clone();
        ItemMeta meta = copy.getItemMeta();
        if (meta == null) return copy;

        if (displayName != null && !displayName.isEmpty()) {
            applyDisplayName(meta, displayName);
        }
        if (lore != null && !lore.isEmpty()) {
            applyLore(meta, cleanLoreList(lore));
        }

        copy.setItemMeta(meta);
        return copy;
    }

    /**
     * Adds lore to a copy without replacing the vanilla item name.
     */
    public static ItemStack withLore(ItemStack item, List<String> lore) {
        if (item == null) return null;

        ItemStack copy = item.clone();
        ItemMeta meta = copy.getItemMeta();
        if (meta == null) return copy;

        if (lore != null && !lore.isEmpty()) {
            applyLore(meta, cleanLoreList(lore));
        }

        copy.setItemMeta(meta);
        return copy;
    }

    /**
     * Gives Minecraft's own name of an item this color, where an enchanted one would have it in aqua. The name
     * stays in the language of whoever looks at it. Spigot can't do that and keeps the name as it is.
     */
    public static ItemStack colorVanillaName(ItemStack item, String color) {
        ItemMeta meta = item == null || color == null || color.isBlank() ? null : item.getItemMeta();
        if (meta == null) {
            return item;
        }
        var style = TextShadowTags.deserialize(ColorUtils.colorize(color + "x")).style();
        if (tryApplyAdventureDisplayName(meta, upright(
                net.kyori.adventure.text.Component.translatable(item.getTranslationKey()).style(style)))) {
            item.setItemMeta(meta);
        }
        return item;
    }

    /** Long lines in the tooltip stay in one piece. This comes before the item flags, see {@link PaperTooltips}. */
    public static ItemStack keepLinesWhole(ItemStack item) {
        PaperTooltips.keepLinesWhole(item);
        return item;
    }

    private static void applyDisplayName(ItemMeta meta, String rawDisplayName) {
        String encoded = ColorUtils.colorizePreservingShadows(rawDisplayName, PlayerContext.get());
        if (TextShadowTags.hasShadowTokens(encoded)
                && tryApplyAdventureDisplayName(meta, upright(TextShadowTags.deserialize(encoded)))) {
            return;
        }
        meta.setDisplayName(TextShadowTags.stripTokens(encoded));
    }

    private static void applyLore(ItemMeta meta, List<String> rawLore) {
        List<String> encoded = new ArrayList<>(rawLore.size());
        boolean anyRich = false;
        for (String line : rawLore) {
            // Translated first, because the language files know the line with the tag in it.
            String text = ShardIcon.isIn(line)
                    ? SidebarObjectTags.encodeShard(LanguageManager.translateColoredText(line))
                    : line;
            String colored = SidebarObjectTags.shownTo(Viewer.current(),
                    ColorUtils.colorizePreservingShadows(text, PlayerContext.get()));
            if (SidebarObjectTags.hasRichTags(colored)) {
                anyRich = true;
            }
            encoded.add(colored);
        }
        encoded = splitEncodedLoreLines(encoded);
        if (anyRich && tryApplyAdventureLore(meta, encoded)) {
            return;
        }
        List<String> legacy = new ArrayList<>(encoded.size());
        for (String line : encoded) {
            legacy.add(SidebarObjectTags.strip(line));
        }
        meta.setLore(legacy);
    }

    /**
     * Splits any lore entry containing newline characters into separate tooltip lines so multi-line
     * strings from language files render properly instead of showing missing-glyph boxes.
     */
    static List<String> splitEncodedLoreLines(List<String> encodedLines) {
        if (encodedLines == null || encodedLines.isEmpty()) {
            return List.of();
        }
        List<String> split = new ArrayList<>(encodedLines.size());
        for (String line : encodedLines) {
            if (line == null) {
                continue;
            }
            if (line.indexOf('\n') < 0 && line.indexOf('\r') < 0) {
                split.add(line);
                continue;
            }
            String normalized = line.replace("\r\n", "\n").replace('\r', '\n');
            String[] parts = normalized.split("\n", -1);
            String inheritedColors = "";
            for (int i = 0; i < parts.length; i++) {
                String part = parts[i];
                if (i > 0 && !part.isEmpty() && !inheritedColors.isEmpty() && !startsWithColorOrReset(part)) {
                    part = inheritedColors + part;
                }
                split.add(part);
                String lastColors = org.bukkit.ChatColor.getLastColors(part);
                if (!lastColors.isEmpty()) {
                    inheritedColors = lastColors;
                }
            }
        }
        return split;
    }

    private static boolean startsWithColorOrReset(String line) {
        int index = 0;
        int len = line.length();
        while (index < len && line.charAt(index) == TextShadowTags.OPEN) {
            int close = line.indexOf(TextShadowTags.CLOSE, index + 1);
            if (close < 0) {
                break;
            }
            index = close + 1;
        }
        if (index + 1 >= len || line.charAt(index) != '\u00A7') {
            return false;
        }
        char code = Character.toLowerCase(line.charAt(index + 1));
        return (code >= '0' && code <= '9') || (code >= 'a' && code <= 'f') || code == 'r' || code == 'x';
    }

    private static boolean tryApplyAdventureDisplayName(ItemMeta meta, net.kyori.adventure.text.Component name) {
        try {
            java.lang.reflect.Method method = meta.getClass().getMethod(
                    "displayName", net.kyori.adventure.text.Component.class);
            method.invoke(meta, name);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean tryApplyAdventureLore(ItemMeta meta, List<String> encodedLines) {
        try {
            java.lang.reflect.Method method = meta.getClass().getMethod("lore", List.class);
            List<net.kyori.adventure.text.Component> components = new ArrayList<>(encodedLines.size());
            for (String line : encodedLines) {
                components.add(upright(SidebarObjectTags.toComponent(line)));
            }
            method.invoke(meta, components);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static net.kyori.adventure.text.Component upright(net.kyori.adventure.text.Component component) {
        return component.decorationIfAbsent(
                net.kyori.adventure.text.format.TextDecoration.ITALIC,
                net.kyori.adventure.text.format.TextDecoration.State.FALSE
        );
    }

    public static ItemStack hideMenuNoise(ItemStack item, boolean hideAdditionalTooltip) {
        if (item == null) {
            return null;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        if (hideAdditionalTooltip) {
            hideAdditionalTooltip(meta);
        }
        item.setItemMeta(meta);
        return item;
    }

    public static ItemStack hideEnchantments(ItemStack item) {
        if (item == null) {
            return null;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        item.setItemMeta(meta);
        return item;
    }

    public static ItemStack applyConfiguredPotion(ItemStack item, ConfigurationSection section) {
        if (item == null || section == null || !(item.getItemMeta() instanceof PotionMeta meta)) {
            return item;
        }

        List<String> effects = section.getStringList("POTION-EFFECTS");
        for (String entry : effects) {
            PotionEffect effect = parsePotionEffect(entry);
            if (effect != null) {
                meta.addCustomEffect(effect, true);
            }
        }

        Color color = parseHexColor(section.getString("POTION-COLOR"));
        if (color != null) {
            meta.setColor(color);
        }
        if (section.getBoolean("HIDE-EFFECTS", false)) {
            hideAdditionalTooltip(meta);
        }

        item.setItemMeta(meta);
        return item;
    }

    /** Leaves out what Minecraft writes below the name by itself, like the effects of a potion. */
    public static void hideAdditionalTooltip(ItemMeta meta) {
        try {
            meta.addItemFlags(ItemFlag.valueOf("HIDE_ADDITIONAL_TOOLTIP"));
        } catch (IllegalArgumentException ignored) {
            // not in this version of the API
        }
    }

    public static PotionEffect parsePotionEffect(String entry) {
        if (entry == null || entry.isBlank()) {
            return null;
        }
        String[] parts = entry.split(":");
        if (parts.length < 3) {
            return null;
        }
        PotionEffectType type = potionEffectType(parts[0].trim());
        if (type == null) {
            return null;
        }
        try {
            int amplifier = Integer.parseInt(parts[1].trim());
            int durationTicks = Integer.parseInt(parts[2].trim());
            return new PotionEffect(type, durationTicks, amplifier, true, true, true);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static PotionEffectType potionEffectType(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        NamespacedKey key = NamespacedKey.minecraft(name.toLowerCase(java.util.Locale.ROOT).replace(' ', '_'));
        PotionEffectType type = Registry.EFFECT.get(key);
        if (type != null) {
            return type;
        }
        return PotionEffectType.getByName(name);
    }

    public static Color parseHexColor(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String hex = raw.trim();
        if (hex.startsWith("#") || hex.startsWith("&")) {
            hex = hex.substring(1);
        }
        if (hex.length() != 6) {
            return null;
        }
        try {
            return Color.fromRGB(Integer.parseInt(hex, 16));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    public static ItemStack createPlayerHead(OfflinePlayer player, String displayName, List<String> lore) {
        return createPlayerHead(player, null, displayName, lore);
    }

    public static Material resolveMobHeadMaterial(String mobTypeKey) {
        if (mobTypeKey == null || mobTypeKey.isBlank()) {
            return Material.SKELETON_SKULL;
        }
        String key = mobTypeKey.trim().toUpperCase(Locale.ROOT);
        return switch (key) {
            // Skeleton variants
            case "SKELETON", "STRAY", "BOGGED", "SKELETON_HORSE" -> Material.SKELETON_SKULL;

            // Wither & Nether dark boss/monsters
            case "WITHER_SKELETON", "WITHER", "BLAZE", "WARDEN" -> Material.WITHER_SKELETON_SKULL;

            // Zombie variants & Humanoid monsters
            case "ZOMBIE", "HUSK", "DROWNED", "ZOMBIE_VILLAGER", "ZOMBIE_HORSE", "GIANT" -> Material.ZOMBIE_HEAD;

            // Creeper & explosive / slime / arthropod mobs
            case "CREEPER", "SLIME", "MAGMA_CUBE", "SPIDER", "CAVE_SPIDER", "BEE", "SILVERFISH" -> Material.CREEPER_HEAD;

            // Piglin variants & Pig / Swine / Animal mobs
            case "PIGLIN", "PIGLIN_BRUTE", "ZOMBIFIED_PIGLIN", "PIG", "HOGLIN", "ZOGLIN", "STRIDER" -> Material.PIGLIN_HEAD;

            // Dragon & Ender / Flying / Boss mobs
            case "DRAGON", "ENDER_DRAGON", "ENDERMAN", "ENDERMITE", "SHULKER", "PHANTOM", "GHAST", "BREEZE" -> Material.DRAGON_HEAD;

            // Villagers & Illagers
            case "VILLAGER", "WANDERING_TRADER", "WITCH", "PILLAGER", "VINDICATOR", "EVOKER", "ILLUSIONER", "RAVAGER", "IRON_GOLEM" -> Material.ZOMBIE_HEAD;

            // Common Animals / Peaceful Mobs
            case "COW", "MOOSHROOM", "MUSHROOM_COW", "HORSE", "DONKEY", "MULE", "LLAMA", "TRADER_LLAMA", "CAMEL", "PANDA", "POLAR_BEAR" -> Material.ZOMBIE_HEAD;
            case "SHEEP", "CHICKEN", "RABBIT", "WOLF", "FOX", "CAT", "OCELOT", "PARROT", "ARMADILLO", "SNOW_GOLEM", "SNOWMAN" -> Material.SKELETON_SKULL;
            case "SQUID", "GLOW_SQUID", "DOLPHIN", "TURTLE", "AXOLOTL", "COD", "SALMON", "PUFFERFISH", "TROPICAL_FISH", "TADPOLE", "FROG", "ALLAY", "BAT", "VEX" -> Material.ZOMBIE_HEAD;
            case "GUARDIAN", "ELDER_GUARDIAN", "SNIFFER" -> Material.DRAGON_HEAD;

            // Fallback for any other monster or mob:
            default -> {
                if (key.contains("WITHER")) yield Material.WITHER_SKELETON_SKULL;
                if (key.contains("SKELETON") || key.contains("BONE")) yield Material.SKELETON_SKULL;
                if (key.contains("CREEPER") || key.contains("SPIDER") || key.contains("SLIME")) yield Material.CREEPER_HEAD;
                if (key.contains("PIG") || key.contains("HOG")) yield Material.PIGLIN_HEAD;
                if (key.contains("DRAGON") || key.contains("ENDER")) yield Material.DRAGON_HEAD;
                yield Material.ZOMBIE_HEAD;
            }
        };
    }

    public static Material resolveExactVanillaMobHead(String mobTypeKey) {
        if (mobTypeKey == null || mobTypeKey.isBlank()) {
            return null;
        }
        String key = mobTypeKey.trim().toUpperCase(Locale.ROOT);
        return switch (key) {
            case "SKELETON", "STRAY", "BOGGED", "SKELETON_HORSE" -> Material.SKELETON_SKULL;
            case "WITHER_SKELETON" -> Material.WITHER_SKELETON_SKULL;
            case "ZOMBIE", "HUSK", "DROWNED", "ZOMBIE_VILLAGER", "ZOMBIE_HORSE", "GIANT" -> Material.ZOMBIE_HEAD;
            case "CREEPER" -> Material.CREEPER_HEAD;
            case "PIGLIN", "PIGLIN_BRUTE", "ZOMBIFIED_PIGLIN" -> Material.PIGLIN_HEAD;
            case "DRAGON", "ENDER_DRAGON" -> Material.DRAGON_HEAD;
            default -> null;
        };
    }

    public static ItemStack createMobHead(String mobTypeKey, String displayName, List<String> lore) {
        return createMobHead(mobTypeKey, null, displayName, lore);
    }

    public static ItemStack createMobHead(String mobTypeKey, String textureValue, String displayName, List<String> lore) {
        Material vanillaHead = resolveExactVanillaMobHead(mobTypeKey);
        if (vanillaHead != null) {
            return createItem(vanillaHead, displayName, lore);
        }

        if (textureValue != null && !textureValue.isBlank()) {
            return createHeadFromSkinUrl(textureValue, displayName, lore);
        }

        String skinUrl = getMobSkinUrl(mobTypeKey);
        if (skinUrl != null && !skinUrl.isBlank()) {
            return createHeadFromSkinUrl(skinUrl, displayName, lore);
        }

        Material fallbackMat = resolveMobHeadMaterial(mobTypeKey);
        if (fallbackMat == Material.PLAYER_HEAD) {
            fallbackMat = Material.SKELETON_SKULL;
        }
        return createItem(fallbackMat, displayName, lore);
    }

    public static ItemStack createHeadFromSkinUrl(String skinUrlOrBase64, String displayName, List<String> lore) {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        ItemMeta rawMeta = item.getItemMeta();
        if (!(rawMeta instanceof SkullMeta meta)) {
            return createItem(Material.PLAYER_HEAD, displayName, lore);
        }

        applyTextureToSkullMeta(meta, skinUrlOrBase64);

        if (displayName != null && !displayName.isEmpty()) {
            meta.setDisplayName(ColorUtils.colorize(displayName));
        } else {
            meta.setDisplayName("");
        }

        if (lore != null && !lore.isEmpty()) {
            meta.setLore(ColorUtils.colorizeList(lore));
        }

        item.setItemMeta(meta);
        return item;
    }

    public static boolean applyTextureToSkullMeta(SkullMeta meta, String textureOrUrl) {
        if (meta == null || textureOrUrl == null || textureOrUrl.isBlank()) {
            return false;
        }

        String base64;
        String rawUrl = null;
        String trimmed = textureOrUrl.trim();
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            rawUrl = trimmed.startsWith("http://") ? "https://" + trimmed.substring(7) : trimmed;
            String json = "{\"textures\":{\"SKIN\":{\"url\":\"" + rawUrl + "\"}}}";
            base64 = Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
        } else {
            base64 = trimmed;
            try {
                byte[] decoded = Base64.getDecoder().decode(base64);
                String jsonStr = new String(decoded, StandardCharsets.UTF_8);
                if (jsonStr.contains("http://textures.minecraft.net/")) {
                    jsonStr = jsonStr.replace("http://textures.minecraft.net/", "https://textures.minecraft.net/");
                    base64 = Base64.getEncoder().encodeToString(jsonStr.getBytes(StandardCharsets.UTF_8));
                }
                JsonObject root = JsonParser.parseString(jsonStr).getAsJsonObject();
                JsonObject textures = root.getAsJsonObject("textures");
                JsonObject skin = textures == null ? null : textures.getAsJsonObject("SKIN");
                if (skin != null && skin.has("url")) {
                    rawUrl = skin.get("url").getAsString();
                    if (rawUrl.startsWith("http://")) {
                        rawUrl = "https://" + rawUrl.substring(7);
                    }
                }
            } catch (Throwable ignored) {}
        }

        UUID profileId = UUID.nameUUIDFromBytes(base64.getBytes(StandardCharsets.UTF_8));

        // 1. Try Direct Mojang Authlib GameProfile Reflection (Used by all skull plugins)
        try {
            Class<?> gameProfileClass = Class.forName("com.mojang.authlib.GameProfile");
            Class<?> propertyClass = Class.forName("com.mojang.authlib.properties.Property");
            Object gameProfile = gameProfileClass.getConstructor(UUID.class, String.class).newInstance(profileId, "MobHead");
            
            Object property;
            try {
                property = propertyClass.getConstructor(String.class, String.class).newInstance("textures", base64);
            } catch (Throwable t) {
                property = propertyClass.getConstructor(String.class, String.class, String.class).newInstance("textures", base64, null);
            }

            Object propertiesMap = gameProfileClass.getMethod("getProperties").invoke(gameProfile);
            try {
                Class<?> multimapClass = Class.forName("com.google.common.collect.Multimap");
                java.lang.reflect.Method putMethod = multimapClass.getMethod("put", Object.class, Object.class);
                putMethod.invoke(propertiesMap, "textures", property);
            } catch (Throwable t) {
                for (java.lang.reflect.Method m : propertiesMap.getClass().getMethods()) {
                    if (m.getName().equals("put") && m.getParameterCount() == 2) {
                        m.setAccessible(true);
                        m.invoke(propertiesMap, "textures", property);
                        break;
                    }
                }
            }

            java.lang.reflect.Field profileField = meta.getClass().getDeclaredField("profile");
            profileField.setAccessible(true);
            profileField.set(meta, gameProfile);
            return true;
        } catch (Throwable ignored1) {}

        // 2. Try Modern Paper PlayerProfile API
        try {
            PlayerProfile profile = Bukkit.createPlayerProfile(profileId, "MobHead");
            if (rawUrl != null) {
                try {
                    PlayerTextures textures = profile.getTextures();
                    textures.setSkin(java.net.URI.create(rawUrl).toURL());
                    profile.setTextures(textures);
                } catch (Throwable ignored) {}
            }

            try {
                Class<?> profilePropClass = Class.forName("com.destroystokyo.paper.profile.ProfileProperty");
                Object prop = profilePropClass.getConstructor(String.class, String.class).newInstance("textures", base64);
                profile.getClass().getMethod("setProperty", profilePropClass).invoke(profile, prop);
            } catch (Throwable ignored) {}

            try {
                java.lang.reflect.Method setPlayerProfileMethod = meta.getClass().getMethod("setPlayerProfile", PlayerProfile.class);
                setPlayerProfileMethod.invoke(meta, profile);
                return true;
            } catch (Throwable ignored) {
                meta.setOwnerProfile(profile);
                return true;
            }
        } catch (Throwable ignored2) {}

        return false;
    }

    public static String getMobSkinUrl(String mobTypeKey) {
        if (mobTypeKey == null) return null;
        String key = mobTypeKey.trim().toUpperCase(java.util.Locale.US);
        return switch (key) {
            case "COW" -> "https://textures.minecraft.net/texture/61527b63294bebcb2a21d2b0e4f3da50c2c65d6c5354185881e675c123c331c5";
            case "IRON_GOLEM" -> "https://textures.minecraft.net/texture/e13f34227283796bc017244cb46557d64bd562fa9dab0e12af5d23ad699cf697";
            case "PIG" -> "https://textures.minecraft.net/texture/d875eb45aca34a4d24c3dc1395fc020ccf37f825a17b054a22fd24b189c24c";
            case "SPIDER" -> "https://textures.minecraft.net/texture/cd541541daaff50896cd258bdbdd4cf80c3ba816735726078bfe393927e57f1";
            case "BLAZE" -> "https://textures.minecraft.net/texture/b78ef2e4cf2c41a2d14bfde9caff10219f5b1bf5b35a49eb51c6467882cb5f0";
            default -> null;
        };
    }

    public static ItemStack createPlayerHead(
            OfflinePlayer player,
            String textureValue,
            String displayName,
            List<String> lore
    ) {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        ItemMeta rawMeta = item.getItemMeta();
        if (!(rawMeta instanceof SkullMeta meta)) {
            return createItem(Material.PLAYER_HEAD, displayName, lore);
        }

        if (textureValue != null && !textureValue.isBlank()) {
            applyTextureToSkullMeta(meta, textureValue);
        } else if (player != null) {
            meta.setOwningPlayer(player);
        }
        if (displayName != null && !displayName.isEmpty()) {
            meta.setDisplayName(ColorUtils.colorize(displayName));
        } else {
            meta.setDisplayName("");
        }

        if (lore != null && !lore.isEmpty()) {
            meta.setLore(ColorUtils.colorizeList(lore));
        }

        item.setItemMeta(meta);
        return item;
    }

    private static boolean applyTextureProfile(SkullMeta meta, OfflinePlayer fallback, String textureValue) {
        TextureProfileData data = decodeTextureProfile(textureValue);
        if (data == null) {
            return false;
        }

        try {
            UUID profileId = data.profileId() != null
                    ? data.profileId()
                    : UUID.nameUUIDFromBytes(("uds-head:" + textureValue).getBytes(StandardCharsets.UTF_8));
            String profileName = data.profileName();
            if (profileName == null || profileName.isBlank() || profileName.length() > 16) {
                profileName = fallback == null ? null : fallback.getName();
            }

            PlayerProfile profile = Bukkit.createPlayerProfile(profileId, profileName);
            PlayerTextures textures = profile.getTextures();
            textures.setSkin(data.skinUrl());
            profile.setTextures(textures);
            meta.setOwnerProfile(profile);
            return true;
        } catch (RuntimeException | LinkageError ignored) {
            return false;
        }
    }

    private static TextureProfileData decodeTextureProfile(String textureValue) {
        if (textureValue == null || textureValue.isBlank()) {
            return null;
        }

        try {
            byte[] decoded;
            try {
                decoded = Base64.getDecoder().decode(textureValue);
            } catch (IllegalArgumentException ignored) {
                decoded = Base64.getUrlDecoder().decode(textureValue);
            }
            JsonObject root = JsonParser.parseString(new String(decoded, StandardCharsets.UTF_8))
                    .getAsJsonObject();
            JsonObject textures = root.getAsJsonObject("textures");
            JsonObject skin = textures == null ? null : textures.getAsJsonObject("SKIN");
            if (skin == null || !skin.has("url")) {
                return null;
            }

            URL skinUrl = URI.create(skin.get("url").getAsString()).toURL();
            UUID profileId = parseProfileUuid(root.has("profileId") ? root.get("profileId").getAsString() : null);
            String profileName = root.has("profileName") ? root.get("profileName").getAsString() : null;
            return new TextureProfileData(profileId, profileName, skinUrl);
        } catch (Exception | LinkageError ignored) {
            return null;
        }
    }

    private static UUID parseProfileUuid(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String compact = value.replace("-", "");
        if (compact.length() != 32) {
            return null;
        }
        try {
            return UUID.fromString(compact.substring(0, 8)
                    + "-" + compact.substring(8, 12)
                    + "-" + compact.substring(12, 16)
                    + "-" + compact.substring(16, 20)
                    + "-" + compact.substring(20));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private record TextureProfileData(UUID profileId, String profileName, URL skinUrl) {
    }

    public static boolean isAir(Material material) {
        return material == null || material == Material.AIR || material == Material.CAVE_AIR || material == Material.VOID_AIR;
    }

    public static ItemStack createPlaceholder(Material material) {
        if (isAir(material)) {
            return new ItemStack(Material.AIR);
        }
        ItemStack item = new ItemStack(material);
        try {
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setDisplayName("");
                hideTooltip(meta);
                item.setItemMeta(meta);
            }
        } catch (Throwable ignored) {
            // Headless unit tests without Bukkit.server
        }
        return item;
    }

    public static ItemStack createGlassPane() {
        return createPlaceholder(Material.GRAY_STAINED_GLASS_PANE);
    }

    public static ItemStack createGlassPane(Material material) {
        return createPlaceholder(material);
    }

    public static ItemStack fillWith(Material material, int size) {
        return createPlaceholder(material);
    }

    public static Material parseMaterial(String name) {
        return parseMaterial(name, Material.STONE);
    }

    public static Material parseMaterial(String name, Material fallback) {
        if (name == null || name.isEmpty()) return fallback;
        try {
            return Material.valueOf(name.toUpperCase(Locale.ROOT).trim());
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    public static ItemStack addEnchantments(ItemStack item, List<String> enchantmentStrings) {
        if (item == null || enchantmentStrings == null || enchantmentStrings.isEmpty()) return item;
        ItemMeta meta = item.getItemMeta();
        if (meta instanceof EnchantmentStorageMeta storageMeta) {
            for (String entry : enchantmentStrings) {
                if (entry == null) continue;
                String[] parts = entry.split(":");
                if (parts.length < 2) continue;
                String name = parts[0].trim().toLowerCase(Locale.ROOT);
                int level;
                try {
                    level = Integer.parseInt(parts[1].trim());
                } catch (NumberFormatException e) {
                    continue;
                }
                Enchantment ench = Registry.ENCHANTMENT.get(NamespacedKey.minecraft(name));
                if (ench != null) {
                    storageMeta.addStoredEnchant(ench, level, true);
                }
            }
            item.setItemMeta(storageMeta);
            return item;
        }

        for (String entry : enchantmentStrings) {
            if (entry == null) continue;
            String[] parts = entry.split(":");
            if (parts.length < 2) continue;
            String name = parts[0].trim().toLowerCase(Locale.ROOT);
            int level;
            try {
                level = Integer.parseInt(parts[1].trim());
            } catch (NumberFormatException e) {
                continue;
            }
            Enchantment ench = Registry.ENCHANTMENT.get(NamespacedKey.minecraft(name));
            if (ench != null) {
                item.addUnsafeEnchantment(ench, level);
            }
        }
        return item;
    }

    public static ItemStack setGlint(ItemStack item, Boolean glint) {
        if (item == null || item.getType().isAir() || glint == null) return item;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        try {
            meta.setEnchantmentGlintOverride(glint);
            item.setItemMeta(meta);
            return item;
        } catch (NoSuchMethodError | Exception ignored) {
        }

        if (glint) {
            meta.addEnchant(Enchantment.UNBREAKING, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            item.setItemMeta(meta);
        }
        return item;
    }

    public static void fillInventory(org.bukkit.inventory.Inventory inventory, Material material) {
        if (inventory == null || isAir(material)) {
            return;
        }
        ItemStack filler = createPlaceholder(material);
        for (int i = 0; i < inventory.getSize(); i++) {
            if (inventory.getItem(i) == null) {
                inventory.setItem(i, filler);
            }
        }
    }

    public static void fillInventory(org.bukkit.inventory.Inventory inventory) {
        fillInventory(inventory, Material.GRAY_STAINED_GLASS_PANE);
    }
}
