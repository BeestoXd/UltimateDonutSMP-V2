package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.utils.PermissionUtils;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.amethyst.AmethystToolAppearance;
import com.bx.ultimateDonutSmp2.amethyst.AmethystToolType;
import com.bx.ultimateDonutSmp2.models.AuctionListing;
import com.bx.ultimateDonutSmp2.models.EconomyReason;
import com.bx.ultimateDonutSmp2.models.PlayerData;
import com.bx.ultimateDonutSmp2.models.QuickBuyEntry;
import com.bx.ultimateDonutSmp2.models.SellCategory;
import com.bx.ultimateDonutSmp2.models.ShopPreference;
import com.bx.ultimateDonutSmp2.models.WorthResult;
import com.bx.ultimateDonutSmp2.storage.ShopPreferenceRepository;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.ItemContents;
import com.bx.ultimateDonutSmp2.utils.ItemSerializationUtils;
import com.bx.ultimateDonutSmp2.utils.ItemUtils;
import com.bx.ultimateDonutSmp2.utils.NumberUtils;
import com.bx.ultimateDonutSmp2.utils.PlayerSettingUtils;
import com.bx.ultimateDonutSmp2.utils.ShulkerBoxSupport;
import com.bx.ultimateDonutSmp2.utils.SoundUtils;
import com.bx.ultimateDonutSmp2.utils.Viewer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.logging.Level;

public class ShopManager {

    private static final Set<String> CATEGORY_META_KEYS = Set.of(
            "HUB-TITLE",
            "HUB-SIZE",
            "TITLE",
            "SIZE",
            "ORDER",
            "FILLER-MATERIAL",
            "LAYOUT",
            "PAGES",
            "ITEMS-PER-PAGE",
            "FIRST-PAGE-SLOT",
            "PREVIOUS-PAGE-SLOT",
            "PAGE-INFO-SLOT",
            "NEXT-PAGE-SLOT",
            "LAST-PAGE-SLOT",
            "BUTTONS"
    );
    private static final Set<String> MENU_META_KEYS = Set.of(
            "TITLE",
            "SIZE",
            "CURRENCY",
            "FILLER-MATERIAL",
            "LAYOUT",
            "PAGES",
            "RETURN-BUTTON",
            "RETURN-BUTTON-SLOT",
            "FIRST-PAGE-SLOT",
            "PREVIOUS-PAGE-SLOT",
            "PAGE-INFO-SLOT",
            "NEXT-PAGE-SLOT",
            "LAST-PAGE-SLOT",
            "ITEMS-PER-PAGE",
            "ITEMS",
            "BUTTONS"
    );
    private static final Set<Material> FISH_CATEGORY_OVERRIDES = EnumSet.of(
            Material.COD,
            Material.COOKED_COD,
            Material.SALMON,
            Material.COOKED_SALMON,
            Material.TROPICAL_FISH,
            Material.PUFFERFISH,
            Material.COD_BUCKET,
            Material.SALMON_BUCKET,
            Material.TROPICAL_FISH_BUCKET,
            Material.PUFFERFISH_BUCKET,
            Material.AXOLOTL_BUCKET,
            Material.TADPOLE_BUCKET,
            Material.FISHING_ROD,
            Material.NAME_TAG,
            Material.NAUTILUS_SHELL,
            Material.LILY_PAD,
            Material.HEART_OF_THE_SEA
    );
    private static final Set<Material> POTION_CATEGORY_OVERRIDES = EnumSet.of(
            Material.POTION,
            Material.SPLASH_POTION,
            Material.LINGERING_POTION,
            Material.TIPPED_ARROW,
            Material.BREWING_STAND,
            Material.BLAZE_POWDER,
            Material.BLAZE_ROD,
            Material.FERMENTED_SPIDER_EYE,
            Material.GLASS_BOTTLE,
            Material.GLISTERING_MELON_SLICE,
            Material.GHAST_TEAR,
            Material.MAGMA_CREAM,
            Material.RABBIT_FOOT,
            Material.SPIDER_EYE,
            Material.SUGAR,
            Material.GOLDEN_CARROT,
            Material.PHANTOM_MEMBRANE
    );
    private static final int MAX_MULTIPLIER_BAR_SEGMENTS = 10;

    public enum Currency { MONEY, SHARD }

    public enum PurchaseFailureReason {
        INVALID_ITEM,
        INVALID_QUANTITY,
        NO_PLAYER_DATA,
        NO_PERMISSION,
        NO_MONEY,
        NO_SHARDS,
        INVENTORY_FULL,
        REWARD_FAILED
    }

    public record ShopCategory(
            String key,
            String menuSection,
            Material material,
            String displayName,
            List<String> lore,
            int slot,
            int page,
            List<String> commands
    ) {
        public ShopCategory {
            lore = lore == null ? List.of() : List.copyOf(lore);
            commands = commands == null ? List.of() : List.copyOf(commands);
            page = Math.max(0, page);
        }

        public ShopCategory(
                String key,
                String menuSection,
                Material material,
                String displayName,
                List<String> lore,
                int slot
        ) {
            this(key, menuSection, material, displayName, lore, slot, 0, List.of());
        }

        public boolean hasCommands() {
            return !commands.isEmpty();
        }
    }

    public record ShopEditResult(boolean success, String message) {}

    public record ParsedShopCommand(boolean runAsPlayer, String command) {}

    public record ShopRestriction(
            int minQuantity,
            int maxQuantity,
            int defaultQuantity,
            boolean hideQuantityButtons
    ) {
        public ShopRestriction {
            minQuantity = Math.max(1, minQuantity);
            maxQuantity = Math.max(minQuantity, maxQuantity);
            defaultQuantity = Math.max(minQuantity, Math.min(maxQuantity, defaultQuantity));
        }

        public int clamp(int value) {
            return Math.max(minQuantity, Math.min(maxQuantity, value));
        }

        public boolean adjustable() {
            return !hideQuantityButtons && maxQuantity > minQuantity;
        }
    }

    public record SellProgressInfo(
            SellCategory category,
            double earned,
            int completedLevels,
            double currentMultiplier,
            String nextMultiplierDisplay,
            double previousGoal,
            double nextGoal,
            int percentage,
            String progressBar,
            boolean maxed
    ) {}

    public enum SellStatus {
        SUCCESS,
        NO_SELLABLE_ITEMS,
        TRANSACTION_FAILED
    }

    public record SellResult(SellStatus status, double totalPayout, Set<SellCategory> leveledUpCategories) {
        public boolean hasSales() {
            return status == SellStatus.SUCCESS;
        }

        public boolean transactionFailed() {
            return status == SellStatus.TRANSACTION_FAILED;
        }
    }

    private record PendingSellHistory(
            Material material,
            int amount,
            double payout
    ) {}

    private static final class PendingSale {
        private final Map<SellCategory, Double> currentProgress = new EnumMap<>(SellCategory.class);
        private final EnumMap<SellCategory, Double> earnedByCategory = new EnumMap<>(SellCategory.class);
        private final List<PendingSellHistory> history = new ArrayList<>();
        /** What stays in the slots something was sold from, null if all of it went. */
        private final Map<Integer, ItemStack> left = new HashMap<>();
        /** Which stacks this sale is about. */
        private Predicate<ItemStack> takes = item -> true;
        /** What an order did not take after all. Given back last, so that it can't land in a slot that is being sold. */
        private final List<ItemStack> refused = new ArrayList<>();
        private double totalPayout;
        /** What orders paid. The money is already with the seller. */
        private double orderPayout;
        /** Mirrors the seller's "Include Shulker on Sell" setting for the whole sale. */
        private boolean expandContainers = true;
    }

    public record PurchaseResult(
            boolean success,
            PurchaseFailureReason reason,
            ShopItem item,
            int quantity,
            double totalPrice,
            Currency currency
    ) {
        public boolean insufficientMoney() {
            return reason == PurchaseFailureReason.NO_MONEY;
        }

        public boolean insufficientShards() {
            return reason == PurchaseFailureReason.NO_SHARDS;
        }

        public boolean inventoryFull() {
            return reason == PurchaseFailureReason.INVENTORY_FULL;
        }
    }

    private record ManagedSpawnerReward(String typeKey) {}

    private record RewardDeliveryResult(boolean success, String message, Throwable throwable) {
        static RewardDeliveryResult ok() {
            return new RewardDeliveryResult(true, "", null);
        }

        static RewardDeliveryResult failure(String message) {
            return new RewardDeliveryResult(false, message == null ? "" : message, null);
        }

        static RewardDeliveryResult failure(String message, Throwable throwable) {
            return new RewardDeliveryResult(false, message == null ? "" : message, throwable);
        }
    }

    public record ShopItem(
            String key,
            String menuSection,
            Material material,
            String displayName,
            List<String> lore,
            int slot,
            double pricePerUnit,
            Currency currency,
            String command,
            boolean giveItem,
            String permission,
            int minQuantity,
            int maxQuantity,
            int defaultQuantity,
            Boolean hideQuantityButtons,
            AmethystToolType amethystToolType,
            long amethystDurationSeconds,
            List<String> enchantments,
            Boolean glint,
            String serializedItemData,
            int page,
            List<String> commands
    ) {
        public ShopItem {
            lore = lore == null ? List.of() : List.copyOf(lore);
            enchantments = enchantments == null ? List.of() : List.copyOf(enchantments);
            page = Math.max(0, page);
            List<String> normalizedCommands = new ArrayList<>();
            if (commands != null) {
                for (String entry : commands) {
                    if (entry != null && !entry.isBlank()) {
                        normalizedCommands.add(entry.trim());
                    }
                }
            }
            if (normalizedCommands.isEmpty() && command != null && !command.isBlank()) {
                normalizedCommands.add(command.trim());
            }
            commands = List.copyOf(normalizedCommands);
            command = commands.isEmpty() ? (command == null ? "" : command) : commands.get(0);
        }

        public ShopItem(
                String key,
                String menuSection,
                Material material,
                String displayName,
                List<String> lore,
                int slot,
                double pricePerUnit,
                Currency currency,
                String command,
                boolean giveItem,
                String permission,
                int minQuantity,
                int maxQuantity,
                int defaultQuantity,
                Boolean hideQuantityButtons,
                AmethystToolType amethystToolType,
                long amethystDurationSeconds
        ) {
            this(
                    key, menuSection, material, displayName, lore, slot, pricePerUnit,
                    currency, command, giveItem, permission, minQuantity, maxQuantity,
                    defaultQuantity, hideQuantityButtons, amethystToolType, amethystDurationSeconds,
                    List.of(), null, null, 0, List.of()
            );
        }

        /** Kept so callers that predate custom item data keep compiling. */
        public ShopItem(
                String key,
                String menuSection,
                Material material,
                String displayName,
                List<String> lore,
                int slot,
                double pricePerUnit,
                Currency currency,
                String command,
                boolean giveItem,
                String permission,
                int minQuantity,
                int maxQuantity,
                int defaultQuantity,
                Boolean hideQuantityButtons,
                AmethystToolType amethystToolType,
                long amethystDurationSeconds,
                List<String> enchantments,
                Boolean glint
        ) {
            this(
                    key, menuSection, material, displayName, lore, slot, pricePerUnit,
                    currency, command, giveItem, permission, minQuantity, maxQuantity,
                    defaultQuantity, hideQuantityButtons, amethystToolType, amethystDurationSeconds,
                    enchantments, glint, null, 0, List.of()
            );
        }

        public ShopItem(
                String key,
                String menuSection,
                Material material,
                String displayName,
                List<String> lore,
                int slot,
                double pricePerUnit,
                Currency currency,
                String command,
                boolean giveItem,
                String permission,
                int minQuantity,
                int maxQuantity,
                int defaultQuantity,
                Boolean hideQuantityButtons,
                AmethystToolType amethystToolType,
                long amethystDurationSeconds,
                List<String> enchantments,
                Boolean glint,
                String serializedItemData
        ) {
            this(
                    key, menuSection, material, displayName, lore, slot, pricePerUnit,
                    currency, command, giveItem, permission, minQuantity, maxQuantity,
                    defaultQuantity, hideQuantityButtons, amethystToolType, amethystDurationSeconds,
                    enchantments, glint, serializedItemData, 0, List.of()
            );
        }

        public boolean hasCustomItemData() {
            return serializedItemData != null && !serializedItemData.isBlank();
        }

        public boolean isAmethystToolReward() {
            return amethystToolType != null;
        }
    }

    public record AuctionQuote(AuctionListing listing, double unitPrice) {}

    private final UltimateDonutSmp2 plugin;
    private final ShopPreferenceRepository preferenceRepository;
    private final Map<UUID, ShopPreference> preferenceCache = new ConcurrentHashMap<>();
    private final Map<String, ItemStack> customItemCache = new ConcurrentHashMap<>();

    public ShopManager(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
        this.preferenceRepository = new ShopPreferenceRepository(plugin);
        this.preferenceRepository.initialize().join();
        reload();
    }

    public void reload() {
        customItemCache.clear();
        validateShopConfiguration();
    }

    public void shutdown() {
        preferenceRepository.shutdown();
        preferenceCache.clear();
    }

    public CompletableFuture<ShopPreference> loadPreference(UUID playerId) {
        return preferenceRepository.load(playerId).thenApply(preference -> {
            Player online = Bukkit.getPlayer(playerId);
            if (online != null && online.isOnline()) {
                preferenceCache.put(playerId, preference);
            }
            return preference;
        }).exceptionally(throwable -> {
            plugin.getLogger().log(Level.WARNING, "Failed to load shop preference for " + playerId, throwable);
            return getPreference(playerId);
        });
    }

    public ShopPreference getPreference(UUID playerId) {
        return preferenceCache.computeIfAbsent(
                playerId,
                ignored -> new ShopPreference(playerId, Set.of())
        );
    }

    public boolean areFavoritesEnabled() {
        return plugin.getConfigManager().getShop()
                .getBoolean("SHOP-GUI.FAVORITES.ENABLED", true);
    }

    public boolean shouldDropItemsIfFull() {
        return plugin.getConfigManager().getShop().getBoolean("SETTINGS.DROP-ITEMS-IF-FULL", true);
    }

    public boolean toggleFavorite(UUID playerId, ShopItem item) {
        if (!areFavoritesEnabled()) {
            return false;
        }
        String favoriteId = favoriteId(item);
        ShopPreference updated = preferenceCache.compute(playerId, (ignored, current) -> {
            ShopPreference base = current == null
                    ? new ShopPreference(playerId, Set.of())
                    : current;
            return base.withFavorite(favoriteId, !base.favorites().contains(favoriteId));
        });
        boolean favorite = updated.favorites().contains(favoriteId);
        preferenceRepository.setFavorite(playerId, favoriteId, favorite).exceptionally(throwable -> {
            plugin.getLogger().log(Level.WARNING, "Failed to save shop favorite for " + playerId, throwable);
            return null;
        });
        return favorite;
    }

    public record QuickBuyQuote(
            double unitPrice,
            double totalPrice,
            AuctionListing listing,
            boolean fromAuction,
            boolean outOfStock
    ) {
        public boolean available() {
            return !outOfStock;
        }
    }

    /**
     * What one click on a pinned slot costs. {@code totalPrice} is the unit price times the
     * pinned amount. A matching auction listing only supplies that unit price.
     */
    public static double pricePaidFor(QuickBuyQuote quote) {
        if (quote == null || quote.outOfStock()) {
            return 0D;
        }
        return quote.totalPrice();
    }

    public record QuickBuyExecutionResult(
            boolean success,
            String message,
            double pricePaid,
            int amountBought
    ) {}

    public Map<Integer, QuickBuyEntry> getQuickBuyEntries(UUID playerId) {
        Map<Integer, QuickBuyEntry> entries = getPreference(playerId).quickBuyEntries();
        if (entries.isEmpty()) {
            Map<Integer, QuickBuyEntry> defaults = getDefaultQuickBuyEntries();
            if (!defaults.isEmpty()) {
                defaults.forEach((slot, entry) -> setQuickBuyEntry(playerId, entry));
                return defaults;
            }
        }
        return entries;
    }

    public Map<Integer, QuickBuyEntry> getDefaultQuickBuyEntries() {
        org.bukkit.configuration.ConfigurationSection section =
                plugin.getConfigManager().getShop().getConfigurationSection("QUICK-BUY.DEFAULT-ENTRIES");
        if (section == null) {
            return Map.of();
        }
        Map<Integer, QuickBuyEntry> defaults = new HashMap<>();
        for (String key : section.getKeys(false)) {
            try {
                int slot = Integer.parseInt(key);
                String matStr = section.getString(key + ".MATERIAL", "AIR");
                Material mat = Material.getMaterial(matStr.toUpperCase(Locale.ROOT));
                int amount = Math.max(1, section.getInt(key + ".AMOUNT", 1));
                if (mat != null && !mat.isAir()) {
                    defaults.put(slot, new QuickBuyEntry(slot, mat, amount, null, true));
                }
            } catch (Exception ignored) {}
        }
        return defaults;
    }

    public void setQuickBuyEntry(UUID playerId, QuickBuyEntry entry) {
        if (entry == null) {
            return;
        }
        preferenceCache.compute(playerId, (ignored, current) -> {
            ShopPreference base = current == null
                    ? new ShopPreference(playerId, Set.of())
                    : current;
            return base.withQuickBuy(entry.slot(), entry);
        });
        preferenceRepository.setQuickBuy(playerId, entry).exceptionally(throwable -> {
            plugin.getLogger().log(Level.WARNING, "Failed to save Quick Buy entry for " + playerId, throwable);
            return null;
        });
    }

    public void removeQuickBuyEntry(UUID playerId, int slot) {
        preferenceCache.compute(playerId, (ignored, current) -> {
            if (current == null) {
                return new ShopPreference(playerId, Set.of());
            }
            return current.withoutQuickBuy(slot);
        });
        preferenceRepository.removeQuickBuy(playerId, slot).exceptionally(throwable -> {
            plugin.getLogger().log(Level.WARNING, "Failed to remove Quick Buy entry for " + playerId, throwable);
            return null;
        });
    }

    public QuickBuyQuote resolveQuickBuyQuote(Player buyer, QuickBuyEntry entry) {
        if (entry == null || entry.isEmpty()) {
            return new QuickBuyQuote(0, 0, null, false, true);
        }
        return resolveQuickBuyQuote(buyer, entry.material(), entry.buyAmount(), entry.getEnchantments());
    }

    public QuickBuyQuote resolveQuickBuyQuote(Player buyer, ItemStack item, int amount) {
        if (item == null || item.getType().isAir()) {
            return new QuickBuyQuote(0, 0, null, false, true);
        }
        Map<org.bukkit.enchantments.Enchantment, Integer> enchants = new HashMap<>(item.getEnchantments());
        if (item.getType() == Material.ENCHANTED_BOOK && item.getItemMeta() instanceof org.bukkit.inventory.meta.EnchantmentStorageMeta esm) {
            enchants.putAll(esm.getStoredEnchants());
        }
        return resolveQuickBuyQuote(buyer, item.getType(), amount, enchants);
    }

    public QuickBuyQuote resolveQuickBuyQuote(ItemStack item, int amount) {
        return resolveQuickBuyQuote(null, item, amount);
    }

    public QuickBuyQuote resolveQuickBuyQuote(Player buyer, Material material, int amount) {
        return resolveQuickBuyQuote(buyer, material, amount, java.util.Collections.emptyMap());
    }

    public QuickBuyQuote resolveQuickBuyQuote(Player buyer, Material material, int amount, Map<org.bukkit.enchantments.Enchantment, Integer> requiredEnchants) {
        if (material == null || material.isAir()) {
            return new QuickBuyQuote(0, 0, null, false, true);
        }
        int qty = Math.max(1, amount);
        ItemStack sampleItem = createSampleItem(material, requiredEnchants);
        double serverWorth = sampleItem != null ? getWorth(sampleItem) : getWorth(material);
        double minUnitPrice = minimumQuickBuyUnitPrice(buyer, sampleItem);
        double worthFloor = Math.max(serverWorth, minUnitPrice);
        boolean useAh = plugin.getConfigManager().getShop().getBoolean("QUICK-BUY.PRICING.USE-AUCTION-HOUSE", true);

        double fixedUnit = fixedItemUnitPrice(material);
        boolean exactEnchantedBook = false;
        double bookUnit = fixedEnchantedBookUnitPrice(sampleItem);
        if (bookUnit > 0) {
            fixedUnit = bookUnit;
            exactEnchantedBook = true;
        } else if (material == Material.ENCHANTED_BOOK && fixedUnit > 0) {
            // One ENCHANTED_BOOK price covers every enchant and level. Worth is not added.
            exactEnchantedBook = true;
        }
        if (fixedUnit > 0) {
            double extraEnchants = 0;
            if (!exactEnchantedBook && sampleItem != null && plugin.getWorthManager() != null) {
                extraEnchants = plugin.getWorthManager().getExtraEnchantmentWorth(sampleItem);
                if (!Double.isFinite(extraEnchants) || extraEnchants < 0) {
                    extraEnchants = 0;
                }
            }
            double ceiling = floorQuickBuyUnitPrice(buyer, sampleItem, fixedUnit + extraEnchants);
            if (useAh) {
                AuctionListing cheaper = cheapestQuickBuyListing(buyer, material, requiredEnchants, true, ceiling);
                if (cheaper != null) {
                    return quoteFromListing(buyer, sampleItem, cheaper, qty);
                }
            }
            return new QuickBuyQuote(ceiling, ceiling * qty, null, false, false);
        }

        if (useAh) {
            AuctionListing best = cheapestQuickBuyListing(buyer, material, requiredEnchants, false, worthFloor);
            if (best != null) {
                return quoteFromListing(buyer, sampleItem, best, qty);
            }
        }

        if (unlistedQuickBuyIsAuctionOnly()) {
            return new QuickBuyQuote(0, 0, null, false, true);
        }

        double shopPrice = findServerShopPrice(sampleItem != null ? sampleItem : new ItemStack(material));
        if (shopPrice > 0) {
            if (worthFloor > 0 && shopPrice < worthFloor) {
                shopPrice = worthFloor;
            }
            shopPrice = floorQuickBuyUnitPrice(buyer, sampleItem, shopPrice);
            return new QuickBuyQuote(shopPrice, shopPrice * qty, null, false, false);
        }

        return new QuickBuyQuote(0, 0, null, false, true);
    }

    /**
     * Lowest unit price Quick Buy may charge so a purchase cannot be sold back for more than it cost.
     * Uses the buyer's current sell-category multiplier on top of {@code worth.yml}.
     */
    double minimumQuickBuyUnitPrice(Player buyer, ItemStack sample) {
        if (sample == null || plugin.getWorthManager() == null) {
            return 0D;
        }
        WorthResult worth = plugin.getWorthManager().resolveWorth(sample);
        if (!worth.sellable() || worth.unitWorth() <= 0D || !Double.isFinite(worth.unitWorth())) {
            return 0D;
        }
        SellCategory category = plugin.getWorthManager().getSellCategory(sample);
        if (category == null) {
            return 0D;
        }
        Map<SellCategory, Double> progress = buyer == null
                ? Map.of()
                : getSellProgress(buyer.getUniqueId());
        double multiplier = getCurrentSellMultiplier(progress, category);
        double floor = worth.unitWorth() * multiplier;
        return Double.isFinite(floor) && floor > 0D ? floor : 0D;
    }

    private double floorQuickBuyUnitPrice(Player buyer, ItemStack sample, double unitPrice) {
        if (!Double.isFinite(unitPrice) || unitPrice <= 0D) {
            return unitPrice;
        }
        double min = minimumQuickBuyUnitPrice(buyer, sample);
        return min > 0D && unitPrice < min ? min : unitPrice;
    }

    /**
     * Unit price from {@code QUICK-BUY.PRICING.FIXED-ITEMS}, or {@code -1} when this material
     * has no positive finite price there. Keys may be {@code STICK} or {@code minecraft:stick}.
     * {@code ENCHANTED_BOOK:SHARPNESS:3} is not a material key; see {@link #fixedEnchantedBookUnitPrice}.
     */
    double fixedItemUnitPrice(Material material) {
        if (material == null || material.isAir()) {
            return -1;
        }
        ConfigurationSection fixed = fixedItemsSection();
        if (fixed == null) {
            return -1;
        }
        for (String key : fixed.getKeys(false)) {
            if (fixedItemMaterial(key) != material) {
                continue;
            }
            double price = positivePrice(fixed.get(key));
            if (price > 0) {
                return price;
            }
        }
        return -1;
    }

    /**
     * Unit price for an enchanted book whose stored enchantment is exactly one
     * {@code ENCHANTED_BOOK:<ENCHANT>:<LEVEL>} key, or {@code -1} when none matches.
     * That price replaces {@code worth.yml}. It is not added on top of it.
     */
    double fixedEnchantedBookUnitPrice(ItemStack item) {
        FixedEnchantedBook wanted = storedEnchantedBook(item);
        if (wanted == null) {
            return -1;
        }
        ConfigurationSection fixed = fixedItemsSection();
        if (fixed == null) {
            return -1;
        }
        for (String key : fixed.getKeys(false)) {
            FixedEnchantedBook parsed = fixedEnchantedBookKey(key);
            if (parsed == null || !parsed.equals(wanted)) {
                continue;
            }
            double price = positivePrice(fixed.get(key));
            if (price > 0) {
                return price;
            }
        }
        return -1;
    }

    private ConfigurationSection fixedItemsSection() {
        if (plugin.getConfigManager() == null) {
            return null;
        }
        ConfigurationSection shop = plugin.getConfigManager().getShop();
        if (shop == null) {
            return null;
        }
        return shop.getConfigurationSection("QUICK-BUY.PRICING.FIXED-ITEMS");
    }

    private static FixedEnchantedBook storedEnchantedBook(ItemStack item) {
        if (item == null || item.getType() != Material.ENCHANTED_BOOK) {
            return null;
        }
        if (!(item.getItemMeta() instanceof EnchantmentStorageMeta stored)) {
            return null;
        }
        Map<org.bukkit.enchantments.Enchantment, Integer> storedEnchants = stored.getStoredEnchants();
        if (storedEnchants == null || storedEnchants.size() != 1) {
            return null;
        }
        Map.Entry<org.bukkit.enchantments.Enchantment, Integer> only = storedEnchants.entrySet().iterator().next();
        if (only.getKey() == null || only.getKey().getKey() == null || only.getValue() == null || only.getValue() <= 0) {
            return null;
        }
        String enchant = only.getKey().getKey().getKey()
                .trim()
                .toUpperCase(Locale.ROOT)
                .replace('-', '_')
                .replace(' ', '_');
        if (enchant.isEmpty()) {
            return null;
        }
        return new FixedEnchantedBook(enchant, only.getValue());
    }

    /**
     * {@code ENCHANTED_BOOK:SHARPNESS:3}, or the same key with a {@code minecraft:} prefix.
     * Anything else, including a plain material, is not an enchanted-book price.
     */
    static FixedEnchantedBook fixedEnchantedBookKey(String key) {
        if (key == null) {
            return null;
        }
        String normalized = key.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        if (normalized.startsWith("MINECRAFT:")) {
            normalized = normalized.substring("MINECRAFT:".length());
        }
        String prefix = "ENCHANTED_BOOK:";
        if (!normalized.startsWith(prefix)) {
            return null;
        }
        String rest = normalized.substring(prefix.length());
        int split = rest.lastIndexOf(':');
        if (split <= 0 || split >= rest.length() - 1) {
            return null;
        }
        String enchant = rest.substring(0, split);
        if (enchant.startsWith("MINECRAFT:")) {
            enchant = enchant.substring("MINECRAFT:".length());
        }
        if (enchant.isEmpty() || enchant.indexOf(':') >= 0 || !enchant.chars().allMatch(FixedEnchantedBook::isNameChar)) {
            return null;
        }
        int level;
        try {
            level = Integer.parseInt(rest.substring(split + 1));
        } catch (NumberFormatException ignored) {
            return null;
        }
        if (level <= 0) {
            return null;
        }
        return new FixedEnchantedBook(enchant, level);
    }

    record FixedEnchantedBook(String enchant, int level) {
        private static boolean isNameChar(int c) {
            return c == '_' || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9');
        }
    }

    static Material fixedItemMaterial(String key) {
        if (key == null) {
            return null;
        }
        String trimmed = key.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        int colon = trimmed.lastIndexOf(':');
        String simple = (colon >= 0 ? trimmed.substring(colon + 1) : trimmed)
                .trim()
                .toUpperCase(Locale.ROOT)
                .replace('-', '_')
                .replace(' ', '_');
        if (!simple.isEmpty()) {
            try {
                Material parsed = Material.valueOf(simple);
                if (!parsed.isAir()) {
                    return parsed;
                }
            } catch (IllegalArgumentException ignored) {
                // Namespaced or legacy keys fall through to Bukkit's matcher.
            }
        }
        try {
            Material matched = Material.matchMaterial(trimmed);
            return matched == null || matched.isAir() ? null : matched;
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private static double positivePrice(Object raw) {
        double price;
        if (raw instanceof Number number) {
            price = number.doubleValue();
        } else if (raw instanceof String text) {
            try {
                price = Double.parseDouble(text.trim());
            } catch (NumberFormatException ignored) {
                return -1;
            }
        } else {
            return -1;
        }
        return Double.isFinite(price) && price > 0 ? price : -1;
    }

    private boolean unlistedQuickBuyIsAuctionOnly() {
        if (plugin.getConfigManager() == null || plugin.getConfigManager().getShop() == null) {
            return false;
        }
        String mode = plugin.getConfigManager().getShop().getString("QUICK-BUY.PRICING.UNLISTED", "WORTH");
        return mode != null && mode.trim().equalsIgnoreCase("AUCTION-ONLY");
    }

    private QuickBuyQuote quoteFromListing(Player buyer, ItemStack sample, AuctionListing listing, int qty) {
        double unitPrice = listing.price() / Math.max(1, listing.item().getAmount());
        unitPrice = floorQuickBuyUnitPrice(buyer, sample, unitPrice);
        return new QuickBuyQuote(unitPrice, unitPrice * qty, listing, true, false);
    }

    /**
     * @param ceiling when true, keep listings whose unit price is strictly below {@code bound};
     *                 when false, keep listings at or above {@code bound} (a non-positive bound allows any price)
     */
    private AuctionListing cheapestQuickBuyListing(
            Player buyer,
            Material material,
            Map<org.bukkit.enchantments.Enchantment, Integer> requiredEnchants,
            boolean ceiling,
            double bound
    ) {
        if (plugin.getAuctionHouseManager() == null || !plugin.getAuctionHouseManager().isEnabled()) {
            return null;
        }
        List<AuctionListing> listings = plugin.getAuctionHouseManager().getActiveListings(AuctionHouseManager.AuctionSort.PRICE_LOWEST);
        long now = System.currentTimeMillis();
        return listings.stream()
                .filter(Objects::nonNull)
                .filter(AuctionListing::active)
                .filter(l -> l.expiresAt() > now)
                .filter(l -> buyer == null || !buyer.getUniqueId().equals(l.sellerUuid()))
                .filter(l -> l.item() != null && l.item().getType() == material && l.item().getAmount() > 0)
                .filter(l -> matchesRequiredEnchants(l.item(), requiredEnchants))
                .filter(l -> {
                    double unit = l.price() / Math.max(1, l.item().getAmount());
                    if (!Double.isFinite(unit) || unit < 0) {
                        return false;
                    }
                    return ceiling ? unit < bound : (bound <= 0 || unit >= bound);
                })
                .min(Comparator.comparingDouble(l -> l.price() / Math.max(1, l.item().getAmount())))
                .orElse(null);
    }

    static boolean matchesRequiredEnchants(ItemStack item, Map<org.bukkit.enchantments.Enchantment, Integer> requiredEnchants) {
        if (requiredEnchants == null || requiredEnchants.isEmpty()) {
            return true;
        }
        if (item == null) {
            return false;
        }
        org.bukkit.inventory.meta.EnchantmentStorageMeta esm = (item.getType() == Material.ENCHANTED_BOOK && item.getItemMeta() instanceof org.bukkit.inventory.meta.EnchantmentStorageMeta meta)
                ? meta
                : null;
        for (Map.Entry<org.bukkit.enchantments.Enchantment, Integer> req : requiredEnchants.entrySet()) {
            int level = esm != null ? esm.getStoredEnchantLevel(req.getKey()) : item.getEnchantmentLevel(req.getKey());
            if (level < req.getValue()) {
                return false;
            }
        }
        return true;
    }

    public QuickBuyQuote resolveQuickBuyQuote(Material material, int amount) {
        return resolveQuickBuyQuote(null, material, amount);
    }

    public static ItemStack createSampleItem(Material material, Map<org.bukkit.enchantments.Enchantment, Integer> requiredEnchants) {
        if (material == null || material.isAir()) {
            return null;
        }
        ItemStack item = new ItemStack(material, 1);
        if (requiredEnchants != null && !requiredEnchants.isEmpty()) {
            org.bukkit.inventory.meta.ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                if (material == Material.ENCHANTED_BOOK && meta instanceof org.bukkit.inventory.meta.EnchantmentStorageMeta esm) {
                    for (Map.Entry<org.bukkit.enchantments.Enchantment, Integer> entry : requiredEnchants.entrySet()) {
                        if (entry.getKey() != null && entry.getValue() != null && entry.getValue() > 0) {
                            esm.addStoredEnchant(entry.getKey(), entry.getValue(), true);
                        }
                    }
                } else {
                    for (Map.Entry<org.bukkit.enchantments.Enchantment, Integer> entry : requiredEnchants.entrySet()) {
                        if (entry.getKey() != null && entry.getValue() != null && entry.getValue() > 0) {
                            meta.addEnchant(entry.getKey(), entry.getValue(), true);
                        }
                    }
                }
                item.setItemMeta(meta);
            }
        }
        return item;
    }

    public double findServerShopPrice(ItemStack item) {
        if (item == null || item.getType().isAir()) return -1;
        Material material = item.getType();

        double itemWorth = getWorth(item);

        for (ShopItem shopItem : loadAllItems()) {
            if (shopItem.material() == material && shopItem.currency() == Currency.MONEY && shopItem.pricePerUnit() > 0) {
                double configuredPrice = shopItem.pricePerUnit();
                return itemWorth > 0 ? Math.max(configuredPrice, itemWorth) : configuredPrice;
            }
        }

        if (itemWorth > 0) {
            double multiplier = plugin.getConfigManager().getShop().getDouble("QUICK-BUY.PRICING.WORTH-MULTIPLIER", 1.0);
            return Math.max(itemWorth, itemWorth * multiplier);
        }

        boolean autoBalance = plugin.getConfigManager().getShop().getBoolean("QUICK-BUY.PRICING.AUTO-BALANCE-MISSING", true);
        if (autoBalance && plugin.getBalancedPriceManager() != null) {
            double autoPrice = plugin.getBalancedPriceManager().getBalancedPrice(material);
            if (autoPrice > 0) {
                double autoMultiplier = plugin.getConfigManager().getShop().getDouble("QUICK-BUY.PRICING.AUTO-BALANCE-MULTIPLIER", 1.0);
                double basePrice = Math.max(autoPrice, autoPrice * autoMultiplier);
                double extraEnchants = plugin.getWorthManager() != null ? plugin.getWorthManager().getExtraEnchantmentWorth(item) : 0;
                return basePrice + extraEnchants;
            }
        }
        return -1;
    }

    public double findServerShopPrice(Material material) {
        if (material == null || material.isAir()) return -1;
        return findServerShopPrice(new ItemStack(material));
    }

    public double findServerShopPrice(Material material, Map<org.bukkit.enchantments.Enchantment, Integer> requiredEnchants) {
        if (material == null || material.isAir()) return -1;
        ItemStack sample = createSampleItem(material, requiredEnchants);
        return findServerShopPrice(sample != null ? sample : new ItemStack(material));
    }

    static boolean canFitQuickBuyStack(ItemStack[] storage, ItemStack incoming, int maxStackSize) {
        if (incoming == null || incoming.getType() == Material.AIR || incoming.getAmount() <= 0) {
            return true;
        }
        if (storage == null || storage.length == 0) {
            return false;
        }
        int stackLimit = Math.max(1, maxStackSize);
        int remaining = incoming.getAmount();
        ItemStack comparison = incoming.clone();
        comparison.setAmount(1);
        for (ItemStack current : storage) {
            if (current == null || current.getType() == Material.AIR) {
                remaining -= stackLimit;
            } else if (current.isSimilar(comparison) && current.getAmount() < stackLimit) {
                remaining -= stackLimit - current.getAmount();
            }
            if (remaining <= 0) {
                return true;
            }
        }
        return false;
    }

    public CompletableFuture<QuickBuyExecutionResult> executeQuickBuy(Player buyer, QuickBuyEntry entry) {
        if (buyer == null || entry == null || entry.isEmpty() || !entry.active()) {
            return CompletableFuture.completedFuture(new QuickBuyExecutionResult(false, "&cInvalid item.", 0, 0));
        }

        QuickBuyQuote quote = resolveQuickBuyQuote(buyer, entry);
        if (quote.outOfStock()) {
            return CompletableFuture.completedFuture(new QuickBuyExecutionResult(false,
                    plugin.getConfigManager().getMessageOrDefault("QUICK_BUY.OUT_OF_STOCK", "&cOut of stock! No auction listings available."), 0, 0));
        }

        ItemStack stack = entry.createItem(entry.buyAmount());

        if (!shouldDropItemsIfFull()) {
            if (!canFitQuickBuyStack(buyer.getInventory().getStorageContents(), stack, stack.getMaxStackSize())) {
                return CompletableFuture.completedFuture(new QuickBuyExecutionResult(false,
                        plugin.getConfigManager().getMessageOrDefault("QUICK_BUY.INVENTORY_FULL", "&cMake some room in your inventory first."), 0, 0));
            }
        }

        double price = pricePaidFor(quote);
        if (!plugin.getEconomyManager().has(buyer, price)) {
            return CompletableFuture.completedFuture(new QuickBuyExecutionResult(false,
                    plugin.getConfigManager().getMessageOrDefault("QUICK_BUY.NO_MONEY", "&cYou can't afford that yet."), 0, 0));
        }

        var withdraw = plugin.getEconomyManager().withdraw(buyer, price, EconomyReason.SHOP_PURCHASE);
        if (!withdraw.success()) {
            return CompletableFuture.completedFuture(new QuickBuyExecutionResult(false,
                    plugin.getConfigManager().getMessageOrDefault("QUICK_BUY.NO_MONEY", "&cYou can't afford that yet."), 0, 0));
        }

        Map<Integer, ItemStack> leftovers = buyer.getInventory().addItem(stack);
        if (shouldDropItemsIfFull()) {
            leftovers.values().forEach(leftover ->
                    buyer.getWorld().dropItemNaturally(buyer.getLocation(), leftover));
        }

        PlayerData data = plugin.getPlayerDataManager().get(buyer);
        if (data != null) {
            data.addMoneySpent(price);
        }
        return CompletableFuture.completedFuture(new QuickBuyExecutionResult(true, "", price, entry.buyAmount()));
    }


    public boolean isFavorite(UUID playerId, ShopItem item) {
        return getPreference(playerId).favorites().contains(favoriteId(item));
    }

    public List<ShopItem> loadFavoriteItems(UUID playerId) {
        Set<String> favorites = getPreference(playerId).favorites();
        if (favorites.isEmpty()) {
            return List.of();
        }
        return loadAllItems().stream()
                .filter(item -> favorites.contains(favoriteId(item)))
                .toList();
    }

    public List<ShopItem> loadAllItems() {
        Map<String, ShopItem> items = new java.util.LinkedHashMap<>();
        for (ShopCategory category : loadCategories()) {
            for (ShopItem item : loadMenuItems(category.menuSection())) {
                items.putIfAbsent(favoriteId(item), item);
            }
        }
        return List.copyOf(items.values());
    }

    public String favoriteId(ShopItem item) {
        if (item == null) {
            return "";
        }
        return item.menuSection().trim().toUpperCase(Locale.ROOT)
                + ":"
                + item.key().trim().toUpperCase(Locale.ROOT);
    }

    public boolean isAuctionPriceApplicable(ShopItem item) {
        return item != null
                && shouldDeliverConfiguredItem(item)
                && !item.isAmethystToolReward()
                && isAuctionPriceEnabled()
                && plugin.getAuctionHouseManager() != null
                && plugin.getAuctionHouseManager().isEnabled();
    }

    public AuctionQuote findBestAuctionQuote(Player buyer, ShopItem item) {
        if (buyer == null || !isAuctionPriceApplicable(item)) {
            return null;
        }
        ItemStack desiredItem = createPurchasedItem(item, 1);
        return findBestAuctionQuote(
                plugin.getAuctionHouseManager().getActiveListings(AuctionHouseManager.AuctionSort.NEWEST),
                buyer.getUniqueId(),
                desiredItem,
                System.currentTimeMillis()
        );
    }

    public static AuctionQuote findBestAuctionQuote(
            List<AuctionListing> listings,
            UUID buyerId,
            ItemStack desiredItem,
            long now
    ) {
        return findBestAuctionQuote(listings, buyerId, desiredItem, now, ItemStack::isSimilar);
    }

    public static AuctionQuote findBestAuctionQuote(
            List<AuctionListing> listings,
            UUID buyerId,
            ItemStack desiredItem,
            long now,
            BiPredicate<ItemStack, ItemStack> similarity
    ) {
        if (listings == null || desiredItem == null || isAir(desiredItem.getType())) {
            return null;
        }
        BiPredicate<ItemStack, ItemStack> matcher = similarity == null ? ItemStack::isSimilar : similarity;
        return listings.stream()
                .filter(Objects::nonNull)
                .filter(AuctionListing::active)
                .filter(listing -> listing.expiresAt() > now)
                .filter(listing -> buyerId == null || !buyerId.equals(listing.sellerUuid()))
                .filter(listing -> listing.item() != null
                        && !isAir(listing.item().getType())
                        && listing.item().getAmount() > 0
                        && matcher.test(listing.item(), desiredItem))
                .map(listing -> new AuctionQuote(
                        listing,
                        listing.price() / Math.max(1, listing.item().getAmount())
                ))
                .filter(quote -> Double.isFinite(quote.unitPrice()) && quote.unitPrice() >= 0D)
                .min(Comparator.comparingDouble(AuctionQuote::unitPrice)
                        .thenComparingDouble(quote -> quote.listing().price())
                        .thenComparingLong(quote -> quote.listing().createdAt()))
                .orElse(null);
    }

    private static boolean isAir(Material material) {
        return material == null
                || material == Material.AIR
                || material == Material.CAVE_AIR
                || material == Material.VOID_AIR;
    }

    public boolean isAuctionPriceEnabled() {
        return plugin.getConfigManager().getShop()
                .getBoolean("SHOP-GUI.SHOW-AUCTION-PRICE", true);
    }

    public void cleanupPlayer(UUID playerId) {
        preferenceCache.remove(playerId);
    }

    public List<ShopCategory> loadCategories() {
        ConfigurationSection categoriesSection = plugin.getConfigManager().getShop()
                .getConfigurationSection("CATEGORIES");
        if (categoriesSection == null) {
            return List.of();
        }

        List<String> orderedKeys = new ArrayList<>();
        for (String configuredKey : categoriesSection.getStringList("ORDER")) {
            if (configuredKey == null || configuredKey.isBlank()) {
                continue;
            }

            String normalized = configuredKey.trim().toUpperCase(Locale.US);
            if (!orderedKeys.contains(normalized)) {
                orderedKeys.add(normalized);
            }
        }

        for (String key : categoriesSection.getKeys(false)) {
            String normalized = key.toUpperCase(Locale.US);
            if (CATEGORY_META_KEYS.contains(normalized) || orderedKeys.contains(normalized)) {
                continue;
            }
            orderedKeys.add(normalized);
        }

        List<ShopCategory> categories = new ArrayList<>();
        for (String key : orderedKeys) {
            ConfigurationSection section = categoriesSection.getConfigurationSection(key);
            if (section == null || !section.getBoolean("ENABLED", true)) {
                continue;
            }

            List<String> commands = readConfiguredCommands(section);
            String opensPage = section.getString("OPENS-PAGE");
            String menuSection = (!commands.isEmpty() && (opensPage == null || opensPage.isBlank()))
                    ? ""
                    : normalizeMenuSection(opensPage, key);
            int page = section.contains("PAGE") ? Math.max(1, section.getInt("PAGE", 1)) : 0;

            categories.add(new ShopCategory(
                    key,
                    menuSection,
                    ItemUtils.parseMaterial(section.getString("MATERIAL", "STONE")),
                    section.getString("DISPLAY-NAME", key),
                    section.getStringList("LORE"),
                    section.getInt("SLOT", 0),
                    page,
                    commands
            ));
        }

        return List.copyOf(categories);
    }

    public static List<String> readConfiguredCommands(ConfigurationSection section) {
        if (section == null) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        if (section.isList("COMMAND")) {
            for (String line : section.getStringList("COMMAND")) {
                if (line != null && !line.isBlank()) {
                    result.add(line.trim());
                }
            }
        } else {
            String single = section.getString("COMMAND", "");
            if (single != null && !single.isBlank()) {
                result.add(single.trim());
            }
        }
        if (section.isList("COMMANDS")) {
            for (String line : section.getStringList("COMMANDS")) {
                if (line != null && !line.isBlank()) {
                    result.add(line.trim());
                }
            }
        } else if (section.contains("COMMANDS")) {
            String single = section.getString("COMMANDS", "");
            if (single != null && !single.isBlank()) {
                result.add(single.trim());
            }
        }
        return List.copyOf(result);
    }

    public List<ShopItem> loadMenuItems(String menuSection) {
        List<ShopItem> items = new ArrayList<>();
        ConfigurationSection menuConfig = plugin.getConfigManager().getShop()
                .getConfigurationSection(menuSection);
        if (menuConfig == null) {
            return items;
        }

        ConfigurationSection itemsSection = menuConfig.getConfigurationSection("ITEMS");
        ConfigurationSection sourceSection = itemsSection != null ? itemsSection : menuConfig;
        Currency defaultCurrency = parseCurrency(menuConfig.getString("CURRENCY", "MONEY"));

        for (String key : sourceSection.getKeys(false)) {
            if (sourceSection == menuConfig && MENU_META_KEYS.contains(key.toUpperCase(Locale.US))) {
                continue;
            }

            ConfigurationSection itemSec = sourceSection.getConfigurationSection(key);
            if (itemSec == null || !itemSec.getBoolean("ENABLED", true) || !itemSec.contains("MATERIAL")) {
                continue;
            }

            Material material = ItemUtils.parseMaterial(itemSec.getString("MATERIAL", "STONE"));

            List<String> enchantments = new ArrayList<>();
            if (itemSec.isConfigurationSection("ENCHANTMENTS")) {
                ConfigurationSection enchSec = itemSec.getConfigurationSection("ENCHANTMENTS");
                if (enchSec != null) {
                    for (String enchKey : enchSec.getKeys(false)) {
                        int level = enchSec.getInt(enchKey, 1);
                        enchantments.add(enchKey + ":" + level);
                    }
                }
            } else if (itemSec.isList("ENCHANTMENTS")) {
                enchantments.addAll(itemSec.getStringList("ENCHANTMENTS"));
            }

            Boolean glint = itemSec.contains("GLINT") ? itemSec.getBoolean("GLINT") : null;
            AmethystToolType amethystType = AmethystToolType.fromString(itemSec.getString("AMETHYST-TOOL"));
            long amethystDuration = itemSec.getLong("AMETHYST-DURATION", -1L);
            List<String> commands = readConfiguredCommands(itemSec);
            String primaryCommand = commands.isEmpty() ? "" : commands.get(0);
            int page = itemSec.contains("PAGE") ? Math.max(1, itemSec.getInt("PAGE", 1)) : 0;

            items.add(new ShopItem(
                    key,
                    menuSection,
                    material,
                    itemSec.getString("DISPLAY-NAME", key),
                    itemSec.getStringList("LORE"),
                    itemSec.getInt("SLOT", 0),
                    itemSec.getDouble("UNIT-PRICE", 0),
                    parseCurrency(itemSec.getString("CURRENCY", defaultCurrency.name())),
                    primaryCommand,
                    itemSec.getBoolean("HAND-OVER-ITEM", true),
                    itemSec.getString("PERMISSION", ""),
                    itemSec.contains("MIN-QUANTITY") ? itemSec.getInt("MIN-QUANTITY") : -1,
                    itemSec.contains("MAX-QUANTITY") ? itemSec.getInt("MAX-QUANTITY") : -1,
                    itemSec.contains("DEFAULT-QUANTITY") ? itemSec.getInt("DEFAULT-QUANTITY") : -1,
                    itemSec.contains("HIDE-QUANTITY-BUTTONS") ? itemSec.getBoolean("HIDE-QUANTITY-BUTTONS") : null,
                    amethystType,
                    amethystDuration,
                    enchantments,
                    glint,
                    itemSec.getString("ITEM-DATA"),
                    page,
                    commands
            ));
        }

        if ("SHARD-STORE".equalsIgnoreCase(menuSection)) {
            items.addAll(loadAmethystShardShopItems(menuSection));
        }

        items.sort(Comparator.comparingInt(ShopItem::page)
                .thenComparingInt(ShopItem::slot)
                .thenComparing(ShopItem::key, String.CASE_INSENSITIVE_ORDER));
        return List.copyOf(items);
    }

    private List<ShopItem> loadAmethystShardShopItems(String menuSection) {
        if (plugin.getAmethystToolsManager() == null || !plugin.getAmethystToolsManager().isEnabled()) {
            return List.of();
        }

        List<ShopItem> items = new ArrayList<>();
        for (AmethystToolType type : AmethystToolType.values()) {
            ConfigurationSection toolSection = plugin.getAmethystToolsManager().getToolSection(type);
            ConfigurationSection shopSection = toolSection == null
                    ? null
                    : toolSection.getConfigurationSection("SHARD-SHOP");
            if (toolSection == null || shopSection == null || !shopSection.getBoolean("ENABLED", false)) {
                continue;
            }

            long configuredDuration = shopSection.getLong(
                    "DURATION",
                    toolSection.getLong("DURATION", 86400L)
            );
            long duration = Math.max(1L, configuredDuration);
            double price = shopSection.getDouble("UNIT-PRICE", 0D);
            if (!Double.isFinite(price) || price <= 0D) {
                continue;
            }
            List<String> lore = toolSection.getStringList("LORE").stream()
                    .map(line -> line.replace("{time}", NumberUtils.formatTimeLong(duration)))
                    .toList();

            items.add(new ShopItem(
                    "AMETHYST-" + type.getConfigKey(),
                    menuSection,
                    ItemUtils.parseMaterial(toolSection.getString("MATERIAL", "STONE")),
                    toolSection.getString("NAME", type.getDisplayName()),
                    lore,
                    shopSection.getInt("SLOT", 0),
                    price,
                    parseCurrency(shopSection.getString("CURRENCY", Currency.SHARD.name())),
                    "",
                    true,
                    shopSection.getString("PERMISSION", ""),
                    shopSection.getInt("MIN-QUANTITY", 1),
                    shopSection.getInt("MAX-QUANTITY", 1),
                    shopSection.getInt("DEFAULT-QUANTITY", 1),
                    shopSection.getBoolean("HIDE-QUANTITY-BUTTONS", true),
                    type,
                    duration
            ));
        }
        return items;
    }

    public ShopRestriction getPurchaseRestriction(ShopItem item) {
        ConfigurationSection restrictions = plugin.getConfigManager().getMenus()
                .getConfigurationSection("CHECKOUT-MENU.AMOUNT-LIMITS");

        int minQuantity = 1;
        int maxQuantity = 64;
        int defaultQuantity = 1;
        boolean hideQuantityButtons = false;

        if (restrictions != null) {
            ConfigurationSection defaultSection = restrictions.getConfigurationSection("DEFAULT");
            if (defaultSection != null) {
                minQuantity = defaultSection.getInt("MINIMUM", minQuantity);
                maxQuantity = defaultSection.getInt("MAXIMUM", maxQuantity);
                defaultQuantity = defaultSection.getInt("DEFAULT_QUANTITY", defaultQuantity);
                hideQuantityButtons = defaultSection.getBoolean("HIDE-AMOUNT-BUTTONS", hideQuantityButtons);
            }

            if (item != null) {
                ConfigurationSection materialSection = restrictions.getConfigurationSection(item.material().name());
                if (materialSection != null) {
                    minQuantity = materialSection.getInt("MINIMUM", minQuantity);
                    maxQuantity = materialSection.getInt("MAXIMUM", maxQuantity);
                    defaultQuantity = materialSection.getInt("DEFAULT_QUANTITY", defaultQuantity);
                    hideQuantityButtons = materialSection.getBoolean("HIDE-AMOUNT-BUTTONS", hideQuantityButtons);
                }
            }
        }

        if (item != null) {
            if (item.minQuantity() > 0) {
                minQuantity = item.minQuantity();
            }
            if (item.maxQuantity() > 0) {
                maxQuantity = item.maxQuantity();
            }
            if (item.defaultQuantity() > 0) {
                defaultQuantity = item.defaultQuantity();
            }
            if (item.hideQuantityButtons() != null) {
                hideQuantityButtons = item.hideQuantityButtons();
            }
        }

        return new ShopRestriction(minQuantity, maxQuantity, defaultQuantity, hideQuantityButtons);
    }

    public PurchaseResult previewPurchase(Player player, ShopItem item, int amount) {
        return validatePurchase(player, item, amount);
    }

    /**
     * Process a shop purchase and return a rich result for menu feedback.
     */
    public PurchaseResult purchase(Player player, ShopItem item, int amount) {
        PurchaseResult preview = validatePurchase(player, item, amount);
        if (!preview.success()) {
            return preview;
        }

        PlayerData data = plugin.getPlayerDataManager().get(player);
        if (data == null) {
            return failPurchase(item, amount, preview.totalPrice(), PurchaseFailureReason.NO_PLAYER_DATA);
        }

        long shardCost = preview.currency() == Currency.SHARD ? Math.round(preview.totalPrice()) : 0L;
        if (preview.currency() == Currency.SHARD) {
            if (!data.removeShards(shardCost)) {
                return failPurchase(item, amount, preview.totalPrice(), PurchaseFailureReason.NO_SHARDS);
            }
        } else {
            var withdrawResult = plugin.getEconomyManager().withdraw(player, preview.totalPrice(), EconomyReason.SHOP_PURCHASE);
            if (!withdrawResult.success()) {
                return failPurchase(item, amount, preview.totalPrice(), PurchaseFailureReason.NO_MONEY);
            }
        }

        RewardDeliveryResult commandReward = deliverCommandReward(player, item, preview.quantity());
        if (!commandReward.success()) {
            refundPurchase(player, data, preview, shardCost);
            logRewardFailure(player, item, preview, commandReward);
            return failPurchase(item, preview.quantity(), preview.totalPrice(), PurchaseFailureReason.REWARD_FAILED);
        }

        RewardDeliveryResult itemReward = deliverItemReward(player, item, preview.quantity());
        if (!itemReward.success()) {
            refundPurchase(player, data, preview, shardCost);
            logRewardFailure(player, item, preview, itemReward);
            return failPurchase(item, preview.quantity(), preview.totalPrice(), PurchaseFailureReason.REWARD_FAILED);
        }

        if (preview.currency() != Currency.SHARD) {
            data.addMoneySpent(preview.totalPrice());
        }

        String itemName = item.displayName() != null && !item.displayName().isBlank()
                ? ColorUtils.strip(item.displayName())
                : plugin.getWorthManager().prettifyMaterial(item.material());
        String formattedPrice = preview.currency() == Currency.SHARD
                ? preview.totalPrice() + " Shards"
                : plugin.getCurrencyManager().formatMoney(preview.totalPrice());
        plugin.getPlayerLogsManager().log(
                player.getUniqueId(),
                player.getName(),
                "Shop",
                "SHOP_BUY",
                "Bought " + itemName + " x" + preview.quantity() + " for " + formattedPrice
        );

        return preview;
    }

    private RewardDeliveryResult deliverItemReward(Player player, ShopItem item, int quantity) {
        if (!shouldDeliverConfiguredItem(item)) {
            return RewardDeliveryResult.ok();
        }

        boolean dropIfFull = shouldDropItemsIfFull();

        if (item.isAmethystToolReward()) {
            if (!isAmethystRewardAvailable(item)) {
                return RewardDeliveryResult.failure("amethyst tools is disabled or the configured tool is unavailable.");
            }

            List<ItemStack> rewards = new ArrayList<>();
            for (int index = 0; index < quantity; index++) {
                ItemStack reward = plugin.getAmethystToolsManager().createTool(
                        item.amethystToolType(),
                        player.getUniqueId(),
                        item.amethystDurationSeconds(),
                        AmethystToolAppearance.fromShop(item.displayName(), item.lore(), item.enchantments())
                );
                if (reward == null) {
                    return RewardDeliveryResult.failure(
                            "failed to create amethyst tool reward: " + item.amethystToolType().name()
                    );
                }
                applyConfiguredItemExtras(reward, item);
                ItemUtils.setGlint(reward, item.glint());
                rewards.add(reward);
            }
            plugin.getWorthManager().stripStorageWorthDisplayForNativePickup(player);
            for (ItemStack reward : rewards) {
                Map<Integer, ItemStack> leftover = player.getInventory().addItem(reward);
                if (dropIfFull) {
                    leftover.values().forEach(left ->
                            player.getWorld().dropItemNaturally(player.getLocation(), left));
                }
            }
        } else {
            plugin.getWorthManager().stripStorageWorthDisplayForNativePickup(player);
            ItemStack stack = createPurchasedItem(item, quantity);
            Map<Integer, ItemStack> leftover = player.getInventory().addItem(stack);
            if (dropIfFull) {
                leftover.values().forEach(left ->
                        player.getWorld().dropItemNaturally(player.getLocation(), left));
            }
        }

        plugin.getWorthManager().syncWorthDisplay(player);
        player.updateInventory();
        return RewardDeliveryResult.ok();
    }

    private RewardDeliveryResult deliverCommandReward(Player player, ShopItem item, int quantity) {
        if (item == null || item.commands().isEmpty()) {
            return RewardDeliveryResult.ok();
        }

        for (String rawCommand : item.commands()) {
            ManagedSpawnerReward spawnerReward = parseManagedSpawnerReward(rawCommand);
            if (spawnerReward != null) {
                try {
                    var result = plugin.getSpawnerManager().giveSpawner(player, spawnerReward.typeKey(), quantity);
                    if (!result.success()) {
                        return RewardDeliveryResult.failure(result.message());
                    }
                    continue;
                } catch (RuntimeException exception) {
                    return RewardDeliveryResult.failure(
                            "managed spawner reward threw an exception: " + rawCommand,
                            exception
                    );
                }
            }

            ParsedShopCommand parsed = parseShopRewardCommand(rawCommand, player.getName(), quantity);
            if (parsed == null) {
                continue;
            }
            try {
                boolean dispatched = parsed.runAsPlayer()
                        ? plugin.getSpigotScheduler().dispatchPlayerCommand(player, parsed.command())
                        : plugin.getSpigotScheduler().dispatchConsoleCommand(parsed.command());
                if (!dispatched) {
                    return RewardDeliveryResult.failure("command returned false: " + parsed.command());
                }
            } catch (RuntimeException exception) {
                return RewardDeliveryResult.failure("command threw an exception: " + parsed.command(), exception);
            }
        }
        return RewardDeliveryResult.ok();
    }

    public static ParsedShopCommand parseShopRewardCommand(String rawCommand, String playerName, int quantity) {
        if (rawCommand == null || rawCommand.isBlank()) {
            return null;
        }
        String resolved = rawCommand.trim();
        if (playerName != null) {
            resolved = resolved
                    .replace("{username}", playerName)
                    .replace("%username%", playerName)
                    .replace("{player}", playerName)
                    .replace("%player%", playerName);
        }
        String amountText = String.valueOf(quantity);
        resolved = resolved
                .replace("{amount}", amountText)
                .replace("%amount%", amountText)
                .replace("{quantity}", amountText)
                .replace("%quantity%", amountText);

        boolean runAsPlayer = false;
        String lower = resolved.toLowerCase(Locale.ROOT);
        if (lower.startsWith("[player]")) {
            runAsPlayer = true;
            resolved = resolved.substring("[player]".length()).trim();
        } else if (lower.startsWith("[console]")) {
            resolved = resolved.substring("[console]".length()).trim();
        }
        if (resolved.startsWith("/")) {
            resolved = resolved.substring(1).trim();
        }
        if (resolved.isBlank()) {
            return null;
        }
        return new ParsedShopCommand(runAsPlayer, resolved);
    }

    private static ManagedSpawnerReward parseManagedSpawnerReward(String command) {
        if (command == null || command.isBlank()) {
            return null;
        }

        String normalized = command.trim();
        if (normalized.toLowerCase(Locale.ROOT).startsWith("[console]")) {
            normalized = normalized.substring("[console]".length()).trim();
        }
        if (normalized.startsWith("/")) {
            normalized = normalized.substring(1).trim();
        }

        String[] parts = normalized.split("\\s+");
        if (parts.length != 5
                || !parts[0].equalsIgnoreCase("spawner")
                || !parts[1].equalsIgnoreCase("give")
                || !isPlayerPlaceholder(parts[2])
                || !isAmountPlaceholder(parts[4])) {
            return null;
        }

        return new ManagedSpawnerReward(parts[3]);
    }

    static boolean isManagedSpawnerRewardCommand(String command) {
        return parseManagedSpawnerReward(command) != null;
    }

    static boolean shouldDeliverConfiguredItem(ShopItem item) {
        return item != null
                && item.giveItem()
                && item.commands().stream().noneMatch(ShopManager::isManagedSpawnerRewardCommand);
    }

    private static boolean isPlayerPlaceholder(String token) {
        return token != null
                && (token.equalsIgnoreCase("{username}")
                || token.equalsIgnoreCase("%username%")
                || token.equalsIgnoreCase("{player}")
                || token.equalsIgnoreCase("%player%"));
    }

    private static boolean isAmountPlaceholder(String token) {
        return token != null
                && (token.equalsIgnoreCase("{amount}")
                || token.equalsIgnoreCase("%amount%")
                || token.equalsIgnoreCase("{quantity}")
                || token.equalsIgnoreCase("%quantity%"));
    }

    private void refundPurchase(Player player, PlayerData data, PurchaseResult purchase, long shardCost) {
        if (purchase.currency() == Currency.SHARD) {
            data.addShards(shardCost);
            return;
        }

        var refundResult = plugin.getEconomyManager().deposit(player, purchase.totalPrice(), EconomyReason.SHOP_REFUND);
        if (!refundResult.success()) {
            plugin.getLogger().warning("[ShopManager] Failed to refund shop purchase for "
                    + player.getName() + " after reward delivery failed.");
        }
    }

    private void logRewardFailure(
            Player player,
            ShopItem item,
            PurchaseResult purchase,
            RewardDeliveryResult result
    ) {
        String message = "[shopmanager] failed to deliver shop reward for "
                + player.getName()
                + " item=" + (item == null ? "unknown" : item.key())
                + " quantity=" + purchase.quantity()
                + " price=" + purchase.totalPrice()
                + " currency=" + purchase.currency()
                + " reason=" + ColorUtils.strip(result.message());
        if (result.throwable() != null) {
            plugin.getLogger().log(Level.WARNING, message, result.throwable());
        } else {
            plugin.getLogger().warning(message);
        }
    }

    private PurchaseResult validatePurchase(Player player, ShopItem item, int amount) {
        if (player == null || item == null) {
            return failPurchase(item, amount, 0, PurchaseFailureReason.INVALID_ITEM);
        }

        ShopRestriction restriction = getPurchaseRestriction(item);
        if (amount < restriction.minQuantity() || amount > restriction.maxQuantity()) {
            return failPurchase(item, amount, item.pricePerUnit() * Math.max(1, amount), PurchaseFailureReason.INVALID_QUANTITY);
        }

        if (item.permission() != null && !item.permission().isBlank() && !PermissionUtils.has(player, item.permission())) {
            return failPurchase(item, amount, item.pricePerUnit() * amount, PurchaseFailureReason.NO_PERMISSION);
        }

        if (item.pricePerUnit() < 0) {
            return failPurchase(item, amount, 0, PurchaseFailureReason.INVALID_ITEM);
        }

        if (item.isAmethystToolReward() && !isAmethystRewardAvailable(item)) {
            return failPurchase(item, amount, item.pricePerUnit() * amount, PurchaseFailureReason.INVALID_ITEM);
        }

        if (!shouldDropItemsIfFull() && shouldDeliverConfiguredItem(item)) {
            if (!canFitPurchasedItem(player, item, amount)) {
                return failPurchase(item, amount, item.pricePerUnit() * amount, PurchaseFailureReason.INVENTORY_FULL);
            }
        }

        PlayerData data = plugin.getPlayerDataManager().get(player);
        if (data == null) {
            return failPurchase(item, amount, item.pricePerUnit() * amount, PurchaseFailureReason.NO_PLAYER_DATA);
        }

        double totalPrice = item.pricePerUnit() * amount;
        if (item.currency() == Currency.SHARD) {
            long shardCost = Math.round(totalPrice);
            if (!data.hasShards(shardCost)) {
                return failPurchase(item, amount, totalPrice, PurchaseFailureReason.NO_SHARDS);
            }
        } else if (!plugin.getEconomyManager().has(player, totalPrice)) {
            return failPurchase(item, amount, totalPrice, PurchaseFailureReason.NO_MONEY);
        }

        return new PurchaseResult(true, null, item, amount, totalPrice, item.currency());
    }

    private PurchaseResult failPurchase(ShopItem item, int quantity, double totalPrice, PurchaseFailureReason reason) {
        return new PurchaseResult(
                false,
                reason,
                item,
                Math.max(0, quantity),
                Math.max(0, totalPrice),
                item == null ? Currency.MONEY : item.currency()
        );
    }

    static Currency parseCurrency(String currencyName) {
        if (currencyName == null || currencyName.isBlank()) {
            return Currency.MONEY;
        }

        return "SHARD".equalsIgnoreCase(currencyName) || "SHARDS".equalsIgnoreCase(currencyName)
                ? Currency.SHARD
                : Currency.MONEY;
    }

    static String normalizeMenuSection(String rawMenuSection, String fallbackKey) {
        String raw = rawMenuSection == null || rawMenuSection.isBlank()
                ? fallbackKey + "-MENU"
                : rawMenuSection;
        String section = raw.replace("{", "").replace("}", "").trim().toUpperCase(Locale.US);
        // Shops from an older install still point their shard category at the page's old name.
        return "SHARD-MENU".equals(section) ? "SHARD-STORE" : section;
    }

    private ItemStack createPurchasedItem(ShopItem item, int amount) {
        return Viewer.call(null, () -> buildPurchasedItem(item, amount));
    }

    private ItemStack buildPurchasedItem(ShopItem item, int amount) {
        ItemStack custom = createCustomItem(item);
        if (custom != null) {
            custom.setAmount(Math.max(1, amount));
            return custom;
        }

        ItemStack stack = new ItemStack(item.material(), Math.max(1, amount));
        if (item.enchantments() != null && !item.enchantments().isEmpty()) {
            ItemUtils.addEnchantments(stack, item.enchantments());
        }
        if (item.glint() != null) {
            ItemUtils.setGlint(stack, item.glint());
        }
        applyConfiguredItemExtras(stack, item);
        if (shouldKeepShopIdentity(item)) {
            stack = ItemUtils.withDisplay(
                    stack,
                    item.displayName(),
                    AmethystToolAppearance.stripPriceLines(item.lore())
            );
            applyPurchasedDisplayFlags(stack, item);
        }
        return stack;
    }

    public ConfigurationSection findItemSection(ShopItem item) {
        if (item == null || plugin == null || plugin.getConfigManager() == null || plugin.getConfigManager().getShop() == null) {
            return null;
        }
        ConfigurationSection shop = plugin.getConfigManager().getShop();
        ConfigurationSection nested = shop.getConfigurationSection(item.menuSection() + ".ITEMS." + item.key());
        if (nested != null) {
            return nested;
        }
        return shop.getConfigurationSection(item.menuSection() + "." + item.key());
    }

    private static final Set<String> NON_PAGE_ROOT_SECTIONS = Set.of(
            "SETTINGS",
            "CATEGORIES",
            "RETURN-BUTTON",
            "SHOP-GUI",
            "QUICK-BUY",
            "YOUR-ITEMS",
            "INSERT-ITEM",
            "CONFIRM-LISTING",
            "TRANSACTIONS"
    );

    public List<String> getEditableShopTargets() {
        FileConfiguration shop = plugin.getConfigManager().getOriginalShop();
        if (shop == null) {
            return List.of();
        }
        List<String> targets = new ArrayList<>();
        ConfigurationSection categories = shop.getConfigurationSection("CATEGORIES");
        if (categories != null) {
            for (String key : categories.getKeys(false)) {
                if (!CATEGORY_META_KEYS.contains(key.toUpperCase(Locale.US))
                        && categories.isConfigurationSection(key)) {
                    targets.add(key);
                }
            }
        }
        for (String root : shop.getKeys(false)) {
            if (!NON_PAGE_ROOT_SECTIONS.contains(root.toUpperCase(Locale.US))
                    && shop.isConfigurationSection(root)
                    && targets.stream().noneMatch(existing -> existing.equalsIgnoreCase(root))) {
                targets.add(root);
            }
        }
        return List.copyOf(targets);
    }

    public List<String> getItemKeys(String categoryOrPage) {
        FileConfiguration shop = plugin.getConfigManager().getOriginalShop();
        String pageSection = resolveCategoryMenuSection(shop, categoryOrPage);
        if (shop == null || pageSection == null) {
            return List.of();
        }
        ConfigurationSection page = shop.getConfigurationSection(pageSection);
        if (page == null) {
            return List.of();
        }
        ConfigurationSection itemsSection = page.getConfigurationSection("ITEMS");
        ConfigurationSection source = itemsSection != null ? itemsSection : page;
        List<String> keys = new ArrayList<>();
        for (String key : source.getKeys(false)) {
            if (source == page && MENU_META_KEYS.contains(key.toUpperCase(Locale.US))) {
                continue;
            }
            if (source.isConfigurationSection(key)) {
                keys.add(key);
            }
        }
        return List.copyOf(keys);
    }

    public String resolveCategoryMenuSection(String categoryOrPage) {
        return resolveCategoryMenuSection(plugin.getConfigManager().getOriginalShop(), categoryOrPage);
    }

    static String resolveCategoryMenuSection(ConfigurationSection shop, String categoryOrPage) {
        if (shop == null || categoryOrPage == null || categoryOrPage.isBlank()) {
            return null;
        }
        String query = categoryOrPage.trim();
        ConfigurationSection categories = shop.getConfigurationSection("CATEGORIES");
        if (categories != null) {
            for (String key : categories.getKeys(false)) {
                if (CATEGORY_META_KEYS.contains(key.toUpperCase(Locale.US))
                        || !categories.isConfigurationSection(key)) {
                    continue;
                }
                if (key.equalsIgnoreCase(query)) {
                    ConfigurationSection category = categories.getConfigurationSection(key);
                    String normalized = normalizeMenuSection(
                            category == null ? null : category.getString("OPENS-PAGE"),
                            key
                    );
                    String existing = findRootSectionIgnoreCase(shop, normalized);
                    return existing != null ? existing : normalized;
                }
            }
        }

        String direct = findRootSectionIgnoreCase(shop, query);
        if (direct != null && !NON_PAGE_ROOT_SECTIONS.contains(direct.toUpperCase(Locale.US))) {
            return direct;
        }
        return null;
    }

    private static String findRootSectionIgnoreCase(ConfigurationSection shop, String target) {
        if (shop == null || target == null || target.isBlank()) {
            return null;
        }
        for (String key : shop.getKeys(false)) {
            if (key.equalsIgnoreCase(target) && shop.isConfigurationSection(key)) {
                return key;
            }
        }
        return null;
    }

    public ShopEditResult addHandItemToShop(
            Player player,
            String categoryOrPage,
            double unitPrice,
            Integer requestedSlot,
            Integer requestedPage,
            Currency requestedCurrency
    ) {
        if (player == null) {
            return new ShopEditResult(false, "&cOnly players can add a held item to the shop.");
        }
        ItemStack held = player.getInventory().getItemInMainHand();
        if (held == null || held.getType().isAir()) {
            return new ShopEditResult(false, "&cHold the item you want to add in your main hand.");
        }

        ItemStack cleaned = stripWorthDisplay(held.clone());
        ItemStack storedItem = cleaned != null ? cleaned.clone() : held.clone();
        storedItem.setAmount(1);

        if (plugin.getCrashProtectionManager() != null) {
            CrashProtectionManager.ValidationResult safety = plugin.getCrashProtectionManager()
                    .validateForStorage(storedItem, CrashProtectionManager.Context.SHOP);
            if (!safety.allowed()) {
                plugin.getCrashProtectionManager().logBlockedItem(
                        "shop " + categoryOrPage,
                        storedItem,
                        CrashProtectionManager.Context.SHOP,
                        safety
                );
                return new ShopEditResult(false, plugin.getConfigManager().getMessageOrDefault(
                        "CRASH_PROTECTION.ITEM_BLOCKED",
                        "&cThat item cannot be used here because its data looks unsafe. &7Context: &f{context}&7. Reason: &f{reason}",
                        "{context}", CrashProtectionManager.Context.SHOP.displayName(),
                        "{reason}", safety.reason()
                ));
            }
        }

        String serializedItemData;
        try {
            serializedItemData = ItemSerializationUtils.serialize(storedItem);
        } catch (IOException exception) {
            plugin.getLogger().log(Level.WARNING, "Failed to serialize held shop item", exception);
            return new ShopEditResult(false, "&cFailed to serialize the held item for shop.yml.");
        }

        FileConfiguration shopConfig = plugin.getConfigManager().getOriginalShop();
        ShopEditResult written = writeItemToShopConfig(
                shopConfig,
                categoryOrPage,
                storedItem,
                serializedItemData,
                unitPrice,
                requestedSlot,
                requestedPage,
                requestedCurrency
        );
        if (!written.success()) {
            return written;
        }
        if (!plugin.getConfigManager().saveShop()) {
            return new ShopEditResult(false, "&cFailed to save shop.yml while adding that item.");
        }
        reload();
        return written;
    }

    static ShopEditResult writeItemToShopConfig(
            FileConfiguration shopConfig,
            String categoryOrPage,
            ItemStack item,
            String serializedItemData,
            double unitPrice,
            Integer requestedSlot,
            Integer requestedPage,
            Currency requestedCurrency
    ) {
        if (shopConfig == null || item == null || item.getType().isAir()) {
            return new ShopEditResult(false, "&cHold a valid item in your main hand.");
        }
        if (!Double.isFinite(unitPrice) || unitPrice < 0D) {
            return new ShopEditResult(false, "&cPrice must be a valid number of 0 or higher.");
        }

        String pageName = resolveCategoryMenuSection(shopConfig, categoryOrPage);
        if (pageName == null || !shopConfig.isConfigurationSection(pageName)) {
            return new ShopEditResult(false, "&cUnknown shop category or page &f" + categoryOrPage
                    + "&c. Create one first with &e/shop addpage <name> [size]&c.");
        }

        ConfigurationSection pageSec = shopConfig.getConfigurationSection(pageName);
        int size = normalizeShopSize(pageSec.getInt("SIZE", "SHARD-STORE".equalsIgnoreCase(pageName) ? 54 : 27));
        boolean useNestedItems = !"SHARD-STORE".equalsIgnoreCase(pageName) || pageSec.isConfigurationSection("ITEMS");
        ConfigurationSection itemsRoot = useNestedItems
                ? (pageSec.isConfigurationSection("ITEMS") ? pageSec.getConfigurationSection("ITEMS") : pageSec.createSection("ITEMS"))
                : pageSec;

        Set<String> occupiedSlots = new HashSet<>();
        boolean pageUsesExplicitPages = pageSec.getInt("PAGES", 0) > 1;
        for (String existingKey : itemsRoot.getKeys(false)) {
            if (itemsRoot == pageSec && MENU_META_KEYS.contains(existingKey.toUpperCase(Locale.US))) {
                continue;
            }
            ConfigurationSection existing = itemsRoot.getConfigurationSection(existingKey);
            if (existing == null || !existing.contains("MATERIAL")) {
                continue;
            }
            int existingPage = existing.contains("PAGE") ? Math.max(1, existing.getInt("PAGE", 1)) : 1;
            if (existing.contains("PAGE")) {
                pageUsesExplicitPages = true;
            }
            occupiedSlots.add(existingPage + ":" + existing.getInt("SLOT", 0));
        }

        int resolvedPage = requestedPage != null ? Math.max(1, requestedPage) : 1;
        int resolvedSlot;
        if (requestedSlot != null) {
            if (requestedSlot < 0 || requestedSlot >= size) {
                return new ShopEditResult(false, "&cSlot must be between &f0&c and &f" + (size - 1) + "&c for &f" + pageName + "&c.");
            }
            resolvedSlot = requestedSlot;
        } else {
            Set<Integer> reserved = collectReservedPageSlots(pageName, pageSec, size);
            int[] auto = findNextFreeSlot(size, resolvedPage, reserved, occupiedSlots);
            if (auto == null) {
                return new ShopEditResult(false, "&cNo open content slots are available in &f" + pageName + "&c.");
            }
            resolvedPage = auto[0];
            resolvedSlot = auto[1];
        }

        String itemKey = nextUniqueKey(itemsRoot, item.getType().name());
        ConfigurationSection target = itemsRoot.createSection(itemKey);
        Currency currency = requestedCurrency != null
                ? requestedCurrency
                : parseCurrency(pageSec.getString("CURRENCY", "MONEY"));

        ItemMeta meta = item.getItemMeta();
        boolean hasCustomDisplay = meta != null && (meta.hasDisplayName() || (meta.hasLore() && meta.getLore() != null && !meta.getLore().isEmpty()));
        String displayName = (meta != null && meta.hasDisplayName() && meta.getDisplayName() != null)
                ? meta.getDisplayName().replace('\u00A7', '&')
                : "&f" + prettifyMaterialName(item.getType());

        target.set("MATERIAL", item.getType().name());
        target.set("DISPLAY-NAME", displayName);
        if (meta != null && meta.hasLore() && meta.getLore() != null && !meta.getLore().isEmpty()) {
            List<String> lore = meta.getLore().stream()
                    .filter(Objects::nonNull)
                    .map(line -> line.replace('\u00A7', '&'))
                    .toList();
            if (!lore.isEmpty()) {
                target.set("LORE", lore);
            }
        }
        List<String> enchantments = serializeItemEnchantments(item);
        if (!enchantments.isEmpty()) {
            target.set("ENCHANTMENTS", enchantments);
        }
        target.set("SLOT", resolvedSlot);
        if (resolvedPage > 1 || pageUsesExplicitPages || requestedPage != null) {
            target.set("PAGE", resolvedPage);
        }
        target.set("UNIT-PRICE", unitPrice);
        target.set("CURRENCY", currency.name());
        target.set("HAND-OVER-ITEM", true);
        if (hasCustomDisplay) {
            target.set("KEEP-DISPLAY", true);
        }
        if (serializedItemData != null && !serializedItemData.isBlank()) {
            target.set("ITEM-DATA", serializedItemData);
        }

        if (resolvedPage > 1 && pageSec.getInt("PAGES", 0) < resolvedPage) {
            pageSec.set("PAGES", resolvedPage);
        }

        String priceText = currency == Currency.SHARD
                ? Math.round(unitPrice) + " Shards"
                : "$" + NumberUtils.format(unitPrice);
        return new ShopEditResult(true, "&aAdded &f" + itemKey + "&a to &f" + pageName
                + "&a (page &f" + resolvedPage + "&a, slot &f" + resolvedSlot + "&a) for &e" + priceText + "&a.");
    }

    public ShopEditResult addShopPage(
            String rawName,
            int requestedSize,
            Integer requestedSlot,
            Integer requestedPage,
            Material iconMaterial,
            String iconDisplayName
    ) {
        FileConfiguration shopConfig = plugin.getConfigManager().getOriginalShop();
        ShopEditResult written = addShopPageToConfig(
                shopConfig,
                rawName,
                requestedSize,
                requestedSlot,
                requestedPage,
                iconMaterial,
                iconDisplayName
        );
        if (!written.success()) {
            return written;
        }
        if (!plugin.getConfigManager().saveShop()) {
            return new ShopEditResult(false, "&cFailed to save shop.yml while creating that page.");
        }
        reload();
        return written;
    }

    static ShopEditResult addShopPageToConfig(
            FileConfiguration shopConfig,
            String rawName,
            int requestedSize,
            Integer requestedSlot,
            Integer requestedPage,
            Material iconMaterial,
            String iconDisplayName
    ) {
        if (shopConfig == null || rawName == null || rawName.isBlank()) {
            return new ShopEditResult(false, "&cProvide a name for the new shop category page.");
        }
        if (!isValidChestSize(requestedSize)) {
            return new ShopEditResult(false, "&cGUI size must be 9, 18, 27, 36, 45, or 54.");
        }

        String sanitized = rawName.trim().toUpperCase(Locale.US).replaceAll("[^A-Z0-9_-]", "_");
        while (sanitized.startsWith("_") || sanitized.startsWith("-")) {
            sanitized = sanitized.substring(1);
        }
        if (sanitized.isEmpty()) {
            return new ShopEditResult(false, "&cPage name must contain letters or numbers.");
        }

        String categoryKey = sanitized.endsWith("-PAGE")
                ? sanitized.substring(0, sanitized.length() - "-PAGE".length())
                : sanitized.endsWith("_PAGE")
                ? sanitized.substring(0, sanitized.length() - "_PAGE".length())
                : sanitized;
        if (categoryKey.isEmpty() || CATEGORY_META_KEYS.contains(categoryKey)) {
            return new ShopEditResult(false, "&cThat name is reserved. Pick a different category name.");
        }
        String pageSection = categoryKey + "-PAGE";
        if (NON_PAGE_ROOT_SECTIONS.contains(pageSection)) {
            return new ShopEditResult(false, "&cThat page name is reserved.");
        }

        ConfigurationSection categories = shopConfig.getConfigurationSection("CATEGORIES");
        if (categories == null) {
            categories = shopConfig.createSection("CATEGORIES");
            categories.set("HUB-TITLE", "&8Shop");
            categories.set("HUB-SIZE", 27);
        }
        if (categories.isConfigurationSection(categoryKey) || shopConfig.isConfigurationSection(pageSection)) {
            return new ShopEditResult(false, "&cCategory &f" + categoryKey + "&c already exists in shop.yml.");
        }

        int hubSize = normalizeShopSize(categories.contains("HUB-SIZE")
                ? categories.getInt("HUB-SIZE", 27)
                : categories.getInt("SIZE", 27));

        Set<String> occupied = new HashSet<>();
        boolean hubUsesExplicitPages = categories.getInt("PAGES", 0) > 1;
        for (String existingKey : categories.getKeys(false)) {
            if (CATEGORY_META_KEYS.contains(existingKey.toUpperCase(Locale.US))
                    || !categories.isConfigurationSection(existingKey)) {
                continue;
            }
            ConfigurationSection existing = categories.getConfigurationSection(existingKey);
            int existingPage = existing.contains("PAGE") ? Math.max(1, existing.getInt("PAGE", 1)) : 1;
            if (existing.contains("PAGE")) {
                hubUsesExplicitPages = true;
            }
            occupied.add(existingPage + ":" + existing.getInt("SLOT", 0));
        }

        int resolvedPage = requestedPage != null ? Math.max(1, requestedPage) : 1;
        int resolvedSlot;
        if (requestedSlot != null) {
            if (requestedSlot < 0 || requestedSlot >= hubSize) {
                return new ShopEditResult(false, "&cCategory slot must be between &f0&c and &f" + (hubSize - 1) + "&c.");
            }
            resolvedSlot = requestedSlot;
        } else {
            Set<Integer> reserved = new HashSet<>();
            if (hubUsesExplicitPages || resolvedPage > 1) {
                reserved.add(categories.getInt("FIRST-PAGE-SLOT", hubSize - 8));
                reserved.add(categories.getInt("PREVIOUS-PAGE-SLOT", hubSize - 7));
                reserved.add(categories.getInt("PAGE-INFO-SLOT", hubSize - 5));
                reserved.add(categories.getInt("NEXT-PAGE-SLOT", hubSize - 3));
                reserved.add(categories.getInt("LAST-PAGE-SLOT", hubSize - 2));
            }
            int[] auto = findNextFreeSlot(hubSize, resolvedPage, reserved, occupied);
            if (auto == null) {
                return new ShopEditResult(false, "&cNo free slot available in the shop hub.");
            }
            resolvedPage = auto[0];
            resolvedSlot = auto[1];
        }

        Material material = (iconMaterial != null && !iconMaterial.isAir()) ? iconMaterial : Material.CHEST;
        String prettyTitle = prettifyKeyName(categoryKey);
        String displayName = (iconDisplayName != null && !iconDisplayName.isBlank())
                ? iconDisplayName.replace('\u00A7', '&')
                : "&f&l" + prettyTitle;

        ConfigurationSection catSec = categories.createSection(categoryKey);
        catSec.set("ENABLED", true);
        catSec.set("OPENS-PAGE", pageSection);
        catSec.set("MATERIAL", material.name());
        catSec.set("DISPLAY-NAME", displayName);
        catSec.set("SLOT", resolvedSlot);
        if (resolvedPage > 1 || hubUsesExplicitPages || requestedPage != null) {
            catSec.set("PAGE", resolvedPage);
        }
        catSec.set("LORE", List.of("", "&7Have a look inside"));

        if (categories.isList("ORDER")) {
            List<String> order = new ArrayList<>(categories.getStringList("ORDER"));
            if (order.stream().noneMatch(entry -> entry.equalsIgnoreCase(categoryKey))) {
                order.add(categoryKey);
                categories.set("ORDER", order);
            }
        }
        if (resolvedPage > 1 && categories.getInt("PAGES", 0) < resolvedPage) {
            categories.set("PAGES", resolvedPage);
        }

        ConfigurationSection newPage = shopConfig.createSection(pageSection);
        newPage.set("TITLE", "&8Shop: " + prettyTitle);
        newPage.set("SIZE", requestedSize);
        newPage.set("CURRENCY", Currency.MONEY.name());
        newPage.set("RETURN-BUTTON-SLOT", requestedSize - 9);
        newPage.createSection("ITEMS");

        return new ShopEditResult(true, "&aCreated shop category &f" + categoryKey + "&a (&f" + pageSection
                + "&a, size &f" + requestedSize + "&a) at hub page &f" + resolvedPage + "&a, slot &f" + resolvedSlot + "&a.");
    }

    public ShopEditResult setShopGuiSize(String target, int size) {
        FileConfiguration shopConfig = plugin.getConfigManager().getOriginalShop();
        ShopEditResult result = setShopGuiSizeInConfig(shopConfig, target, size);
        if (!result.success()) {
            return result;
        }
        if (!plugin.getConfigManager().saveShop()) {
            return new ShopEditResult(false, "&cFailed to save shop.yml while updating the GUI size.");
        }
        reload();
        return result;
    }

    static ShopEditResult setShopGuiSizeInConfig(FileConfiguration shopConfig, String target, int size) {
        if (shopConfig == null || target == null || target.isBlank()) {
            return new ShopEditResult(false, "&cSpecify 'hub' or a category name.");
        }
        if (!isValidChestSize(size)) {
            return new ShopEditResult(false, "&cGUI size must be 9, 18, 27, 36, 45, or 54.");
        }

        String trimmed = target.trim();
        if (trimmed.equalsIgnoreCase("hub")
                || trimmed.equalsIgnoreCase("main")
                || trimmed.equalsIgnoreCase("categories")) {
            ConfigurationSection categories = shopConfig.getConfigurationSection("CATEGORIES");
            if (categories == null) {
                categories = shopConfig.createSection("CATEGORIES");
                categories.set("HUB-TITLE", "&8Shop");
            }
            categories.set("HUB-SIZE", size);
            return new ShopEditResult(true, "&aSet the main shop GUI size to &f" + size + "&a slots.");
        }

        String pageName = resolveCategoryMenuSection(shopConfig, trimmed);
        if (pageName == null || !shopConfig.isConfigurationSection(pageName)) {
            return new ShopEditResult(false, "&cUnknown shop category or page &f" + trimmed + "&c.");
        }
        ConfigurationSection pageSec = shopConfig.getConfigurationSection(pageName);
        int oldSize = normalizeShopSize(pageSec.getInt("SIZE", 27));
        pageSec.set("SIZE", size);
        if (pageSec.contains("RETURN-BUTTON-SLOT") && pageSec.getInt("RETURN-BUTTON-SLOT") == oldSize - 9) {
            pageSec.set("RETURN-BUTTON-SLOT", size - 9);
        }
        return new ShopEditResult(true, "&aSet &f" + pageName + "&a GUI size to &f" + size + "&a slots.");
    }

    public ShopEditResult addCommandToItem(String categoryOrPage, String itemKey, String rawCommand) {
        FileConfiguration shopConfig = plugin.getConfigManager().getOriginalShop();
        ShopEditResult result = addCommandToItemInConfig(shopConfig, categoryOrPage, itemKey, rawCommand);
        if (!result.success()) {
            return result;
        }
        if (!plugin.getConfigManager().saveShop()) {
            return new ShopEditResult(false, "&cFailed to save shop.yml while adding the item command.");
        }
        reload();
        return result;
    }

    static ShopEditResult addCommandToItemInConfig(
            FileConfiguration shopConfig,
            String categoryOrPage,
            String itemKey,
            String rawCommand
    ) {
        if (shopConfig == null || rawCommand == null || rawCommand.isBlank()) {
            return new ShopEditResult(false, "&cProvide a command to attach to the item.");
        }
        String pageName = resolveCategoryMenuSection(shopConfig, categoryOrPage);
        if (pageName == null || !shopConfig.isConfigurationSection(pageName)) {
            return new ShopEditResult(false, "&cUnknown shop category or page &f" + categoryOrPage + "&c.");
        }
        ConfigurationSection pageSec = shopConfig.getConfigurationSection(pageName);
        ConfigurationSection itemsRoot = pageSec.isConfigurationSection("ITEMS")
                ? pageSec.getConfigurationSection("ITEMS")
                : pageSec;

        String matchedKey = null;
        for (String candidate : itemsRoot.getKeys(false)) {
            if (candidate.equalsIgnoreCase(itemKey) && itemsRoot.isConfigurationSection(candidate)) {
                matchedKey = candidate;
                break;
            }
        }
        if (matchedKey == null) {
            return new ShopEditResult(false, "&cItem &f" + itemKey + "&c was not found in &f" + pageName + "&c.");
        }

        ConfigurationSection itemSec = itemsRoot.getConfigurationSection(matchedKey);
        String trimmedCommand = rawCommand.trim();
        if (itemSec.isList("COMMANDS")) {
            List<String> commands = new ArrayList<>(itemSec.getStringList("COMMANDS"));
            commands.add(trimmedCommand);
            itemSec.set("COMMANDS", commands);
        } else {
            String existingSingle = itemSec.getString("COMMAND", "");
            if (existingSingle != null && !existingSingle.isBlank()) {
                itemSec.set("COMMAND", null);
                itemSec.set("COMMANDS", List.of(existingSingle.trim(), trimmedCommand));
            } else {
                itemSec.set("COMMAND", trimmedCommand);
            }
        }

        return new ShopEditResult(true, "&aAdded command &f" + trimmedCommand + "&a to &f" + matchedKey
                + "&a in &f" + pageName + "&a.");
    }

    public static boolean isValidChestSize(int size) {
        return size >= 9 && size <= 54 && size % 9 == 0;
    }

    private static int normalizeShopSize(int configuredSize) {
        if (configuredSize < 9) {
            return 27;
        }
        if (configuredSize > 54) {
            return 54;
        }
        return configuredSize - (configuredSize % 9);
    }

    private static Set<Integer> collectReservedPageSlots(String pageName, ConfigurationSection pageSec, int size) {
        Set<Integer> reserved = new HashSet<>();
        if ("SHARD-STORE".equalsIgnoreCase(pageName)) {
            reserved.add(pageSec.getInt("BUTTONS.BALANCE.SLOT", 49));
            reserved.add(pageSec.getInt("BUTTONS.RANKS.SLOT", 50));
            return reserved;
        }
        reserved.add(pageSec.getInt("RETURN-BUTTON-SLOT", size - 9));
        reserved.add(pageSec.getInt("FIRST-PAGE-SLOT", size - 8));
        reserved.add(pageSec.getInt("PREVIOUS-PAGE-SLOT", size - 7));
        reserved.add(pageSec.getInt("PAGE-INFO-SLOT", size - 5));
        reserved.add(pageSec.getInt("NEXT-PAGE-SLOT", size - 3));
        reserved.add(pageSec.getInt("LAST-PAGE-SLOT", size - 2));
        return reserved;
    }

    private static int[] findNextFreeSlot(int size, int startPage, Set<Integer> reserved, Set<String> occupied) {
        int usablePerPage = 0;
        for (int slot = 0; slot < size; slot++) {
            if (!reserved.contains(slot)) {
                usablePerPage++;
            }
        }
        if (usablePerPage == 0) {
            return null;
        }
        for (int page = Math.max(1, startPage); page <= startPage + 100; page++) {
            for (int slot = 0; slot < size; slot++) {
                if (!reserved.contains(slot) && !occupied.contains(page + ":" + slot)) {
                    return new int[]{page, slot};
                }
            }
        }
        return null;
    }

    private static String nextUniqueKey(ConfigurationSection parent, String baseKey) {
        if (parent == null || !parent.contains(baseKey)) {
            return baseKey;
        }
        int suffix = 2;
        while (parent.contains(baseKey + "_" + suffix)) {
            suffix++;
        }
        return baseKey + "_" + suffix;
    }

    private static List<String> serializeItemEnchantments(ItemStack item) {
        if (item == null) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        Map<org.bukkit.enchantments.Enchantment, Integer> enchants = new java.util.LinkedHashMap<>(item.getEnchantments());
        if (item.getType() == Material.ENCHANTED_BOOK && item.getItemMeta() instanceof EnchantmentStorageMeta storage) {
            enchants.putAll(storage.getStoredEnchants());
        }
        for (Map.Entry<org.bukkit.enchantments.Enchantment, Integer> entry : enchants.entrySet()) {
            if (entry.getKey() != null && entry.getKey().getKey() != null && entry.getValue() != null) {
                result.add(entry.getKey().getKey().getKey().toUpperCase(Locale.US) + ":" + entry.getValue());
            }
        }
        return result;
    }

    private static String prettifyMaterialName(Material material) {
        return prettifyKeyName(material == null ? "ITEM" : material.name());
    }

    private static String prettifyKeyName(String key) {
        if (key == null || key.isBlank()) {
            return "Item";
        }
        String[] parts = key.toLowerCase(Locale.US).split("[_\\-]+");
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            if (!builder.isEmpty()) {
                builder.append(' ');
            }
            builder.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return builder.isEmpty() ? key : builder.toString();
    }

    private boolean shouldKeepShopIdentity(ShopItem item) {
        ConfigurationSection section = findItemSection(item);
        return section != null && section.getBoolean("KEEP-DISPLAY", false);
    }

    private void applyConfiguredItemExtras(ItemStack stack, ShopItem item) {
        if (stack == null) {
            return;
        }
        ConfigurationSection section = findItemSection(item);
        ItemUtils.applyConfiguredPotion(stack, section);
    }

    private void applyPurchasedDisplayFlags(ItemStack stack, ShopItem item) {
        if (stack == null) {
            return;
        }
        ConfigurationSection section = findItemSection(item);
        boolean potion = stack.getType() == Material.POTION
                || stack.getType() == Material.SPLASH_POTION
                || stack.getType() == Material.LINGERING_POTION;
        ItemUtils.hideMenuNoise(stack, !potion);
        if (section != null && section.getBoolean("HIDE-ENCHANTS", false)) {
            ItemUtils.hideEnchantments(stack);
        }
    }

    /** What an item looks like in a menu: the way it is sold, with this lore below its name. */
    public ItemStack createDisplay(ShopItem item, List<String> lore) {
        ConfigurationSection section = findItemSection(item);
        boolean potion = item.material() == Material.POTION
                || item.material() == Material.SPLASH_POTION
                || item.material() == Material.LINGERING_POTION;

        ItemStack stack = createCustomItem(item);
        if (stack == null) {
            stack = ItemUtils.keepLinesWhole(new ItemStack(item.material()));
            if (item.enchantments() != null && !item.enchantments().isEmpty()) {
                ItemUtils.addEnchantments(stack, item.enchantments());
            }
            if (item.glint() != null) {
                ItemUtils.setGlint(stack, item.glint());
            }
        }
        ItemUtils.applyConfiguredPotion(stack, section);
        if (section != null && section.getBoolean("VANILLA-NAME", false)) {
            stack = ItemUtils.colorVanillaName(ItemUtils.withLore(stack, lore), section.getString("NAME-COLOR"));
        } else {
            stack = ItemUtils.withDisplay(stack, item.displayName(), lore);
        }
        ItemUtils.hideMenuNoise(stack, !potion);
        if (section != null && section.getBoolean("HIDE-ENCHANTS", false)) {
            ItemUtils.hideEnchantments(stack);
        }
        return stack;
    }

    /**
     * The exact item stored as ITEM-DATA, or null when the entry is a plain MATERIAL one.
     * Menus use this so the icon matches what the buyer actually receives.
     */
    public ItemStack createCustomItem(ShopItem item) {
        if (item == null || !item.hasCustomItemData()) {
            return null;
        }

        ItemStack cached = customItemCache.get(item.serializedItemData());
        if (cached != null) {
            return cached.clone();
        }

        try {
            ItemStack stored = ItemSerializationUtils.deserialize(item.serializedItemData());
            if (stored == null || stored.getType().isAir()) {
                return null;
            }
            customItemCache.put(item.serializedItemData(), stored.clone());
            return stored;
        } catch (IOException | ClassNotFoundException | IllegalArgumentException exception) {
            plugin.getLogger().log(Level.WARNING,
                    "Failed to read ITEM-DATA for shop item " + item.key() + " in " + item.menuSection(), exception);
            return null;
        }
    }

    private boolean canFitPurchasedItem(Player player, ShopItem item, int amount) {
        if (item.isAmethystToolReward()) {
            int emptySlots = 0;
            for (ItemStack current : player.getInventory().getStorageContents()) {
                if (current == null || current.getType().isAir()) {
                    emptySlots++;
                }
            }
            return emptySlots >= amount;
        }

        ItemStack simulated = createPurchasedItem(item, amount);
        ItemStack[] storage = player.getInventory().getStorageContents();
        int remaining = simulated.getAmount();
        ItemStack singleItem = simulated.clone();
        singleItem.setAmount(1);

        for (ItemStack current : storage) {
            if (current == null || current.getType().isAir()) {
                remaining -= simulated.getMaxStackSize();
            } else if (canStack(plugin.getWorthManager().stripWorthDisplay(current), singleItem)) {
                remaining -= Math.max(0, current.getMaxStackSize() - current.getAmount());
            }

            if (remaining <= 0) {
                return true;
            }
        }
        return remaining <= 0;
    }

    private boolean isAmethystRewardAvailable(ShopItem item) {
        return item != null
                && item.amethystToolType() != null
                && plugin.getAmethystToolsManager() != null
                && plugin.getAmethystToolsManager().isEnabled()
                && plugin.getAmethystToolsManager().getToolSection(item.amethystToolType()) != null;
    }

    private boolean canStack(ItemStack first, ItemStack second) {
        return first.isSimilar(second) && first.getAmount() < first.getMaxStackSize();
    }

    private void validateShopConfiguration() {
        validateAmethystShardShopConfiguration();
        ConfigurationSection shopConfig = plugin.getConfigManager().getShop();
        ConfigurationSection categoriesSection = shopConfig.getConfigurationSection("CATEGORIES");
        if (categoriesSection == null) {
            return;
        }

        Set<String> usedCategorySlots = new HashSet<>();
        for (ShopCategory category : loadCategories()) {
            int categoryPage = category.page() > 0 ? category.page() : 1;
            if (!usedCategorySlots.add(categoryPage + ":" + category.slot())) {
                plugin.getLogger().warning("Duplicate shop category slot detected at " + category.slot()
                        + " (page " + categoryPage + ") for category " + category.key() + ".");
            }

            if ((!category.hasCommands() || !category.menuSection().isBlank())
                    && shopConfig.getConfigurationSection(category.menuSection()) == null) {
                plugin.getLogger().warning("Shop category " + category.key()
                        + " points to missing menu section " + category.menuSection() + ".");
            }
        }

        for (ShopCategory category : loadCategories()) {
            if (category.menuSection().isBlank()) {
                continue;
            }
            Set<String> usedItemSlots = new HashSet<>();
            for (ShopItem item : loadMenuItems(category.menuSection())) {
                if (item.pricePerUnit() < 0) {
                    plugin.getLogger().warning("Shop item " + item.key() + " in " + category.menuSection()
                            + " has a negative unit-price.");
                }

                int itemPage = item.page() > 0 ? item.page() : 1;
                if (item.slot() >= 0 && !usedItemSlots.add(itemPage + ":" + item.slot())) {
                    plugin.getLogger().warning("Duplicate shop item slot detected at " + item.slot()
                            + " (page " + itemPage + ") in " + category.menuSection() + ".");
                }

                if (item.currency() == Currency.MONEY) {
                    double worth = getWorth(item.material());
                    if (worth > item.pricePerUnit()) {
                        plugin.getLogger().warning("Potential shop arbitrage detected for " + item.material().name()
                                + " in " + category.menuSection() + ": buy " + plugin.getCurrencyManager().formatMoney(item.pricePerUnit())
                                + " but worth " + plugin.getCurrencyManager().formatMoney(worth) + ".");
                    }
                }
            }
        }
    }

    private void validateAmethystShardShopConfiguration() {
        if (plugin.getAmethystToolsManager() == null) {
            return;
        }
        for (AmethystToolType type : AmethystToolType.values()) {
            ConfigurationSection toolSection = plugin.getAmethystToolsManager().getToolSection(type);
            ConfigurationSection shopSection = toolSection == null
                    ? null
                    : toolSection.getConfigurationSection("SHARD-SHOP");
            if (shopSection == null || !shopSection.getBoolean("ENABLED", false)) {
                continue;
            }
            double price = shopSection.getDouble("UNIT-PRICE", 0D);
            if (!Double.isFinite(price) || price <= 0D) {
                plugin.getLogger().warning("Amethyst tool " + type.name()
                        + " is enabled for /shardshop but unit-price is not greater than zero.");
            }
        }
    }

    public double getWorth(Material material) {
        return plugin.getWorthManager().getWorth(material);
    }

    public double getWorth(ItemStack item) {
        return plugin.getWorthManager().getWorth(item);
    }

    public void syncWorthDisplay(Player player) {
        plugin.getWorthManager().syncWorthDisplay(player);
    }

    public void clearWorthDisplay(Player player) {
        plugin.getWorthManager().clearWorthDisplay(player);
    }

    public void sanitizeInventory(Inventory inventory) {
        plugin.getWorthManager().sanitizeInventory(inventory);
    }

    public ItemStack stripWorthDisplay(ItemStack item) {
        return plugin.getWorthManager().stripWorthDisplay(item);
    }

    public String getWorthLoreLine(ItemStack item) {
        return plugin.getWorthManager().getWorthLoreLine(item);
    }

    private double findWorthRecursively(ConfigurationSection section, ItemStack item) {
        if (section == null || item == null || item.getType().isAir()) {
            return -1;
        }

        double directWorth = getDirectWorth(section, item);
        if (directWorth >= 0) {
            return directWorth;
        }

        for (String key : section.getKeys(false)) {
            if (!section.isConfigurationSection(key)) {
                continue;
            }

            double nestedWorth = findWorthRecursively(section.getConfigurationSection(key), item);
            if (nestedWorth >= 0) {
                return nestedWorth;
            }
        }
        return -1;
    }

    private double getDirectWorth(ConfigurationSection section, ItemStack item) {
        double specificWorth = resolveSpecificItemWorth(section, item);
        if (specificWorth >= 0) {
            return specificWorth;
        }

        String materialKey = item.getType().name();
        if (section.contains(materialKey) && !section.isConfigurationSection(materialKey)) {
            return section.getDouble(materialKey, -1);
        }
        return -1;
    }

    private double resolveSpecificItemWorth(ConfigurationSection section, ItemStack item) {
        if (item.getType() == Material.ENCHANTED_BOOK) {
            return resolveEnchantedBookWorth(section, item);
        }

        if (item.getItemMeta() instanceof PotionMeta meta) {
            return resolvePotionWorth(section, item.getType(), meta);
        }

        return -1;
    }

    private double resolveEnchantedBookWorth(ConfigurationSection section, ItemStack item) {
        if (!(item.getItemMeta() instanceof EnchantmentStorageMeta meta) || meta.getStoredEnchants().isEmpty()) {
            return -1;
        }

        double total = 0;
        boolean matched = false;
        for (var enchantmentEntry : meta.getStoredEnchants().entrySet()) {
            String enchantmentKey = enchantmentEntry.getKey().getKey().getKey()
                    .toUpperCase(Locale.US)
                    .replace('-', '_');
            String worthKey = item.getType().name() + ":" + enchantmentKey + ":" + enchantmentEntry.getValue();
            if (section.contains(worthKey) && !section.isConfigurationSection(worthKey)) {
                total += section.getDouble(worthKey, 0);
                matched = true;
            }
        }

        return matched ? total : -1;
    }

    private double resolvePotionWorth(ConfigurationSection section, Material material, PotionMeta meta) {
        PotionType potionType = meta.getBasePotionType();
        if (potionType == null) {
            return -1;
        }

        String potionKey = buildPotionWorthKey(material, potionType);
        if (potionKey == null || !section.contains(potionKey) || section.isConfigurationSection(potionKey)) {
            return -1;
        }

        return section.getDouble(potionKey, -1);
    }

    private String buildPotionWorthKey(Material material, PotionType potionType) {
        String potionName = potionType.name().toUpperCase(Locale.US);
        boolean upgraded = false;

        if (potionName.startsWith("STRONG_")) {
            potionName = potionName.substring("STRONG_".length());
            upgraded = true;
        } else if (potionName.startsWith("LONG_")) {
            potionName = potionName.substring("LONG_".length());
        }

        StringBuilder builder = new StringBuilder(material.name()).append(':').append(potionName);
        if (upgraded) {
            builder.append(":2");
        }
        return builder.toString();
    }

    public SellCategory getSellCategory(ItemStack item) {
        return plugin.getWorthManager().getSellCategory(item);
    }

    public Map<SellCategory, Double> getSellProgress(java.util.UUID uuid) {
        return plugin.getDatabaseManager().getSellProgress(uuid);
    }

    public SellProgressInfo getSellProgressInfo(java.util.UUID uuid, SellCategory category) {
        return getSellProgressInfo(getSellProgress(uuid), category);
    }

    public boolean isSellMultiplierEnabled() {
        if (plugin == null || plugin.getConfigManager() == null || plugin.getConfigManager().getMenus() == null) {
            return true;
        }
        return plugin.getConfigManager().getMenus().getBoolean("SELL-PROGRESS-MENU.ENABLED", true);
    }

    public SellProgressInfo getSellProgressInfo(Map<SellCategory, Double> progress, SellCategory category) {
        List<Long> levels = getSellProgressLevels();
        double earned = progress.getOrDefault(category, 0D);
        int completedLevels = getCompletedLevels(earned, levels);
        boolean maxed = completedLevels >= levels.size();
        boolean enabled = isSellMultiplierEnabled();
        double currentMultiplier = enabled ? 1.0 + (completedLevels * 0.1) : 1.0;
        double previousGoal = completedLevels <= 0 ? 0 : levels.get(completedLevels - 1);
        double nextGoal = maxed ? levels.get(levels.size() - 1) : levels.get(completedLevels);
        int percentage = calculateProgressPercentage(earned, previousGoal, nextGoal, maxed);

        return new SellProgressInfo(
                category,
                earned,
                completedLevels,
                currentMultiplier,
                !enabled ? "1.0x" : (maxed ? "MAX" : formatMultiplier(1.0 + ((completedLevels + 1) * 0.1))),
                previousGoal,
                nextGoal,
                percentage,
                buildProgressBar(percentage),
                maxed
        );
    }

    public double getCurrentSellMultiplier(Map<SellCategory, Double> progress, SellCategory category) {
        if (!isSellMultiplierEnabled()) {
            return 1.0;
        }
        return 1.0 + (getCompletedLevels(progress.getOrDefault(category, 0D), getSellProgressLevels()) * 0.1);
    }

    public SellResult sellInventoryContents(Player player, Inventory inventory, int startInclusive, int endExclusive) {
        return sellInventoryContents(
                player,
                inventory,
                startInclusive,
                endExclusive,
                EconomyReason.SELL_PAYOUT,
                true
        );
    }

    public SellResult sellInventoryContents(
            Player player,
            Inventory inventory,
            int startInclusive,
            int endExclusive,
            EconomyReason reason,
            boolean sendFeedback
    ) {
        return sellInventoryContents(player, inventory, startInclusive, endExclusive, item -> true, reason, sendFeedback);
    }

    /** Sells only the stacks that {@code takes} says yes to. */
    public SellResult sellInventoryContents(
            Player player,
            Inventory inventory,
            int startInclusive,
            int endExclusive,
            Predicate<ItemStack> takes,
            EconomyReason reason,
            boolean sendFeedback
    ) {
        if (player == null || inventory == null) {
            return emptySale();
        }

        PendingSale sale = createPendingSale(player);
        sale.takes = takes;
        int firstSlot = Math.max(0, startInclusive);
        int lastSlot = Math.min(inventory.getSize(), Math.max(firstSlot, endExclusive));
        BiConsumer<Integer, ItemStack> keep = (slot, left) -> inventory.setItem(firstSlot + slot, left);
        try {
            sellToServer(sellToOrders(player, sale, stacksOf(inventory, firstSlot, lastSlot, sale), keep), sale);
            return executeSale(player, sale, reason, sendFeedback, () -> sale.left.forEach(keep));
        } finally {
            giveOrDrop(player, sale.refused);
        }
    }

    /** Works out what the server pays for these and what stays of them. */
    private void sellToServer(ItemStack[] stacks, PendingSale sale) {
        for (int slot = 0; slot < stacks.length; slot++) {
            ItemStack item = stacks[slot];
            if (item == null || item.getType().isAir()) {
                continue;
            }
            WorthManager.Sale worth = plugin.getWorthManager().resolveSale(item, sale.expandContainers);
            double payout = collectSellWorthEntries(worth.entries(), sale);
            if (payout > 0) {
                sale.totalPayout += payout;
                sale.left.put(slot, worth.left());
            }
        }
    }

    /**
     * The shulker boxes among these stacks that the player wants to be asked about before what is in
     * them is sold. Empty if nobody pays for it anyway.
     */
    public List<ItemStack> shulkersToAskAbout(Player player, ItemStack[] stacks) {
        PlayerData data = plugin.getPlayerDataManager().get(player);
        if (data == null || !data.isAskBeforeSellingShulkers() || !data.isSellShulkersEnabled()) {
            return List.of();
        }
        ItemStack[] boxes = Arrays.stream(stacks).filter(ShopManager::isFullShulker).toArray(ItemStack[]::new);
        return boxes.length > 0 && previewSellWorth(player, boxes) > 0D ? List.of(boxes) : List.of();
    }

    /** The same for the main hand. */
    public List<ItemStack> heldShulkersToAskAbout(Player player) {
        return shulkersToAskAbout(player, new ItemStack[]{player.getInventory().getItemInMainHand()});
    }

    public static boolean isFullShulker(ItemStack item) {
        return ShulkerBoxSupport.isShulkerBox(item) && ItemContents.hasAny(item);
    }

    private PendingSale createPendingSale(Player player) {
        PendingSale sale = new PendingSale();
        sale.currentProgress.putAll(getSellProgress(player.getUniqueId()));
        var data = plugin.getPlayerDataManager().get(player);
        sale.expandContainers = data == null || data.isSellShulkersEnabled();
        return sale;
    }

    private static ItemStack[] stacksOf(Inventory inventory, int firstSlot, int lastSlot, PendingSale sale) {
        ItemStack[] stacks = new ItemStack[lastSlot - firstSlot];
        for (int slot = firstSlot; slot < lastSlot; slot++) {
            ItemStack item = inventory.getItem(slot);
            if (item != null && !item.getType().isAir() && sale.takes.test(item)) {
                stacks[slot - firstSlot] = item;
            }
        }
        return stacks;
    }

    private OrderMatching orderMatching() {
        OrdersManager orders = plugin.getOrdersManager();
        return orders != null && orders.matching().sellsToOrders() ? orders.matching() : null;
    }

    /**
     * First hands over what an order pays more for than the server. Only items the server buys as well,
     * so nothing leaves for one coin that would have stayed with the player.
     *
     * @param keep puts what is left of a stack back into its slot
     * @return what the server is offered after that
     */
    private ItemStack[] sellToOrders(
            Player player,
            PendingSale sale,
            ItemStack[] stacks,
            BiConsumer<Integer, ItemStack> keep
    ) {
        OrderMatching matching = orderMatching();
        if (matching == null) {
            return stacks;
        }
        OrderMatching.Plan plan = matching.planSale(
                player, stacks, sale.expandContainers, item -> serverPriceEach(item, sale));
        if (plan.isEmpty()) {
            return stacks;
        }
        for (int slot = 0; slot < stacks.length; slot++) {
            if (stacks[slot] != null) {
                keep.accept(slot, plan.left()[slot]);
            }
        }
        OrderMatching.Outcome outcome = matching.deliver(player, plan);
        sale.refused.addAll(outcome.refused());
        sale.orderPayout += outcome.paid();
        if (outcome.amount() > 0) {
            plugin.getPlayerLogsManager().log(player.getUniqueId(), player.getName(), "Shop", "SHOP_SELL",
                    "Sold " + outcome.amount() + " items to orders for "
                            + plugin.getCurrencyManager().formatMoney(outcome.paid()));
            player.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessageOrDefault(
                    "ORDERS.SOLD_TO_ORDERS",
                    "&7Orders pay more for &f{amount} &7of your items. You got &f{price} &7for them.",
                    "{amount}", String.valueOf(outcome.amount()),
                    "{price}", plugin.getCurrencyManager().formatMoney(outcome.paid()))));
        }
        return offeredToServer(stacks, plan.left());
    }

    /** What orders left over, without the boxes they emptied if the seller gets those back. */
    private ItemStack[] offeredToServer(ItemStack[] before, ItemStack[] left) {
        ItemStack[] offered = left.clone();
        for (int slot = 0; slot < left.length; slot++) {
            if (plugin.getWorthManager().isReturnedEmpty(before[slot], left[slot])) {
                offered[slot] = null;
            }
        }
        return offered;
    }

    /** What the server pays this player for one of these, 0 if it does not buy them. */
    private double serverPriceEach(ItemStack item, PendingSale sale) {
        ItemStack one = item.clone();
        one.setAmount(1);
        double price = 0D;
        for (WorthManager.SellWorthEntry entry : plugin.getWorthManager().resolveSellWorthEntries(one, false)) {
            price += entry.totalWorth() * getCurrentSellMultiplier(sale.currentProgress, entry.category());
        }
        return price;
    }

    /**
     * What the given inventory range is worth to this player right now, without selling
     * anything. The sell menu puts this on its confirm button.
     */
    public double previewSellWorth(Player player, Inventory inventory, int startInclusive, int endExclusive) {
        if (player == null || inventory == null) {
            return 0;
        }

        int firstSlot = Math.max(0, startInclusive);
        int lastSlot = Math.min(inventory.getSize(), Math.max(firstSlot, endExclusive));
        return previewSellWorth(player, stacksOf(inventory, firstSlot, lastSlot, new PendingSale()));
    }

    /** The same for these stacks. */
    public double previewSellWorth(Player player, ItemStack[] stacks) {
        PendingSale preview = createPendingSale(player);
        OrderMatching matching = orderMatching();
        if (matching != null) {
            OrderMatching.Plan plan = matching.previewSale(
                    player, stacks, preview.expandContainers, item -> serverPriceEach(item, preview));
            preview.orderPayout = plan.payout();
            stacks = offeredToServer(stacks, plan.left());
        }
        sellToServer(stacks, preview);
        return preview.orderPayout + preview.totalPayout;
    }

    private SellResult emptySale() {
        return new SellResult(SellStatus.NO_SELLABLE_ITEMS, 0, Set.of());
    }

    private SellResult failedSale() {
        return new SellResult(SellStatus.TRANSACTION_FAILED, 0, Set.of());
    }

    private SellResult executeSale(
            Player player,
            PendingSale sale,
            EconomyReason reason,
            boolean sendFeedback,
            Runnable removeSoldItems
    ) {
        if (sale.totalPayout <= 0) {
            return sale.orderPayout > 0 ? commitSale(player, sale, sendFeedback) : emptySale();
        }

        EconomyReason resolvedReason = reason == null ? EconomyReason.SELL_PAYOUT : reason;
        var depositResult = plugin.getEconomyManager().deposit(player, sale.totalPayout, resolvedReason);
        if (!depositResult.success()) {
            return failedSale();
        }

        removeSoldItems.run();
        return commitSale(player, sale, sendFeedback);
    }

    /** Sells up to {@code amount} of the item in the main hand and leaves the rest there. */
    public double sellHand(Player player, int amount) {
        ItemStack held = player.getInventory().getItemInMainHand();
        if (held == null || held.getType().isAir() || amount <= 0) {
            return 0;
        }
        int kept = held.getAmount() - Math.min(amount, held.getAmount());
        ItemStack sold = held.clone();
        sold.setAmount(held.getAmount() - kept);

        PendingSale sale = createPendingSale(player);
        ItemStack[] left = {sold};
        try {
            sellToServer(sellToOrders(player, sale, new ItemStack[]{sold}, (slot, rest) -> left[slot] = rest), sale);
            SellResult result = executeSale(player, sale, EconomyReason.SELL_PAYOUT, true,
                    () -> left[0] = sale.left.get(0));
            return result.hasSales() ? result.totalPayout() : 0;
        } finally {
            setHand(player, held, kept, left[0]);
            giveOrDrop(player, sale.refused);
        }
    }

    private void giveOrDrop(Player player, List<ItemStack> items) {
        if (!items.isEmpty()) {
            plugin.getOrdersManager().giveOrDrop(player, items);
        }
    }

    /** Puts back what is left of the part that was sold, together with the part that wasn't for sale. */
    private void setHand(Player player, ItemStack held, int kept, ItemStack left) {
        ItemStack rest = left;
        if (kept > 0) {
            rest = held.clone();
            rest.setAmount(kept);
            if (left != null && left.isSimilar(held)) {
                rest.setAmount(kept + left.getAmount());
            } else if (left != null) {
                giveOrDrop(player, List.of(left));
            }
        }
        player.getInventory().setItemInMainHand(rest);
    }

    public double sellInventory(Player player) {
        return sellInventory(player, item -> true);
    }

    /** Sells everything in the inventory that {@code takes} says yes to. */
    public double sellInventory(Player player, Predicate<ItemStack> takes) {
        SellResult result = sellInventoryContents(player, player.getInventory(), 0,
                player.getInventory().getContents().length, takes, EconomyReason.SELL_PAYOUT, true);
        return result.hasSales() ? result.totalPayout() : 0;
    }

    private double collectSellWorthEntries(List<WorthManager.SellWorthEntry> entries, PendingSale sale) {
        double totalPayout = 0;
        for (WorthManager.SellWorthEntry entry : entries) {
            double payout = entry.totalWorth() * getCurrentSellMultiplier(sale.currentProgress, entry.category());
            if (payout <= 0) {
                continue;
            }

            totalPayout += payout;
            sale.earnedByCategory.merge(entry.category(), entry.totalWorth(), Double::sum);
            sale.history.add(new PendingSellHistory(entry.material(), entry.amount(), payout));
        }
        return totalPayout;
    }

    private SellResult commitSale(Player player, PendingSale sale, boolean sendFeedback) {
        EnumSet<SellCategory> leveledUpCategories = EnumSet.noneOf(SellCategory.class);

        List<DatabaseManager.SellHistoryRecord> historyBatch = new ArrayList<>();
        List<DatabaseManager.PlayerLogRecord> logBatch = new ArrayList<>();
        long now = System.currentTimeMillis();

        for (PendingSellHistory historyEntry : sale.history) {
            historyBatch.add(new DatabaseManager.SellHistoryRecord(
                    player.getUniqueId(),
                    historyEntry.material().name(),
                    historyEntry.amount(),
                    historyEntry.payout(),
                    now
            ));
            String prettyName = plugin.getWorthManager().prettifyMaterial(historyEntry.material());
            logBatch.add(new DatabaseManager.PlayerLogRecord(
                    player.getUniqueId(),
                    player.getName(),
                    "Shop",
                    "SHOP_SELL",
                    "Sold " + prettyName + " x" + historyEntry.amount() + " for " + plugin.getCurrencyManager().formatMoney(historyEntry.payout()),
                    now
            ));
        }

        Map<SellCategory, Double> earnedCopy = new EnumMap<>(sale.earnedByCategory);
        boolean multipliersEnabled = isSellMultiplierEnabled();
        for (var entry : sale.earnedByCategory.entrySet()) {
            SellCategory category = entry.getKey();
            double before = sale.currentProgress.getOrDefault(category, 0D);
            double after = before + entry.getValue();
            if (multipliersEnabled
                    && getCompletedLevels(after, getSellProgressLevels())
                    > getCompletedLevels(before, getSellProgressLevels())) {
                leveledUpCategories.add(category);
            }

            sale.currentProgress.put(category, after);
        }

        plugin.getDatabaseManager().executeAsync(() -> {
            plugin.getDatabaseManager().addSellHistoryBatch(historyBatch);
            plugin.getDatabaseManager().addPlayerLogBatch(logBatch);
            if (multipliersEnabled) {
                for (var entry : earnedCopy.entrySet()) {
                    plugin.getDatabaseManager().addSellProgress(player.getUniqueId(), entry.getKey(), entry.getValue());
                }
            }
        });

        PlayerData data = plugin.getPlayerDataManager().get(player);
        if (data != null) {
            data.addMoneyMade(sale.totalPayout);
        }

        double earned = sale.totalPayout + sale.orderPayout;
        if (sendFeedback) {
            sendSellFeedback(player, earned);
        }
        if (earned > 0) {
            SoundUtils.play(player, plugin.getConfigManager().getSound("SELL.SUCCESS"));
        }
        if (!leveledUpCategories.isEmpty()) {
            SoundUtils.play(player, plugin.getConfigManager().getSound("SELL.TIER-UP"));
        }

        return new SellResult(
                SellStatus.SUCCESS,
                earned,
                leveledUpCategories.isEmpty() ? Set.of() : EnumSet.copyOf(leveledUpCategories)
        );
    }

    private void sendSellFeedback(Player player, double totalPayout) {
        String chatLine = saleText("SETTINGS.SALE-CHAT-MESSAGE", "", totalPayout);
        if (!chatLine.isBlank()) {
            player.sendMessage(ColorUtils.toComponent(chatLine, player));
        }
        showSaleAboveHotbar(player, totalPayout);
    }

    /** Shows what a sale paid above the hotbar. */
    public void showSaleAboveHotbar(Player player, double totalPayout) {
        PlayerSettingUtils.sendActionBar(plugin, player,
                saleText("SETTINGS.SALE-MESSAGE", "&a+{price_formatted}", totalPayout));
    }

    private String saleText(String path, String fallback, double totalPayout) {
        return applySellPricePlaceholders(
                plugin.getConfigManager().getConfig().getString(path, fallback),
                plugin.getCurrencyManager().formatCompactAmount(CurrencyManager.CurrencyType.MONEY, totalPayout),
                plugin.getCurrencyManager().formatMoney(totalPayout)
        );
    }

    public static String applySellPricePlaceholders(String text, String compactPrice, String formattedPrice) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        return text
                .replace("{price_formatted}", formattedPrice)
                .replace("%price_formatted%", formattedPrice)
                .replace("{price}", compactPrice)
                .replace("%price%", compactPrice);
    }

    public void sendPurchaseActionBar(Player player, String rawItemName, int amount, double price) {
        sendPurchaseActionBar(player, rawItemName, amount, price, Currency.MONEY);
    }

    public void sendPurchaseActionBar(Player player, String rawItemName, int amount, double price, Currency currency) {
        if (player == null) {
            return;
        }

        String template;
        if (currency == Currency.SHARD) {
            template = plugin.getConfigManager().getShop().getString(
                    "QUICK-BUY.ACTION-BAR-SHARDS",
                    "&fYours: {amount} {item} for &5{price} shards"
            );
        } else {
            String owned = plugin.getConfigManager().ownText("shop.yml", "QUICK-BUY.ACTIONBAR-TEXT");
            if (owned != null) {
                template = owned;
            } else {
                template = plugin.getConfigManager().getShop().getString("QUICK-BUY.ACTIONBAR-TEXT");
                if (template == null || template.isBlank()) {
                    template = plugin.getConfigManager().getMessageOrDefault(
                            "QUICK_BUY.ACTION_BAR",
                            "&fYours: {amount} {item} for &a$ &f{price}"
                    );
                }
            }
        }

        if (isDisabledMessageTemplate(template)) {
            return;
        }

        String msg = formatQuickBuyMessage(template, rawItemName, amount, price, currency, true);
        PlayerSettingUtils.sendActionBar(plugin, player, msg);
    }

    /**
     * Resolves the Quick Buy chat purchase message. Uses {@code QUICK-BUY.PURCHASE-MESSAGE} in
     * {@code shop.yml} when customized (including {@code ''} or {@code none} to disable it), and
     * falls back to {@code MESSAGES.QUICK_BUY.BOUGHT} in the active language file otherwise.
     *
     * @return the formatted chat line, or {@code null} when disabled
     */
    public String resolveQuickBuyPurchaseMessage(String rawItemName, int amount, double price) {
        String template = plugin.getConfigManager().ownText("shop.yml", "QUICK-BUY.PURCHASE-MESSAGE");
        if (template == null) {
            template = plugin.getConfigManager().getMessageOrDefault(
                    "QUICK_BUY.BOUGHT",
                    "&aPurchased &f{amount}x {item}&a for &f${price}&a!"
            );
        }
        if (isDisabledMessageTemplate(template)) {
            return null;
        }
        return formatQuickBuyMessage(template, rawItemName, amount, price, Currency.MONEY, false);
    }

    static boolean isDisabledMessageTemplate(String template) {
        return template == null
                || template.isBlank()
                || template.equalsIgnoreCase("none")
                || template.equalsIgnoreCase("disabled");
    }

    private String formatQuickBuyMessage(
            String template,
            String rawItemName,
            int amount,
            double price,
            Currency currency,
            boolean pluralizeItem
    ) {
        String cleanItemName = rawItemName != null ? ColorUtils.strip(rawItemName).trim() : "Item";
        String itemText = pluralizeItem ? formatPurchasedItemName(cleanItemName, amount) : cleanItemName;
        String nicePrice = NumberUtils.formatNice(price);
        String formattedPrice = currency == Currency.SHARD
                ? (long) price + " Shards"
                : plugin.getCurrencyManager().formatMoney(price);
        String rawPrice = NumberUtils.format(price);
        String primaryPrice = pluralizeItem ? nicePrice : rawPrice;

        return template
                .replace("{amount}", String.valueOf(amount))
                .replace("{quantity}", String.valueOf(amount))
                .replace("{item}", itemText)
                .replace("{item-name}", itemText)
                .replace("{item_name}", itemText)
                .replace("{item_singular}", cleanItemName)
                .replace("{price}", primaryPrice)
                .replace("{price_nice}", nicePrice)
                .replace("{price_formatted}", formattedPrice)
                .replace("{price_raw}", rawPrice);
    }

    public static String formatPurchasedItemName(String baseName, int amount) {
        if (baseName == null || baseName.isBlank()) {
            return "";
        }
        String clean = ColorUtils.strip(baseName).trim();
        if (amount <= 1) {
            return clean;
        }
        String lower = clean.toLowerCase(Locale.ROOT);
        if (lower.equals("obsidian") || lower.equals("glowstone") || lower.equals("elytra")
                || lower.equals("tnt") || lower.equals("glass") || lower.endsWith(" glass")
                || lower.endsWith(" wool") || lower.endsWith(" terracotta") || lower.endsWith(" concrete")
                || lower.endsWith(" sand") || lower.endsWith(" gravel") || lower.endsWith(" ice")
                || lower.endsWith(" air")) {
            return clean;
        }
        if (lower.contains(" of ")) {
            int ofIndex = clean.indexOf(" of ");
            String first = clean.substring(0, ofIndex);
            String rest = clean.substring(ofIndex);
            if (!first.toLowerCase(Locale.ROOT).endsWith("s")) {
                first = first + "s";
            }
            return first + rest;
        }
        if (lower.endsWith("s") || lower.endsWith("sh") || lower.endsWith("ch") || lower.endsWith("x") || lower.endsWith("z")) {
            return clean.endsWith("s") ? clean : clean + "es";
        }
        return clean + "s";
    }

    private List<Long> getSellProgressLevels() {
        List<Long> levels = plugin.getConfigManager().getMenus().getLongList("SELL-PROGRESS-MENU.LEVEL");
        if (!levels.isEmpty()) {
            return levels;
        }

        return List.of(20_000L, 75_000L, 200_000L, 500_000L);
    }

    private int getCompletedLevels(double earned, List<Long> levels) {
        int completed = 0;
        for (Long level : levels) {
            if (earned >= level) {
                completed++;
            } else {
                break;
            }
        }
        return completed;
    }

    private int calculateProgressPercentage(double earned, double previousGoal, double nextGoal, boolean maxed) {
        if (maxed || nextGoal <= previousGoal) {
            return 100;
        }

        double progress = (earned - previousGoal) / (nextGoal - previousGoal);
        return (int) Math.max(0, Math.min(100, Math.round(progress * 100)));
    }

    private String formatMultiplier(double multiplier) {
        return String.format(Locale.US, "%.1fx", multiplier);
    }

    private String buildProgressBar(int percentage) {
        String symbol = plugin.getConfigManager().getMenus()
                .getString("SELL-PROGRESS-MENU.BAR", "\u25A0");
        int filledSegments = (int) Math.round((percentage / 100.0) * MAX_MULTIPLIER_BAR_SEGMENTS);
        filledSegments = Math.max(0, Math.min(MAX_MULTIPLIER_BAR_SEGMENTS, filledSegments));

        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < MAX_MULTIPLIER_BAR_SEGMENTS; i++) {
            builder.append(i < filledSegments ? "&#6BF18D" : "&7").append(symbol);
        }
        return builder.toString();
    }
}
