package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.utils.PermissionUtils;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.menus.SpawnerMainMenu;
import com.bx.ultimateDonutSmp2.menus.SpawnerPanelMenu;
import com.bx.ultimateDonutSmp2.menus.SpawnerStorageMenu;
import com.bx.ultimateDonutSmp2.menus.SpawnerWorldListMenu;
import com.bx.ultimateDonutSmp2.models.EconomyReason;
import com.bx.ultimateDonutSmp2.models.PlayerData;
import com.bx.ultimateDonutSmp2.models.SellCategory;
import com.bx.ultimateDonutSmp2.models.SpawnerInstance;
import com.bx.ultimateDonutSmp2.models.SpawnerLootEntry;
import com.bx.ultimateDonutSmp2.models.SpawnerTypeDefinition;
import com.bx.ultimateDonutSmp2.models.WorthResult;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.ItemUtils;
import com.bx.ultimateDonutSmp2.utils.NumberUtils;
import com.bx.ultimateDonutSmp2.utils.Viewer;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.block.Hopper;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Level;

public class SpawnerManager {

    /** The storage counts in stacks of 64, whatever an item stacks to. */
    private static final int ITEMS_PER_STACK = 64;

    public static final String SILK_TOUCH_BYPASS_PERMISSION = "ultimatedonutsmp2.spawner.bypass";
    public static final String SILK_TOUCH_REQUIRED_MESSAGE = "&cYou need Silk Touch to break this spawner!";
    /** Vanilla spawner items stack to 64. A crouch break pays out one of these stacks. */
    static final int SPAWNER_ITEM_STACK_LIMIT = 64;

    public record ActionResult(boolean success, String message, int consumedAmount, boolean fullyDestroyed) {
        public ActionResult(boolean success, String message, int consumedAmount) {
            this(success, message, consumedAmount, true);
        }
        public ActionResult(boolean success, String message) {
            this(success, message, 0, true);
        }
    }

    public record SellLootResult(
            boolean success,
            String message,
            double payout,
            long soldItems
    ) {}

    public record WorldSummary(String worldName, int count) {}

    private final UltimateDonutSmp2 plugin;
    private final NamespacedKey spawnerItemMarkerKey;
    private final NamespacedKey spawnerItemTypeKey;
    private final NamespacedKey spawnerItemAmountKey;
    private final Object lock = new Object();
    private final Map<Long, SpawnerInstance> spawnersById = new LinkedHashMap<>();
    private final Map<String, Long> locationIndex = new HashMap<>();
    private final Map<String, LinkedHashSet<Long>> worldIndex = new HashMap<>();
    private final Map<String, Map<Long, LinkedHashSet<Long>>> chunkIndex = new HashMap<>();
    private final Map<String, SpawnerTypeDefinition> typeDefinitions = new LinkedHashMap<>();
    private final AtomicLong temporarySpawnerIdSequence = new AtomicLong(-1L);
    private final Set<Long> temporarySpawnerIds = new HashSet<>();
    private final Map<Long, List<SpawnerLootEntry>> pendingLootMap = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<UUID, SpawnerStorageMenu> openStorageMenus = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<UUID, SpawnerMainMenu> openMainMenus = new java.util.concurrent.ConcurrentHashMap<>();
    private boolean serverWipeMode;
    private boolean enabled;
    private boolean xpEnabled;
    private SpawnerInstance.AccessMode defaultAccessMode;
    private long generationIntervalSeconds;
    private boolean processOnlyLoadedChunks;
    private boolean requirePlayerNearby;
    private double playerNearbyRadius;
    static final int MAX_SPAWNERS_PER_GENERATION_PASS = 48;
    private int generationCursor;
    private long maxStackPerBlock;
    private long storageCapPerLootKey;
    /** Stacks that one spawner holds, or 0 when every kind of loot has a limit of its own. */
    private int storageStacksPerSpawner;
    private boolean dropOnBreakIfInventoryFull;
    private boolean allowSpawnerSteal;
    private boolean hopperExtractionEnabled;
    private int hopperExtractionAmountPerCycle;
    private boolean requireSilkTouch;
    private boolean cancelMobSpawn = true;
    private double defaultXpPerCycle;
    private int mainMenuSize;
    private String mainMenuFillerMaterial;
    private int storageSize;
    private int storageItemsPerPage;
    private int panelSize;
    private int worldListSize;
    private String soundOpenMenu;
    private String soundCollectLoot;
    private String soundDropLoot;
    private String soundCollectXp;
    private String soundSellConfirmOpen;
    private String soundSellSuccess;
    private String soundSellCancel;
    private String soundFilterOpen;
    private String soundFilterToggle;
    private String soundStack;

    public SpawnerManager(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
        this.spawnerItemMarkerKey = plugin.getKey("managed_spawner_item");
        this.spawnerItemTypeKey = plugin.getKey("managed_spawner_type");
        this.spawnerItemAmountKey = plugin.getKey("managed_spawner_amount");
        reload();
        loadPersistedSpawners();
    }

    public void reload() {
        FileConfiguration config = plugin.getConfigManager().getSpawners();
        enabled = config.getBoolean("SETTINGS.ENABLED", true);
        xpEnabled = config.getBoolean("SETTINGS.XP_ENABLED", true);
        defaultAccessMode = SpawnerInstance.AccessMode.fromString(
                config.getString("SETTINGS.ACCESS_MODE", "OWNER_ONLY"),
                SpawnerInstance.AccessMode.OWNER_ONLY
        );
        allowSpawnerSteal = config.getBoolean("SETTINGS.ALLOW_SPAWNER_STEAL",
                config.getBoolean("SETTINGS.ALLOW_STEAL",
                        config.getBoolean("SETTINGS.ALLOW_SPAWNER_STEALING", false)));
        generationIntervalSeconds = Math.max(1L, config.getLong("SETTINGS.GENERATION_INTERVAL_SECONDS", 5L));
        processOnlyLoadedChunks = config.getBoolean("SETTINGS.PROCESS_ONLY_LOADED_CHUNKS", true);
        requirePlayerNearby = config.getBoolean("SETTINGS.REQUIRE_PLAYER_NEARBY", false);
        playerNearbyRadius = Math.max(1D, config.getDouble("SETTINGS.PLAYER_NEARBY_RADIUS", 16D));
        maxStackPerBlock = Math.max(1L, config.getLong("SETTINGS.MAX_STACK_PER_BLOCK", 100_000L));
        storageCapPerLootKey = Math.max(1L, config.getLong("SETTINGS.STORAGE_CAP_PER_LOOT_KEY", 1_000_000L));
        storageStacksPerSpawner = Math.max(0, config.getInt("SETTINGS.STORAGE_STACKS_PER_SPAWNER", 0));
        dropOnBreakIfInventoryFull = config.getBoolean("SETTINGS.DROP_ON_BREAK_IF_INVENTORY_FULL", true);
        requireSilkTouch = config.getBoolean("SETTINGS.REQUIRE_SILK_TOUCH", true);
        cancelMobSpawn = config.getBoolean("SETTINGS.CANCEL_MOB_SPAWN", true);
        defaultXpPerCycle = Math.max(0.0, config.getDouble("SETTINGS.XP_PER_CYCLE", 3.7));
        hopperExtractionEnabled = config.getBoolean("SETTINGS.HOPPER_EXTRACTION.ENABLED", false);
        hopperExtractionAmountPerCycle = Math.max(1, config.getInt("SETTINGS.HOPPER_EXTRACTION.AMOUNT_PER_CYCLE", 64));
        mainMenuSize = normalizeSize(menuNumber("SPAWNER-MENUS.MAIN-MENU.SIZE", "GUI.MAIN_MENU.SIZE", 54));
        mainMenuFillerMaterial = menuText("SPAWNER-MENUS.MAIN-MENU.FILLER-MATERIAL", "GUI.MAIN_MENU.FILLER-MATERIAL", "AIR");
        storageSize = normalizeSize(menuNumber("SPAWNER-MENUS.STORAGE-MENU.SIZE", "GUI.STORAGE.SIZE", 54));
        storageItemsPerPage = Math.max(9, Math.min(storageSize - 9,
                menuNumber("SPAWNER-MENUS.STORAGE-MENU.ITEMS-PER-PAGE", "GUI.STORAGE.ITEMS_PER_PAGE", 45)));
        panelSize = normalizeSize(menuNumber("SPAWNER-MENUS.PANEL-MENU.SIZE", "GUI.PANEL.SIZE", 54));
        worldListSize = normalizeSize(menuNumber("SPAWNER-MENUS.WORLD-LIST-MENU.SIZE", "GUI.WORLD_LIST.SIZE", 27));
        FileConfiguration sounds = plugin.getConfigManager().getSounds();
        soundOpenMenu = sounds.getString("SPAWNERS.OPEN-MENU", "minecraft:block.chest.open|1.0|1.0");
        soundCollectLoot = sounds.getString("SPAWNERS.COLLECT-LOOT", "minecraft:entity.item.pickup|1.0|1.0");
        soundDropLoot = sounds.getString("SPAWNERS.DROP-LOOT", "minecraft:entity.item.pickup|1.0|1.2");
        soundCollectXp = sounds.getString("SPAWNERS.COLLECT-XP", "minecraft:entity.experience_orb.pickup|1.0|1.0");
        soundSellConfirmOpen = sounds.getString("SPAWNERS.SELL-CONFIRM-OPEN", "minecraft:ui.button.click|1.0|1.0");
        soundSellSuccess = sounds.getString("SPAWNERS.SELL-SUCCESS", "minecraft:entity.villager.yes|1.0|1.0");
        soundSellCancel = sounds.getString("SPAWNERS.SELL-CANCEL", "minecraft:ui.button.click|1.0|0.8");
        soundFilterOpen = sounds.getString("SPAWNERS.FILTER-OPEN", "minecraft:ui.button.click|1.0|1.2");
        soundFilterToggle = sounds.getString("SPAWNERS.FILTER-TOGGLE", "minecraft:ui.button.click|1.0|1.0");
        soundStack = sounds.getString("SPAWNERS.STACK", "minecraft:block.trial_spawner.place|1.0|1.0");
        loadTypeDefinitions(config);

        List<SpawnerInstance> copy;
        synchronized (lock) {
            copy = new ArrayList<>(spawnersById.values());
        }
        for (SpawnerInstance instance : copy) {
            syncSpawnerBlockState(instance);
        }
    }

    private void loadPersistedSpawners() {
        synchronized (lock) {
            spawnersById.clear();
            locationIndex.clear();
            worldIndex.clear();
            temporarySpawnerIds.clear();
        }

        Map<Long, List<SpawnerLootEntry>> lootBySpawnerId = plugin.getDatabaseManager().loadAllSpawnerLoot();
        for (SpawnerInstance instance : plugin.getDatabaseManager().loadAllSpawners()) {
            instance.setStoredLootEntries(lootBySpawnerId.get(instance.getId()));
            registerSpawner(instance);
            syncSpawnerBlockState(instance);
        }
    }

    private void loadTypeDefinitions(FileConfiguration config) {
        typeDefinitions.clear();

        ConfigurationSection typesSection = config.getConfigurationSection("TYPES");
        if (typesSection == null) {
            plugin.getLogger().warning("[SpawnerManager] No TYPES section found in spawners.yml.");
            return;
        }

        for (String rawKey : typesSection.getKeys(false)) {
            ConfigurationSection section = typesSection.getConfigurationSection(rawKey);
            if (section == null || !section.getBoolean("ENABLED", true)) {
                continue;
            }

            String key = rawKey.trim().toUpperCase(Locale.US);
            EntityType entityType;
            try {
                entityType = EntityType.valueOf(section.getString("ENTITY_TYPE", key).trim().toUpperCase(Locale.US));
            } catch (Exception exception) {
                plugin.getLogger().warning("[SpawnerManager] Invalid ENTITY_TYPE for spawner type " + key + ".");
                continue;
            }

            Material iconMaterial = ItemUtils.parseMaterial(section.getString("ICON_MATERIAL", "SPAWNER"));
            long baseItemsPerCycle = Math.max(1L, section.getLong("BASE_ITEMS_PER_CYCLE", 1L));
            double xpPerCycle = Math.max(0.0, section.getDouble("XP_PER_CYCLE", defaultXpPerCycle));
            List<SpawnerTypeDefinition.DropDefinition> drops = new ArrayList<>();
            ConfigurationSection dropsSection = section.getConfigurationSection("DROPS");
            if (dropsSection != null) {
                for (String dropKey : dropsSection.getKeys(false)) {
                    ConfigurationSection dropSection = dropsSection.getConfigurationSection(dropKey);
                    if (dropSection == null || !dropSection.getBoolean("ENABLED", true)) {
                        continue;
                    }

                    Material material = ItemUtils.parseMaterial(dropSection.getString("MATERIAL", "STONE"));
                    long min = Math.max(0L, dropSection.getLong("MIN", 0L));
                    long max = Math.max(min, dropSection.getLong("MAX", min));
                    double chance = Math.max(0D, Math.min(1D, dropSection.getDouble("CHANCE", 1D)));
                    drops.add(new SpawnerTypeDefinition.DropDefinition(dropKey.toUpperCase(Locale.US), material, min, max, chance));
                }
            }

            String headTexture = section.getString("HEAD_TEXTURE", null);
            typeDefinitions.put(key, new SpawnerTypeDefinition(
                    key,
                    section.getString("DISPLAY_NAME", "&e" + prettifyKey(key) + " Spawner"),
                    entityType,
                    iconMaterial,
                    baseItemsPerCycle,
                    xpPerCycle,
                    headTexture,
                    drops
            ));
        }
    }

    public boolean isEnabled() {
        return plugin.getFeatureManager().isEnabled(FeatureManager.Feature.SPAWNERS) && enabled;
    }

    public boolean isCancelMobSpawn() {
        return cancelMobSpawn;
    }

    public boolean isRequireSilkTouch() {
        return requireSilkTouch;
    }

    public boolean hasSilkTouchAccess(Player player) {
        if (player == null) {
            return false;
        }
        if (player.getGameMode() == GameMode.CREATIVE
                || PermissionUtils.has(player, SILK_TOUCH_BYPASS_PERMISSION)) {
            return true;
        }
        ItemStack heldTool = player.getInventory().getItemInMainHand();
        return heldTool != null
                && heldTool.getType().name().endsWith("_PICKAXE")
                && heldTool.containsEnchantment(org.bukkit.enchantments.Enchantment.SILK_TOUCH);
    }

    public boolean isXpEnabled() {
        return xpEnabled;
    }

    public long getStorageCapPerLootKey() {
        return storageCapPerLootKey;
    }

    /** In the language of the server for everybody, so the spawners of two players stack. */
    public ItemStack createSpawnerItem(String typeKey, long amount) {
        return Viewer.call(null, () -> buildSpawnerItem(typeKey, amount));
    }

    private ItemStack buildSpawnerItem(String typeKey, long amount) {
        SpawnerTypeDefinition definition = getTypeDefinition(typeKey);
        if (definition == null || amount <= 0L) {
            return null;
        }

        ItemStack item = new ItemStack(Material.SPAWNER);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }

        meta.setDisplayName(ColorUtils.toComponent(definition.displayName()));
        meta.setLore(ColorUtils.toComponentList(List.of(
                "&7Type: &f" + ColorUtils.strip(definition.displayName()),
                "",
                "&ePlace to create or stack this spawner."
        )));

        PersistentDataContainer container = meta.getPersistentDataContainer();
        container.set(spawnerItemMarkerKey, PersistentDataType.BYTE, (byte) 1);
        container.set(spawnerItemTypeKey, PersistentDataType.STRING, definition.key());
        applySpawnerStack(item, meta, amount);
        return item;
    }

    public void updateSpawnerItemAmount(ItemStack item, long newAmount) {
        if (item == null || item.getType().isAir()) {
            return;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }
        String typeKey = getSpawnerItemType(item);
        SpawnerTypeDefinition definition = getTypeDefinition(typeKey);
        if (definition == null) {
            return;
        }
        meta.setLore(Viewer.call(null, () -> ColorUtils.toComponentList(List.of(
                "&7Type: &f" + ColorUtils.strip(definition.displayName()),
                "",
                "&ePlace to create or stack this spawner."
        ))));
        applySpawnerStack(item, meta, newAmount);
    }

    /**
     * A stack of 64 or less is a normal item stack. Anything larger stays one item with the count
     * in the persistent tag, and that item must not stack or the tag would be counted twice.
     * The block-entity tag that {@link ItemMeta} copies off a spawner is cleared either way:
     * it makes the item unstackable, so a crouch break came back as one spawner with NBT.
     */
    private void applySpawnerStack(ItemStack item, ItemMeta meta, long amount) {
        clearCopiedSpawnerBlockState(meta);
        if (amount <= SPAWNER_ITEM_STACK_LIMIT) {
            meta.setMaxStackSize(SPAWNER_ITEM_STACK_LIMIT);
            meta.getPersistentDataContainer().set(spawnerItemAmountKey, PersistentDataType.LONG, 1L);
            item.setItemMeta(meta);
            item.setAmount((int) amount);
            return;
        }
        meta.setMaxStackSize(1);
        meta.getPersistentDataContainer().set(spawnerItemAmountKey, PersistentDataType.LONG, amount);
        item.setItemMeta(meta);
        item.setAmount(1);
    }

    /**
     * Paper copies the spawner's block entity onto the item. That tag is what shows up as one
     * spawner with NBT, and it stops the pile stacking. Spigot's {@link BlockStateMeta} does not
     * expose {@code clearBlockState}, so this only runs where the server actually has it.
     */
    private static void clearCopiedSpawnerBlockState(ItemMeta meta) {
        if (!(meta instanceof BlockStateMeta)) {
            return;
        }
        try {
            meta.getClass().getMethod("clearBlockState").invoke(meta);
        } catch (ReflectiveOperationException ignored) {
            // The stack size set in applySpawnerStack is what makes a crouch break a normal stack.
        }
    }

    static long breakAmountFor(boolean sneaking, long stackAmount) {
        if (stackAmount <= 0L) {
            return 0L;
        }
        if (!sneaking) {
            return 1L;
        }
        return Math.min(SPAWNER_ITEM_STACK_LIMIT, stackAmount);
    }

    private int spawnerRoom(Player player, ItemStack stack) {
        if (player == null || stack == null || stack.getType().isAir()) {
            return 0;
        }
        PlayerInventory inventory = player.getInventory();
        int max = Math.max(1, Math.min(SPAWNER_ITEM_STACK_LIMIT, stack.getMaxStackSize()));
        int room = 0;
        for (int slot = 0; slot < 36; slot++) {
            ItemStack current = inventory.getItem(slot);
            if (current == null || current.getType().isAir()) {
                room += max;
                continue;
            }
            if (!current.isSimilar(stack) || current.getAmount() >= max) {
                continue;
            }
            room += max - current.getAmount();
        }
        return room;
    }

    /**
     * @return how many of {@code stack} did not fit in the storage slots
     */
    private int giveSpawnerItem(Player player, ItemStack stack) {
        if (player == null || stack == null || stack.getType().isAir()) {
            return stack == null ? 0 : stack.getAmount();
        }
        PlayerInventory inventory = player.getInventory();
        int max = Math.max(1, Math.min(SPAWNER_ITEM_STACK_LIMIT, stack.getMaxStackSize()));
        int remaining = stack.getAmount();
        for (int slot = 0; slot < 36 && remaining > 0; slot++) {
            ItemStack current = inventory.getItem(slot);
            if (current == null || current.getType().isAir() || !current.isSimilar(stack)) {
                continue;
            }
            int space = max - current.getAmount();
            if (space <= 0) {
                continue;
            }
            int move = Math.min(space, remaining);
            current.setAmount(current.getAmount() + move);
            inventory.setItem(slot, current);
            remaining -= move;
        }
        for (int slot = 0; slot < 36 && remaining > 0; slot++) {
            ItemStack current = inventory.getItem(slot);
            if (current != null && !current.getType().isAir()) {
                continue;
            }
            int move = Math.min(max, remaining);
            ItemStack placed = stack.clone();
            placed.setAmount(move);
            inventory.setItem(slot, placed);
            remaining -= move;
        }
        return remaining;
    }

    public boolean isSpawnerItem(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return false;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }

        PersistentDataContainer container = meta.getPersistentDataContainer();
        Byte marker = container.get(spawnerItemMarkerKey, PersistentDataType.BYTE);
        return marker != null && marker == (byte) 1
                && container.has(spawnerItemTypeKey, PersistentDataType.STRING)
                && container.has(spawnerItemAmountKey, PersistentDataType.LONG);
    }

    public String getSpawnerItemType(ItemStack item) {
        if (!isSpawnerItem(item)) {
            return null;
        }

        ItemMeta meta = item.getItemMeta();
        return meta == null ? null : meta.getPersistentDataContainer().get(spawnerItemTypeKey, PersistentDataType.STRING);
    }

    public long getSpawnerItemBaseAmount(ItemStack item) {
        if (!isSpawnerItem(item)) {
            return 0L;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return 1L;
        }
        Long amount = meta.getPersistentDataContainer().get(spawnerItemAmountKey, PersistentDataType.LONG);
        return amount == null ? 1L : Math.max(1L, amount);
    }

    public long getSpawnerItemAmount(ItemStack item) {
        if (!isSpawnerItem(item)) {
            return 0L;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return 0L;
        }

        long baseAmount = getSpawnerItemBaseAmount(item);
        return baseAmount * item.getAmount();
    }

    public SpawnerTypeDefinition getTypeDefinition(String typeKey) {
        if (typeKey == null || typeKey.isBlank()) {
            return null;
        }
        return typeDefinitions.get(typeKey.trim().toUpperCase(Locale.US));
    }

    public Collection<SpawnerTypeDefinition> getTypeDefinitions() {
        return List.copyOf(typeDefinitions.values());
    }

    public String getTypeDisplayName(String typeKey) {
        SpawnerTypeDefinition definition = getTypeDefinition(typeKey);
        return definition == null ? "&espawner" : definition.displayName();
    }

    public String getPlainTypeDisplayName(String typeKey) {
        return ColorUtils.strip(getTypeDisplayName(typeKey));
    }

    public ActionResult giveSpawner(Player target, String typeKey, long amount) {
        if (!enabled) {
            return fail("&cspawner system is currently disabled.");
        }
        if (target == null) {
            return fail("&ctarget player must be online.");
        }
        if (amount <= 0L) {
            return fail("&cThe number of spawners has to be above zero.");
        }

        SpawnerTypeDefinition definition = getTypeDefinition(typeKey);
        if (definition == null) {
            return fail("&cunknown spawner type '&f" + typeKey + "&c'.");
        }

        long remaining = amount;
        while (remaining > 0) {
            int stackSize = (int) Math.min(64, remaining);
            ItemStack item = createSpawnerItem(definition.key(), stackSize);
            if (item == null) {
                return fail("&cfailed to create the spawner item.");
            }
            Map<Integer, ItemStack> leftovers = target.getInventory().addItem(item);
            leftovers.values().forEach(leftover -> target.getWorld().dropItemNaturally(target.getLocation(), leftover));
            remaining -= stackSize;
        }
        return ok("&aGave &f" + NumberUtils.format(amount) + "x " + ColorUtils.strip(definition.displayName()) + "&a to &f" + target.getName() + "&a.");
    }

    public ActionResult placeSpawner(Player player, Block block, ItemStack item) {
        if (!enabled) {
            return fail("&cspawner system is currently disabled.");
        }
        if (player == null || block == null || !isSpawnerItem(item)) {
            return fail("&cthat is not a managed spawner item.");
        }

        String typeKey = getSpawnerItemType(item);
        long baseAmount = getSpawnerItemBaseAmount(item);
        
        boolean stackAll = player.isSneaking();
        int quantity = stackAll ? item.getAmount() : 1;
        long amount = baseAmount * quantity;

        if (amount <= 0L) {
            return fail("&cthis spawner item has an invalid amount.");
        }
        if (amount > maxStackPerBlock) {
            return fail("&cthat spawner item exceeds the max stack per block (&f" + NumberUtils.format(maxStackPerBlock) + "&c).");
        }

        // Something new was just placed here, so the block an old record belongs to is gone.
        SpawnerInstance old = getSpawner(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
        if (isTemporarySpawner(old)) {
            return fail("&cthat block is already a managed spawner.");
        }
        if (old != null) {
            forgetSpawner(old);
        }

        SpawnerTypeDefinition definition = getTypeDefinition(typeKey);
        if (definition == null) {
            return fail("&cunknown spawner type '&f" + typeKey + "&c'.");
        }

        long now = System.currentTimeMillis();
        SpawnerInstance instance = new SpawnerInstance(
                0L,
                block.getWorld().getName(),
                block.getX(),
                block.getY(),
                block.getZ(),
                player.getUniqueId(),
                player.getName(),
                definition.key(),
                amount,
                defaultAccessMode,
                now,
                now,
                now
        );

        long id = plugin.getDatabaseManager().createSpawner(instance);
        if (id <= 0L) {
            return fail("&cfailed to save that spawner. please try again.");
        }

        instance.setId(id);
        registerSpawner(instance);

        String spawnerName = ColorUtils.strip(definition.displayName());
        plugin.getPlayerLogsManager().log(
                player.getUniqueId(),
                player.getName(),
                "Spawners",
                "SPAWNER_PLACE",
                "Placed " + instance.getStackAmount() + "x " + spawnerName + " spawner at "
                        + block.getWorld().getName() + " " + block.getX() + ", " + block.getY() + ", " + block.getZ()
        );

        plugin.getSpigotScheduler().runRegion(block.getLocation(), () -> {
            syncSpawnerBlockStateImmediate(instance);
        });

        return new ActionResult(
                true,
                LanguageManager.filledIn(
                        "&aplaced &f{1}x {2}&a.",
                        NumberUtils.format(instance.getStackAmount()), ColorUtils.strip(definition.displayName())),
                quantity
        );
    }

    public ActionResult createTemporarySpawner(Player owner, Block block, String typeKey, long amount, SpawnerInstance.AccessMode accessMode) {
        if (!enabled) {
            return fail("&cspawner system is currently disabled.");
        }
        if (owner == null || block == null) {
            return fail("&ctemporary spawner needs a player and block.");
        }
        if (getSpawner(block) != null) {
            return fail("&cthat block is already a managed spawner.");
        }

        SpawnerTypeDefinition definition = getTypeDefinition(typeKey);
        if (definition == null) {
            return fail("&cunknown spawner type '&f" + typeKey + "&c'.");
        }

        long now = System.currentTimeMillis();
        SpawnerInstance instance = new SpawnerInstance(
                temporarySpawnerIdSequence.getAndDecrement(),
                block.getWorld().getName(),
                block.getX(),
                block.getY(),
                block.getZ(),
                owner.getUniqueId(),
                owner.getName(),
                definition.key(),
                Math.max(1L, amount),
                accessMode == null ? SpawnerInstance.AccessMode.PUBLIC : accessMode,
                now,
                now,
                now
        );

        registerSpawner(instance);
        synchronized (lock) {
            temporarySpawnerIds.add(instance.getId());
        }
        syncSpawnerBlockStateImmediate(instance);
        return ok("&atemporary spawner registered.");
    }

    public boolean isTemporarySpawner(SpawnerInstance instance) {
        if (instance == null) {
            return false;
        }
        synchronized (lock) {
            return temporarySpawnerIds.contains(instance.getId());
        }
    }

    public boolean removeTemporarySpawner(Block block) {
        SpawnerInstance instance = getSpawner(block);
        if (!isTemporarySpawner(instance)) {
            return false;
        }

        unregisterSpawner(instance);
        synchronized (lock) {
            temporarySpawnerIds.remove(instance.getId());
        }
        return true;
    }

    public ActionResult stackSpawner(Player player, Block block, ItemStack item) {
        if (!enabled) {
            return fail("&cspawner system is currently disabled.");
        }
        SpawnerInstance existing = getSpawner(block);
        if (existing == null) {
            return fail("&cthat is not a managed spawner.");
        }
        if (isTemporarySpawner(existing)) {
            return fail("&ctemporary spawners cannot be stacked.");
        }
        if (!isSpawnerItem(item)) {
            return fail("&chold a managed spawner item to stack.");
        }
        if (!canModify(player, existing)) {
            return fail("&cyou do not own that spawner.");
        }

        String typeKey = Objects.requireNonNullElse(getSpawnerItemType(item), "");
        if (!existing.getMobTypeKey().equalsIgnoreCase(typeKey)) {
            return fail("&cyou can only stack the same spawner type onto this block.");
        }

        long baseAmount = getSpawnerItemBaseAmount(item);
        if (baseAmount <= 0L) {
            return fail("&cthat spawner item has an invalid amount.");
        }

        long remainingCapacity = maxStackPerBlock - existing.getStackAmount();
        if (remainingCapacity <= 0L) {
            return fail(LanguageManager.filledIn(
                    "&cthat spawner is already at the max stack per block (&f{1}&c).",
                    NumberUtils.format(maxStackPerBlock)));
        }

        boolean stackAll = player.isSneaking();
        long maxUnitsCanAdd = Math.max(1L, remainingCapacity / baseAmount);
        int quantity = stackAll ? (int) Math.min(item.getAmount(), maxUnitsCanAdd) : 1;
        long addAmount = baseAmount * quantity;

        if (addAmount <= 0L) {
            return fail("&cthat spawner item has an invalid amount.");
        }

        long targetAmount = existing.getStackAmount() + addAmount;
        if (targetAmount > maxStackPerBlock) {
            return fail(LanguageManager.filledIn(
                    "&cthat would exceed the max stack per block (&f{1}&c).",
                    NumberUtils.format(maxStackPerBlock)));
        }

        existing.setStackAmount(targetAmount);
        existing.setUpdatedAt(System.currentTimeMillis());
        saveSpawnerAsync(existing);
        plugin.getSpigotScheduler().runRegion(block.getLocation(), () -> {
            syncSpawnerBlockStateImmediate(existing);
        });

        return new ActionResult(true, LanguageManager.filledIn(
                "&aspawner stack updated to &f{1}&a.",
                NumberUtils.format(existing.getStackAmount())), quantity);
    }

    public SpawnerInstance getSpawner(Block block) {
        if (block == null) {
            return null;
        }
        SpawnerInstance instance =
                getSpawner(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
        if (instance == null || isTemporarySpawner(instance) || block.getType() == Material.SPAWNER) {
            return instance;
        }
        forgetSpawner(instance);
        return null;
    }

    /**
     * Drops the record of a spawner whose block is gone without a player breaking it, because of a
     * command, an editing plugin or a rollback (#440). The console keeps what was there.
     */
    private void forgetSpawner(SpawnerInstance instance) {
        unregisterSpawner(instance);
        deleteSpawnerAsync(instance.getId());
        plugin.getLogger().info("The block of " + instance.getStackAmount() + "x " + instance.getMobTypeKey()
                + " spawner owned by " + instance.getOwnerNameSnapshot() + " at " + instance.getWorld() + " "
                + instance.getX() + ", " + instance.getY() + ", " + instance.getZ()
                + " is gone, so it was taken off the list.");
    }

    public SpawnerInstance getSpawner(String world, int x, int y, int z) {
        synchronized (lock) {
            Long id = locationIndex.get(SpawnerInstance.buildLocationKey(world, x, y, z));
            return id == null ? null : spawnersById.get(id);
        }
    }

    public SpawnerInstance getSpawner(long spawnerId) {
        synchronized (lock) {
            return spawnersById.get(spawnerId);
        }
    }

    public Collection<SpawnerInstance> getAllSpawners() {
        synchronized (lock) {
            return List.copyOf(spawnersById.values());
        }
    }

    public List<SpawnerInstance> getSpawnersInWorld(String worldName) {
        synchronized (lock) {
            LinkedHashSet<Long> ids = worldIndex.get(worldName == null ? "" : worldName.toLowerCase(Locale.US));
            if (ids == null || ids.isEmpty()) {
                return List.of();
            }

            List<SpawnerInstance> spawners = new ArrayList<>();
            for (Long id : ids) {
                SpawnerInstance instance = spawnersById.get(id);
                if (instance != null) {
                    spawners.add(instance);
                }
            }
            spawners.sort(Comparator.comparingLong(SpawnerInstance::getStackAmount).reversed()
                    .thenComparingInt(SpawnerInstance::getX));
            return spawners;
        }
    }

    /**
     * Spawners within {@code radius} blocks of {@code loc}, unsorted. Hopper checks
     * used to copy and sort every spawner in the world on each call.
     */
    public List<SpawnerInstance> getSpawnersNear(Location loc, double radius) {
        if (loc == null || loc.getWorld() == null) {
            return List.of();
        }
        return getSpawnersNear(loc.getWorld().getName(), loc.getX(), loc.getY(), loc.getZ(), radius);
    }

    public List<SpawnerInstance> getSpawnersNear(String worldName, int x, int y, int z, double radius) {
        return getSpawnersNear(worldName, x + 0.5D, y + 0.5D, z + 0.5D, radius);
    }

    public List<SpawnerInstance> getSpawnersNear(String worldName, double x, double y, double z, double radius) {
        if (worldName == null || radius < 0D) {
            return List.of();
        }
        int chunkRadius = Math.max(0, ((int) Math.ceil(radius) + 15) / 16);
        int originChunkX = ((int) Math.floor(x)) >> 4;
        int originChunkZ = ((int) Math.floor(z)) >> 4;
        double radiusSquared = radius * radius;
        String worldKey = worldName.toLowerCase(Locale.US);
        List<SpawnerInstance> nearby = new ArrayList<>();
        synchronized (lock) {
            Map<Long, LinkedHashSet<Long>> chunks = chunkIndex.get(worldKey);
            if (chunks == null || chunks.isEmpty()) {
                return List.of();
            }
            for (int chunkX = originChunkX - chunkRadius; chunkX <= originChunkX + chunkRadius; chunkX++) {
                for (int chunkZ = originChunkZ - chunkRadius; chunkZ <= originChunkZ + chunkRadius; chunkZ++) {
                    LinkedHashSet<Long> ids = chunks.get(packChunkKey(chunkX, chunkZ));
                    if (ids == null || ids.isEmpty()) {
                        continue;
                    }
                    for (Long id : ids) {
                        SpawnerInstance instance = spawnersById.get(id);
                        if (instance == null) {
                            continue;
                        }
                        double dx = instance.getX() + 0.5D - x;
                        double dy = instance.getY() + 0.5D - y;
                        double dz = instance.getZ() + 0.5D - z;
                        if ((dx * dx) + (dy * dy) + (dz * dz) <= radiusSquared) {
                            nearby.add(instance);
                        }
                    }
                }
            }
        }
        return nearby;
    }

    public boolean isNearManagedSpawner(Location loc, double maxDistance) {
        if (loc == null || loc.getWorld() == null) {
            return false;
        }
        return !getSpawnersNear(loc, maxDistance).isEmpty();
    }

    public List<WorldSummary> getWorldSummaries() {
        List<WorldSummary> summaries = new ArrayList<>();
        for (World world : Bukkit.getWorlds()) {
            summaries.add(new WorldSummary(world.getName(), getSpawnersInWorld(world.getName()).size()));
        }
        summaries.sort(Comparator
                .comparingInt((WorldSummary summary) -> getWorldSortIndex(summary.worldName()))
                .thenComparing(summary -> describeWorld(summary.worldName()), String.CASE_INSENSITIVE_ORDER));
        return summaries;
    }

    public void playSound(Player player, String soundConfig) {
        if (player != null && soundConfig != null && !soundConfig.isBlank()) {
            com.bx.ultimateDonutSmp2.utils.SoundUtils.play(player, soundConfig);
        }
    }

    public void playOpenMenuSound(Player player) { playSound(player, soundOpenMenu); }
    public void playCollectLootSound(Player player) { playSound(player, soundCollectLoot); }
    public void playDropLootSound(Player player) { playSound(player, soundDropLoot); }
    public void playCollectXpSound(Player player) { playSound(player, soundCollectXp); }
    public void playSellConfirmOpenSound(Player player) { playSound(player, soundSellConfirmOpen); }
    public void playSellSuccessSound(Player player) { playSound(player, soundSellSuccess); }
    public void playSellCancelSound(Player player) { playSound(player, soundSellCancel); }
    public void playFilterOpenSound(Player player) { playSound(player, soundFilterOpen); }
    public void playFilterToggleSound(Player player) { playSound(player, soundFilterToggle); }

    public void playStackSound(Location location) {
        playStackSound(location, null);
    }

    public void playStackSound(Location location, Block block) {
        if (location == null) {
            return;
        }
        if (soundStack != null && !soundStack.isBlank()) {
            com.bx.ultimateDonutSmp2.utils.SoundUtils.play(location, soundStack);
        } else {
            World world = location.getWorld();
            if (world != null) {
                try {
                    world.playSound(location, Sound.BLOCK_TRIAL_SPAWNER_PLACE, SoundCategory.BLOCKS, 1.0f, 1.0f);
                } catch (Throwable ignored) {
                    try {
                        Sound placeSound = (block != null) ? block.getBlockData().getSoundGroup().getPlaceSound() : Sound.BLOCK_STONE_PLACE;
                        world.playSound(location, placeSound, SoundCategory.BLOCKS, 1.0f, 0.8f);
                    } catch (Throwable ignored2) {}
                }
            }
        }
    }

    public void playStackSound(Player player, Block block) {
        Location location = block != null
                ? block.getLocation().add(0.5, 0.5, 0.5)
                : (player != null ? player.getLocation() : null);
        playStackSound(location, block);
    }

    public void openStorage(Player player, SpawnerInstance instance, int page) {
        if (player == null || instance == null) {
            return;
        }
        playOpenMenuSound(player);
        new SpawnerStorageMenu(plugin, instance.getId(), page).open(player);
    }

    public void openMainMenu(Player player, SpawnerInstance instance) {
        if (player == null || instance == null) {
            return;
        }
        playOpenMenuSound(player);
        new com.bx.ultimateDonutSmp2.menus.SpawnerMainMenu(plugin, instance.getId()).open(player);
    }

    public String getMainMenuTitle(SpawnerInstance instance) {
        if (instance == null) {
            return "&8Spawner";
        }
        String cleanMob = prettifyKey(instance.getMobTypeKey());
        String title = menuText("SPAWNER-MENUS.MAIN-MENU.TITLE", "GUI.MAIN_MENU.TITLE", " ")
                .replace("{type}", cleanMob)
                .replace("{mob}", cleanMob)
                .replace("{stack}", String.valueOf(instance.getStackAmount()));

        String stripped = ColorUtils.strip(title).toLowerCase(Locale.US);
        if (!stripped.endsWith("spawner") && !stripped.endsWith("spawners")) {
            title = title + " Spawners";
        }
        title = title.replaceAll("(?i)\\bspawners?\\s+spawners?\\b", "Spawners");
        return title;
    }

    public int getMainMenuSize() {
        return mainMenuSize;
    }

    public String getMainMenuFillerMaterial() {
        return mainMenuFillerMaterial;
    }

    public boolean isProcessOnlyLoadedChunks() {
        return processOnlyLoadedChunks;
    }

    public void openPanel(Player player) {
        if (player == null) {
            return;
        }
        new SpawnerWorldListMenu(plugin).open(player);
    }

    public void openWorldPanel(Player player, String worldName, int page) {
        if (player == null) {
            return;
        }
        new SpawnerPanelMenu(plugin, worldName, page).open(player);
    }

    public ActionResult breakSpawner(Player player, Block block) {
        SpawnerInstance instance = getSpawner(block);
        if (isTemporarySpawner(instance)) {
            unregisterSpawner(instance);
            temporarySpawnerIds.remove(instance.getId());
            return new ActionResult(true, "&atemporary spawner removed.", 0, true);
        }
        if (instance == null) {
            return fail("&cthat is not a managed spawner.");
        }
        if (!canBreak(player, instance)) {
            return fail("&cyou do not have permission to break that spawner.");
        }

        if (requireSilkTouch && !hasSilkTouchAccess(player)) {
            return fail(SILK_TOUCH_REQUIRED_MESSAGE);
        }

        long totalStack = instance.getStackAmount();
        boolean stackAll = player != null && player.isSneaking();
        long breakAmount = breakAmountFor(stackAll, totalStack);
        long remainingStack = totalStack - breakAmount;

        boolean returnedItem = player != null && returnsSpawnerItemOnBreak(player.getGameMode());
        if (returnedItem) {
            ItemStack item = createSpawnerItem(instance.getMobTypeKey(), breakAmount);
            if (item == null) {
                return fail("&cfailed to create the spawner item.");
            }
            if (item.getAmount() > spawnerRoom(player, item) && !dropOnBreakIfInventoryFull) {
                return fail("&cMake some room in your inventory first.");
            }
            int unstored = giveSpawnerItem(player, item);
            if (unstored > 0 && dropOnBreakIfInventoryFull) {
                ItemStack dropped = item.clone();
                dropped.setAmount(unstored);
                player.getWorld().dropItemNaturally(player.getLocation(), dropped);
            }
        }

        boolean fullyDestroyed;
        if (remainingStack <= 0L) {
            unregisterSpawner(instance);
            deleteSpawnerAsync(instance.getId());
            fullyDestroyed = true;
        } else {
            instance.setStackAmount(remainingStack);
            instance.setUpdatedAt(System.currentTimeMillis());
            saveSpawnerAsync(instance);
            plugin.getSpigotScheduler().runRegion(block.getLocation(), () -> {
                syncSpawnerBlockStateImmediate(instance);
            });
            fullyDestroyed = false;
        }

        String spawnerName = ColorUtils.strip(getTypeDisplayName(instance.getMobTypeKey()));
        if (player != null) {
            plugin.getPlayerLogsManager().log(
                    player.getUniqueId(),
                    player.getName(),
                    "Spawners",
                    "SPAWNER_BREAK",
                    "Broke " + breakAmount + "x " + spawnerName + " spawner (Remaining: " + remainingStack + "x) at "
                            + block.getWorld().getName() + " " + block.getX() + ", " + block.getY() + ", " + block.getZ()
            );
        }

        String verb = returnedItem ? "&apicked up &f" : "&aremoved &f";
        return new ActionResult(true, verb + NumberUtils.format(breakAmount) + "x "
                + ColorUtils.strip(getTypeDisplayName(instance.getMobTypeKey())) + "&a.", (int) breakAmount, fullyDestroyed);
    }

    public ActionResult collectLootEntry(Player player, SpawnerInstance instance, String lootKey, boolean collectAll) {
        if (player == null || instance == null) {
            return fail("&cThere is no spawner here.");
        }
        if (!canOpen(player, instance)) {
            return fail("&cyou do not have access to that spawner.");
        }

        SpawnerLootEntry entry = instance.getStoredLoot(lootKey);
        if (entry == null || entry.getAmount() <= 0L) {
            return fail("&cthat loot entry is empty.");
        }

        long requested = collectAll ? entry.getAmount() : Math.min(entry.getAmount(), entry.getMaterial().getMaxStackSize());
        long moved = moveMaterialToInventory(player.getInventory(), entry.getMaterial(), requested);
        if (moved <= 0L) {
            return fail("&cMake some room in your inventory first.");
        }

        instance.removeStoredLoot(entry.getKey(), moved);
        instance.setUpdatedAt(System.currentTimeMillis());
        saveLoot(instance);
        playCollectLootSound(player);
        return ok(LanguageManager.filledIn(
                "&acollected &f{1}x {2}&a.",
                NumberUtils.format(moved), plugin.getWorthManager().prettifyMaterial(entry.getMaterial())));
    }

    public ActionResult collectAllLoot(Player player, SpawnerInstance instance) {
        if (player == null || instance == null) {
            return fail("&cThere is no spawner here.");
        }
        if (!canOpen(player, instance)) {
            return fail("&cyou do not have access to that spawner.");
        }

        long totalMoved = 0L;
        for (SpawnerLootEntry entry : new ArrayList<>(instance.getStoredLootEntries())) {
            long moved = moveMaterialToInventory(player.getInventory(), entry.getMaterial(), entry.getAmount());
            if (moved <= 0L) {
                continue;
            }

            instance.removeStoredLoot(entry.getKey(), moved);
            totalMoved += moved;
        }

        if (totalMoved <= 0L) {
            return fail("&cthere was no space to collect your spawner loot.");
        }

        instance.setUpdatedAt(System.currentTimeMillis());
        saveLoot(instance);
        playCollectLootSound(player);
        return ok(LanguageManager.filledIn("&acollected &f{1}&a items from this spawner.", NumberUtils.format(totalMoved)));
    }

    public ActionResult dropPageLoot(Player player, SpawnerInstance instance, int page) {
        if (player == null || instance == null) {
            return fail("&cThere is no spawner here.");
        }
        if (!canOpen(player, instance)) {
            return fail("&cyou do not have access to that spawner.");
        }

        Location dropLocation = getSpawnerCenter(instance).add(0, 0.5D, 0);
        long dropped = 0L;
        for (SpawnerLootEntry entry : instance.getPageLootEntries(page, storageItemsPerPage)) {
            long droppedForEntry = dropMaterial(player, dropLocation, entry.getMaterial(), entry.getAmount());
            if (droppedForEntry > 0L) {
                instance.removeStoredLoot(entry.getKey(), droppedForEntry);
                dropped += droppedForEntry;
            }
        }

        if (dropped <= 0L) {
            return fail("&cthere is no loot stored on this page.");
        }

        instance.setUpdatedAt(System.currentTimeMillis());
        saveLoot(instance);
        playDropLootSound(player);
        return ok(LanguageManager.filledIn(
                "&adropped &f{1}&a stored items from this page on the ground.",
                NumberUtils.format(dropped)));
    }

    public record SpawnerSellPreview(double totalPayout, long totalSellableItems, double maxMultiplier) {}

    public SpawnerSellPreview calculateLootSellPreview(Player player, SpawnerInstance instance) {
        if (player == null || instance == null) {
            return new SpawnerSellPreview(0D, 0L, 1.0D);
        }

        Map<SellCategory, Double> progress = new EnumMap<>(SellCategory.class);
        progress.putAll(plugin.getShopManager().getSellProgress(player.getUniqueId()));

        double totalPayout = 0D;
        long soldItems = 0L;
        double maxMultiplier = 1.0D;
        boolean foundCategory = false;

        for (SpawnerLootEntry entry : new ArrayList<>(instance.getStoredLootEntries())) {
            if (entry.getAmount() <= 0) {
                continue;
            }
            ItemStack single = new ItemStack(entry.getMaterial(), 1);
            WorthResult worthResult = plugin.getWorthManager().resolveWorth(single);
            if (!worthResult.sellable()) {
                continue;
            }

            SellCategory category = plugin.getShopManager().getSellCategory(single);
            if (category == null) {
                continue;
            }

            double unitWorth = worthResult.unitWorth();
            double baseTotal = unitWorth * entry.getAmount();
            double multiplier = plugin.getShopManager().getCurrentSellMultiplier(progress, category);
            double payout = baseTotal * multiplier;

            totalPayout += payout;
            soldItems += entry.getAmount();
            if (!foundCategory || multiplier > maxMultiplier) {
                maxMultiplier = multiplier;
                foundCategory = true;
            }
        }

        if (!foundCategory) {
            maxMultiplier = plugin.getShopManager().getCurrentSellMultiplier(progress, SellCategory.MOBS);
        }

        return new SpawnerSellPreview(totalPayout, soldItems, maxMultiplier);
    }

    public SellLootResult sellAllLoot(Player player, SpawnerInstance instance) {
        if (player == null || instance == null) {
            return failSell("&cThere is no spawner here.");
        }
        if (!canOpen(player, instance)) {
            return failSell("&cyou do not have access to that spawner.");
        }

        Map<SellCategory, Double> progress = new EnumMap<>(SellCategory.class);
        progress.putAll(plugin.getShopManager().getSellProgress(player.getUniqueId()));

        Map<SellCategory, Double> earnedByCategory = new EnumMap<>(SellCategory.class);
        double totalPayout = 0D;
        long soldItems = 0L;

        List<DatabaseManager.SellHistoryRecord> historyRecords = new ArrayList<>();
        List<SpawnerLootEntry> soldEntries = new ArrayList<>();

        for (SpawnerLootEntry entry : new ArrayList<>(instance.getStoredLootEntries())) {
            ItemStack single = new ItemStack(entry.getMaterial(), 1);
            WorthResult worthResult = plugin.getWorthManager().resolveWorth(single);
            if (!worthResult.sellable()) {
                continue;
            }

            SellCategory category = plugin.getShopManager().getSellCategory(single);
            if (category == null) {
                continue;
            }

            double unitWorth = worthResult.unitWorth();
            double baseTotal = unitWorth * entry.getAmount();
            double multiplier = plugin.getShopManager().getCurrentSellMultiplier(progress, category);
            double payout = baseTotal * multiplier;
            totalPayout += payout;
            soldItems += entry.getAmount();
            earnedByCategory.merge(category, baseTotal, Double::sum);

            int historyAmount = (int) Math.min(Integer.MAX_VALUE, entry.getAmount());
            historyRecords.add(new DatabaseManager.SellHistoryRecord(player.getUniqueId(), entry.getMaterial().name(), historyAmount, payout));
            soldEntries.add(entry);
        }

        if (totalPayout <= 0D || soldItems <= 0L) {
            return failSell("&cthere are no sellable items stored in that spawner.");
        }

        var depositResult = plugin.getEconomyManager().deposit(player, totalPayout, EconomyReason.SELL_PAYOUT);
        if (!depositResult.success()) {
            return failSell("&cfailed to pay out the spawner loot sale.");
        }

        for (SpawnerLootEntry entry : soldEntries) {
            instance.removeStoredLoot(entry.getKey(), entry.getAmount());
        }

        Map<SellCategory, Double> earnedCopy = new EnumMap<>(earnedByCategory);
        boolean multipliersEnabled = plugin.getShopManager().isSellMultiplierEnabled();
        plugin.getDatabaseManager().executeAsync(() -> {
            plugin.getDatabaseManager().addSellHistoryBatch(historyRecords);
            if (multipliersEnabled) {
                for (Map.Entry<SellCategory, Double> progressEntry : earnedCopy.entrySet()) {
                    plugin.getDatabaseManager().addSellProgress(player.getUniqueId(), progressEntry.getKey(), progressEntry.getValue());
                }
            }
        });

        PlayerData data = plugin.getPlayerDataManager().get(player);
        if (data != null) {
            data.addMoneyMade(totalPayout);
        }

        instance.setUpdatedAt(System.currentTimeMillis());
        saveLoot(instance);
        playSellSuccessSound(player);
        return new SellLootResult(
                true,
                LanguageManager.filledIn(
                        "&asold &f{1}&a items for {2}&a.",
                        NumberUtils.format(soldItems), plugin.getCurrencyManager().formatMoneyCompact(totalPayout)),
                totalPayout,
                soldItems
        );
    }

    public ActionResult collectXp(Player player, SpawnerInstance instance) {
        if (!xpEnabled) {
            return fail("&cXP collection is disabled on this server.");
        }
        if (player == null || instance == null) {
            return fail("&cThere is no spawner here.");
        }
        if (!canOpen(player, instance)) {
            return fail("&cyou do not have access to that spawner.");
        }

        double xp = instance.getStoredXp();
        if (xp <= 0.0) {
            return fail("&cthere is no XP stored in that spawner.");
        }

        instance.setStoredXp(0.0);
        instance.setUpdatedAt(System.currentTimeMillis());
        if (!isTemporarySpawner(instance)) {
            saveSpawnerAsync(instance);
        }

        int xpPoints = (int) Math.round(xp);
        player.giveExp(xpPoints);

        playCollectXpSound(player);
        return ok(LanguageManager.filledIn("&acollected &f{1} &aXP points!", String.format(Locale.ROOT, "%.1f", xp)));
    }

    public ActionResult sellAndCollectXp(Player player, SpawnerInstance instance) {
        if (player == null || instance == null) {
            return fail("&cThere is no spawner here.");
        }
        if (!canOpen(player, instance)) {
            return fail("&cyou do not have access to that spawner.");
        }

        SellLootResult sellResult = sellAllLoot(player, instance);
        ActionResult xpResult = xpEnabled ? collectXp(player, instance) : fail("");

        if (!sellResult.success() && (!xpEnabled || !xpResult.success())) {
            return fail("&cthere are no sellable items stored in that spawner.");
        }

        String msg = "";
        if (sellResult.success()) {
            msg += sellResult.message();
        }
        if (xpResult.success()) {
            if (!msg.isBlank()) {
                msg += " ";
            }
            msg += xpResult.message();
        }

        return ok(msg);
    }

    public ActionResult removeSpawner(SpawnerInstance instance, boolean dropItem, Player actor) {
        if (instance == null) {
            return fail("&cThere is no spawner here.");
        }
        if (isTemporarySpawner(instance)) {
            temporarySpawnerIds.remove(instance.getId());
            unregisterSpawner(instance);
            return ok("&atemporary spawner removed.");
        }

        unregisterSpawner(instance);
        deleteSpawnerAsync(instance.getId());
        World world = Bukkit.getWorld(instance.getWorld());
        if (world != null && dropItem) {
            long remaining = instance.getStackAmount();
            while (remaining > 0) {
                int amount = (int) Math.min(64, remaining);
                ItemStack item = createSpawnerItem(instance.getMobTypeKey(), amount);
                if (item != null) {
                    world.dropItemNaturally(getSpawnerCenter(instance), item);
                }
                remaining -= amount;
            }
        }

        return ok("&aspawner removed.");
    }

    public void processGeneration() {
        if (!enabled) {
            return;
        }

        List<SpawnerInstance> copy;
        synchronized (lock) {
            if (spawnersById.isEmpty()) {
                return;
            }
            copy = new ArrayList<>(spawnersById.values());
        }

        long now = System.currentTimeMillis();
        long intervalMillis = generationIntervalSeconds * 1000L;
        if (intervalMillis <= 0L) {
            return;
        }

        int processed = 0;
        boolean folia = plugin.getSpigotScheduler().isFolia();
        int start = generationCursor;
        if (start < 0 || start >= copy.size()) {
            start = 0;
        }
        for (int i = 0; i < copy.size() && processed < MAX_SPAWNERS_PER_GENERATION_PASS; i++) {
            SpawnerInstance instance = copy.get((start + i) % copy.size());
            generationCursor = (start + i + 1) % copy.size();
            try {
                if (!folia) {
                    World world = Bukkit.getWorld(instance.getWorld());
                    if (world == null || (processOnlyLoadedChunks && !world.isChunkLoaded(instance.getX() >> 4, instance.getZ() >> 4))) {
                        continue;
                    }
                }
                Location loc = getSpawnerCenter(instance);
                plugin.getSpigotScheduler().runRegion(loc, () -> {
                    try {
                        processSpawnerGeneration(instance, now, intervalMillis);
                    } catch (Exception exception) {
                        plugin.getLogger().log(Level.WARNING,
                                "Failed to process spawner generation for " + instance.getLocationKey(), exception);
                    }
                });
                processed++;
            } catch (Exception exception) {
                plugin.getLogger().log(Level.WARNING,
                        "Failed to schedule spawner generation for " + instance.getLocationKey(), exception);
            }
        }
        refreshOpenStorageMenus();
    }

    public void registerOpenStorageMenu(Player player, SpawnerStorageMenu menu) {
        if (player == null || menu == null) {
            return;
        }
        openStorageMenus.put(player.getUniqueId(), menu);
    }

    public void unregisterOpenStorageMenu(Player player, SpawnerStorageMenu menu) {
        if (player == null || menu == null) {
            return;
        }
        openStorageMenus.remove(player.getUniqueId(), menu);
    }

    public void refreshOpenStorageMenus() {
        if (openStorageMenus.isEmpty()) {
            return;
        }

        // this runs on the global/generation thread, so look the menus up from our own
        // registry instead of asking every open inventory for its holder: block backed
        // inventories (shulker box, chest, ...) read the world to answer that, which
        // Folia refuses outside the region owning the block.
        for (Map.Entry<UUID, SpawnerStorageMenu> entry : openStorageMenus.entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player == null || !player.isOnline()) {
                openStorageMenus.remove(entry.getKey(), entry.getValue());
                continue;
            }

            SpawnerStorageMenu menu = entry.getValue();
            plugin.getSpigotScheduler().runEntity(player, () -> {
                if (player.isOnline()) {
                    menu.refresh(player);
                }
            });
        }
    }

    public void registerOpenMainMenu(Player player, SpawnerMainMenu menu) {
        if (player == null || menu == null) {
            return;
        }
        openMainMenus.put(player.getUniqueId(), menu);
    }

    public void unregisterOpenMainMenu(Player player, SpawnerMainMenu menu) {
        if (player == null || menu == null) {
            return;
        }
        openMainMenus.remove(player.getUniqueId(), menu);
    }

    public void refreshOpenMainMenus() {
        if (openMainMenus.isEmpty()) {
            return;
        }

        for (Map.Entry<UUID, SpawnerMainMenu> entry : openMainMenus.entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player == null || !player.isOnline()) {
                openMainMenus.remove(entry.getKey(), entry.getValue());
                continue;
            }

            SpawnerMainMenu menu = entry.getValue();
            plugin.getSpigotScheduler().runEntity(player, () -> {
                if (player.isOnline()) {
                    menu.refresh(player);
                }
            });
        }
    }

    public long getTotalStorageCapacity(SpawnerInstance instance) {
        if (instance == null) {
            return storageCapPerLootKey;
        }
        if (storageStacksPerSpawner > 0) {
            return stackedStorageCapacity(instance.getStackAmount(), storageStacksPerSpawner);
        }
        SpawnerTypeDefinition def = getTypeDefinition(instance.getMobTypeKey());
        return calculateTotalStorageCapacity(def, instance.getDisabledLootKeys(), storageCapPerLootKey);
    }

    /** Items that a pile of spawners holds, all kinds of loot together. */
    static long stackedStorageCapacity(long spawners, int stacksPerSpawner) {
        long perSpawner = (long) stacksPerSpawner * ITEMS_PER_STACK;
        long pile = Math.max(1L, spawners);
        return pile > Long.MAX_VALUE / perSpawner ? Long.MAX_VALUE : pile * perSpawner;
    }

    /** Shares the space that is left between the kinds of loot when not everything fits. */
    static void limitToSpace(Map<Material, Long> loot, long space) {
        long total = loot.values().stream().mapToLong(Long::longValue).sum();
        if (total <= space) {
            return;
        }
        long free = Math.max(0L, space);
        double share = free / (double) total;
        loot.replaceAll((material, amount) -> (long) Math.floor(amount * share));
        // Rounding down leaves a few places, or the storage would never be full.
        long left = free - loot.values().stream().mapToLong(Long::longValue).sum();
        for (Map.Entry<Material, Long> entry : loot.entrySet()) {
            if (left-- <= 0L) {
                break;
            }
            entry.setValue(entry.getValue() + 1L);
        }
    }

    public static long calculateTotalStorageCapacity(SpawnerTypeDefinition def, Set<String> disabledKeys, long storageCapPerLootKey) {
        long baseCap = Math.max(1L, storageCapPerLootKey);
        if (def == null || def.drops().isEmpty()) {
            return baseCap;
        }
        long enabledCount = def.drops().stream()
                .filter(drop -> disabledKeys == null || (!disabledKeys.contains(drop.key().toUpperCase(Locale.US))
                        && !disabledKeys.contains(drop.material().name())))
                .count();
        if (enabledCount <= 0L) {
            enabledCount = def.drops().size();
        }
        return enabledCount * baseCap;
    }

    private void processSpawnerGeneration(SpawnerInstance instance, long now, long intervalMillis) {
        SpawnerTypeDefinition definition = getTypeDefinition(instance.getMobTypeKey());
        if (definition == null) {
            return;
        }

        World world = Bukkit.getWorld(instance.getWorld());
        if (world == null) {
            return;
        }

        int chunkX = instance.getX() >> 4;
        int chunkZ = instance.getZ() >> 4;
        if (processOnlyLoadedChunks && !world.isChunkLoaded(chunkX, chunkZ)) {
            return;
        }
        if (requirePlayerNearby && !hasNearbyPlayer(world, instance, playerNearbyRadius)) {
            return;
        }

        Block block = world.getBlockAt(instance.getX(), instance.getY(), instance.getZ());
        if (block.getType() != Material.SPAWNER) {
            return;
        }

        if (hopperExtractionEnabled) {
            tryHopperExtraction(instance, block);
        }

        long elapsed = now - instance.getLastProcessedAt();
        if (elapsed < intervalMillis) {
            return;
        }

        long cycles = elapsed / intervalMillis;
        if (cycles <= 0L) {
            return;
        }

        long totalRolls = cycles * definition.baseItemsPerCycle() * Math.max(1L, instance.getStackAmount());
        boolean changed = false;

        if (xpEnabled) {
            double xpGenerated = cycles * definition.xpPerCycle() * Math.max(1L, instance.getStackAmount());
            if (xpGenerated > 0.0) {
                instance.addStoredXp(xpGenerated);
                changed = true;
            }
        }

        if (totalRolls <= 0L) {
            instance.setLastProcessedAt(now);
            if (!isTemporarySpawner(instance)) {
                saveSpawnerAsync(instance);
            }
            return;
        }
        Map<Material, Long> loot = new LinkedHashMap<>();
        for (SpawnerTypeDefinition.DropDefinition drop : definition.drops()) {
            if (instance.isLootDisabled(drop.key())) {
                continue;
            }
            double expected = totalRolls * drop.chance() * drop.averageDropAmount();
            long generated = (long) Math.floor(expected);
            double remainder = expected - generated;
            if (remainder > 0D && ThreadLocalRandom.current().nextDouble() < remainder) {
                generated++;
            }

            if (generated > 0L) {
                loot.merge(drop.material(), generated, Long::sum);
            }
        }
        long capPerMaterial = storageCapPerLootKey;
        if (storageStacksPerSpawner > 0) {
            limitToSpace(loot, getTotalStorageCapacity(instance) - instance.getTotalStoredItems());
            capPerMaterial = 0L;
        }
        for (Map.Entry<Material, Long> entry : loot.entrySet()) {
            if (entry.getValue() > 0L) {
                instance.addAutoMobDrop(entry.getKey(), entry.getValue(), capPerMaterial);
                changed = true;
            }
        }

        instance.setLastProcessedAt(instance.getLastProcessedAt() + (cycles * intervalMillis));
        instance.setUpdatedAt(now);
        if (!isTemporarySpawner(instance)) {
            saveSpawnerAsync(instance);
        }
        if (changed) {
            saveLoot(instance);
        }
    }

    private void tryHopperExtraction(SpawnerInstance instance, Block block) {
        Block blockBelow = block.getRelative(BlockFace.DOWN);
        if (blockBelow.getType() != Material.HOPPER) {
            return;
        }

        org.bukkit.block.BlockState state = blockBelow.getState();
        if (!(state instanceof Hopper hopper)) {
            return;
        }

        Inventory hopperInventory = hopper.getInventory();
        boolean changed = false;

        List<SpawnerLootEntry> entries = new ArrayList<>(instance.getStoredLootEntries());
        for (SpawnerLootEntry entry : entries) {
            long storedAmount = entry.getAmount();
            if (storedAmount <= 0L) {
                continue;
            }

            Material material = entry.getMaterial();
            int maxStack = material.getMaxStackSize();
            long amountToTransfer = Math.min(storedAmount, Math.min(maxStack, hopperExtractionAmountPerCycle));
            if (amountToTransfer <= 0) {
                continue;
            }

            ItemStack itemToAdd = new ItemStack(material, (int) amountToTransfer);
            Map<Integer, ItemStack> remaining = hopperInventory.addItem(itemToAdd);
            int addedAmount = itemToAdd.getAmount();
            if (!remaining.isEmpty()) {
                addedAmount -= remaining.get(0).getAmount();
            }

            if (addedAmount > 0) {
                instance.removeStoredLoot(entry.getKey(), addedAmount);
                changed = true;
            }

            if (hopperInventory.firstEmpty() == -1 && !remaining.isEmpty()) {
                break;
            }
        }

        if (changed) {
            if (!isTemporarySpawner(instance)) {
                saveSpawnerAsync(instance);
            }
            saveLoot(instance);
        }
    }

    public String getStorageTitle(SpawnerInstance instance, int page, int maxPage) {
        if (instance == null) {
            return "Spawners";
        }
        String cleanMob = prettifyKey(instance.getMobTypeKey());
        String title = menuText("SPAWNER-MENUS.STORAGE-MENU.TITLE", "GUI.STORAGE.TITLE", " ")
                .replace("{type}", cleanMob)
                .replace("{mob}", cleanMob)
                .replace("{page}", String.valueOf(page))
                .replace("{max_page}", String.valueOf(maxPage));

        title = title.replaceAll("(?i)\\bspawners?\\s+spawners?\\b", "Spawners");
        return title;
    }

    public int getStorageSize() {
        return storageSize;
    }

    public int getStorageItemsPerPage() {
        return storageItemsPerPage;
    }

    public String getPanelTitle(String worldName) {
        String title = menuText("SPAWNER-MENUS.PANEL-MENU.TITLE", "GUI.PANEL.TITLE", "&8Spawners").replace("{world}", describeWorld(worldName));
        return title.length() > 32 ? title.substring(0, 32) : title;
    }

    public int getPanelSize() {
        return panelSize;
    }

    public String getWorldListTitle() {
        return menuText("SPAWNER-MENUS.WORLD-LIST-MENU.TITLE", "GUI.WORLD_LIST.TITLE", "&8Spawners panel");
    }

    public int getWorldListSize() {
        return worldListSize;
    }

    public String describeWorld(String worldName) {
        if (worldName == null || worldName.isBlank()) {
            return "unknown";
        }

        return switch (worldName.trim().toLowerCase(Locale.US)) {
            case "world", "overworld" -> "overworld";
            case "world_nether", "nether" -> "nether";
            case "world_the_end", "the_end", "the-end", "end" -> "the end";
            default -> prettifyLabel(worldName);
        };
    }

    public Location getSpawnerCenter(SpawnerInstance instance) {
        World world = Bukkit.getWorld(instance.getWorld());
        return world == null
                ? new Location(Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().getFirst(), 0, 0, 0)
                : new Location(world, instance.getX() + 0.5D, instance.getY() + 0.5D, instance.getZ() + 0.5D);
    }

    public boolean canOpen(Player player, SpawnerInstance instance) {
        if (player == null || instance == null) {
            return false;
        }
        if (allowSpawnerSteal) {
            return true;
        }
        if (PermissionUtils.has(player, "ultimatedonutsmp2.admin.spawner")) {
            return true;
        }
        if (player.getUniqueId().equals(instance.getOwnerUuid())) {
            return true;
        }

        return switch (instance.getAccessMode()) {
            case PUBLIC -> true;
            case OWNER_AND_TEAM -> plugin.getTeamManager().areTeammates(player.getUniqueId(), instance.getOwnerUuid());
            case OWNER_ONLY -> false;
        };
    }

    public boolean canBreak(Player player, SpawnerInstance instance) {
        if (player == null || instance == null) {
            return false;
        }
        if (allowSpawnerSteal) {
            return true;
        }
        if (PermissionUtils.has(player, "ultimatedonutsmp2.admin.spawner")) {
            return true;
        }
        if (player.getUniqueId().equals(instance.getOwnerUuid())) {
            return true;
        }

        return switch (instance.getAccessMode()) {
            case PUBLIC -> true;
            case OWNER_AND_TEAM -> plugin.getTeamManager().areTeammates(player.getUniqueId(), instance.getOwnerUuid());
            case OWNER_ONLY -> false;
        };
    }

    public boolean canModify(Player player, SpawnerInstance instance) {
        return canOpen(player, instance);
    }

    public void setServerWipeMode(boolean serverWipeMode) {
        this.serverWipeMode = serverWipeMode;
    }

    public void shutdown() {
        if (serverWipeMode) {
            return;
        }
        List<SpawnerInstance> copy;
        synchronized (lock) {
            copy = new ArrayList<>(spawnersById.values());
        }
        for (SpawnerInstance instance : copy) {
            if (isTemporarySpawner(instance)) {
                continue;
            }
            plugin.getDatabaseManager().saveSpawner(instance);
            List<SpawnerLootEntry> lootCopy = new ArrayList<>(instance.getStoredLootEntries());
            plugin.getDatabaseManager().replaceSpawnerLoot(instance.getId(), lootCopy);
        }
    }

    private long moveMaterialToInventory(PlayerInventory inventory, Material material, long amount) {
        if (inventory == null || material == null || amount <= 0L) {
            return 0L;
        }

        long remaining = amount;
        long moved = 0L;
        int maxStack = material.getMaxStackSize();

        while (remaining > 0L) {
            int stackAmount = (int) Math.min(maxStack, remaining);
            ItemStack stack = new ItemStack(material, stackAmount);
            Map<Integer, ItemStack> leftovers = inventory.addItem(stack);
            if (leftovers.isEmpty()) {
                moved += stackAmount;
                remaining -= stackAmount;
                continue;
            }

            int leftoverAmount = leftovers.values().stream().mapToInt(ItemStack::getAmount).sum();
            int insertedAmount = stackAmount - leftoverAmount;
            moved += Math.max(0L, insertedAmount);
            break;
        }

        return moved;
    }

    private long dropMaterial(Player player, Location location, Material material, long amount) {
        if (material == null || amount <= 0L) {
            return 0L;
        }

        World world;
        Location spawnLoc;
        org.bukkit.util.Vector velocity = null;

        if (player != null && player.isOnline()) {
            world = player.getWorld();
            spawnLoc = player.getLocation().add(0, 1.2, 0);
            velocity = player.getLocation().getDirection().normalize().multiply(0.35D);
        } else if (location != null && location.getWorld() != null) {
            world = location.getWorld();
            spawnLoc = location;
        } else {
            return 0L;
        }

        long remaining = amount;
        long dropped = 0L;
        int maxStack = material.getMaxStackSize();

        while (remaining > 0L) {
            int stackAmount = (int) Math.min(maxStack, remaining);
            org.bukkit.entity.Item droppedItem = world.dropItem(spawnLoc, new ItemStack(material, stackAmount));
            if (velocity != null) {
                droppedItem.setVelocity(velocity);
            }
            dropped += stackAmount;
            remaining -= stackAmount;
        }
        return dropped;
    }

    private boolean hasNearbyPlayer(World world, SpawnerInstance instance, double radius) {
        double radiusSquared = radius * radius;
        Location center = new Location(world, instance.getX() + 0.5D, instance.getY() + 0.5D, instance.getZ() + 0.5D);
        for (Player player : world.getPlayers()) {
            if (player.getLocation().distanceSquared(center) <= radiusSquared) {
                return true;
            }
        }
        return false;
    }

    public void deleteSpawnerAsync(long spawnerId) {
        if (spawnerId <= 0L) {
            return;
        }
        plugin.getDatabaseManager().executeAsync(() -> {
            plugin.getDatabaseManager().deleteSpawner(spawnerId);
        });
    }

    public void saveSpawnerAsync(SpawnerInstance instance) {
        if (instance == null || isTemporarySpawner(instance)) {
            return;
        }
        plugin.getDatabaseManager().executeAsync(() -> {
            plugin.getDatabaseManager().saveSpawner(instance);
        });
    }

    public void saveLoot(SpawnerInstance instance) {
        if (instance == null || isTemporarySpawner(instance)) {
            return;
        }
        long spawnerId = instance.getId();
        List<SpawnerLootEntry> latestLoot = new ArrayList<>(instance.getStoredLootEntries());
        boolean isFirst = (pendingLootMap.put(spawnerId, latestLoot) == null);
        if (isFirst) {
            plugin.getDatabaseManager().executeAsync(() -> {
                List<SpawnerLootEntry> toSave = pendingLootMap.remove(spawnerId);
                if (toSave != null) {
                    plugin.getDatabaseManager().replaceSpawnerLoot(spawnerId, toSave);
                }
            });
        }
    }

    public void saveSpawnerAndLoot(SpawnerInstance instance) {
        if (instance == null || isTemporarySpawner(instance)) {
            return;
        }
        saveSpawnerAsync(instance);
        saveLoot(instance);
    }

    private void registerSpawner(SpawnerInstance instance) {
        synchronized (lock) {
            spawnersById.put(instance.getId(), instance);
            locationIndex.put(instance.getLocationKey(), instance.getId());
            String worldKey = instance.getWorld().toLowerCase(Locale.US);
            worldIndex.computeIfAbsent(worldKey, ignored -> new LinkedHashSet<>())
                    .add(instance.getId());
            chunkIndex.computeIfAbsent(worldKey, ignored -> new HashMap<>())
                    .computeIfAbsent(packChunkKey(instance.getX() >> 4, instance.getZ() >> 4), ignored -> new LinkedHashSet<>())
                    .add(instance.getId());
        }
    }

    private void unregisterSpawner(SpawnerInstance instance) {
        synchronized (lock) {
            spawnersById.remove(instance.getId());
            locationIndex.remove(instance.getLocationKey());
            String worldKey = instance.getWorld().toLowerCase(Locale.US);
            LinkedHashSet<Long> ids = worldIndex.get(worldKey);
            if (ids != null) {
                ids.remove(instance.getId());
                if (ids.isEmpty()) {
                    worldIndex.remove(worldKey);
                }
            }
            Map<Long, LinkedHashSet<Long>> chunks = chunkIndex.get(worldKey);
            if (chunks != null) {
                long key = packChunkKey(instance.getX() >> 4, instance.getZ() >> 4);
                LinkedHashSet<Long> chunkIds = chunks.get(key);
                if (chunkIds != null) {
                    chunkIds.remove(instance.getId());
                    if (chunkIds.isEmpty()) {
                        chunks.remove(key);
                    }
                }
                if (chunks.isEmpty()) {
                    chunkIndex.remove(worldKey);
                }
            }
        }
    }

    private static long packChunkKey(int chunkX, int chunkZ) {
        return (((long) chunkX) << 32) | (chunkZ & 0xffffffffL);
    }

    public Material getWorldIcon(World world) {
        if (world == null) {
            return Material.GRASS_BLOCK;
        }

        return switch (world.getEnvironment()) {
            case NETHER -> Material.NETHERRACK;
            case THE_END -> Material.END_STONE;
            default -> Material.GRASS_BLOCK;
        };
    }

    private int getWorldSortIndex(String worldName) {
        if (worldName == null || worldName.isBlank()) {
            return Integer.MAX_VALUE;
        }

        return switch (worldName.trim().toLowerCase(Locale.US)) {
            case "world", "overworld" -> 0;
            case "world_nether", "nether" -> 1;
            case "world_the_end", "the_end", "the-end", "end" -> 2;
            default -> 10;
        };
    }

    private ActionResult ok(String message) {
        return new ActionResult(true, message);
    }

    private ActionResult fail(String message) {
        return new ActionResult(false, message);
    }

    private SellLootResult failSell(String message) {
        return new SellLootResult(false, message, 0D, 0L);
    }

    public void syncSpawnerBlockState(SpawnerInstance instance) {
        if (instance == null) {
            return;
        }

        World world = Bukkit.getWorld(instance.getWorld());
        if (world == null) {
            return;
        }

        int chunkX = instance.getX() >> 4;
        int chunkZ = instance.getZ() >> 4;
        if (!plugin.getSpigotScheduler().isFolia() && Bukkit.isPrimaryThread()) {
            if (!world.isChunkLoaded(chunkX, chunkZ)) {
                return;
            }
            syncSpawnerBlockStateImmediate(instance);
            return;
        }

        plugin.getSpigotScheduler().runRegion(
                world,
                chunkX,
                chunkZ,
                () -> syncSpawnerBlockStateImmediate(instance)
        );
    }

    private void syncSpawnerBlockStateImmediate(SpawnerInstance instance) {
        if (instance == null) {
            return;
        }

        World world = Bukkit.getWorld(instance.getWorld());
        if (world == null) {
            return;
        }

        if (!world.isChunkLoaded(instance.getX() >> 4, instance.getZ() >> 4)) {
            return;
        }

        SpawnerTypeDefinition definition = getTypeDefinition(instance.getMobTypeKey());
        if (definition == null) {
            return;
        }

        Block block = world.getBlockAt(instance.getX(), instance.getY(), instance.getZ());
        if (block.getType() != Material.SPAWNER) {
            return;
        }

        if (!(block.getState() instanceof CreatureSpawner spawnerState)) {
            return;
        }

        boolean updated = false;
        if (spawnerState.getSpawnedType() != definition.entityType()) {
            spawnerState.setSpawnedType(definition.entityType());
            updated = true;
        }

        if (spawnerState.getDelay() > 800 || spawnerState.getDelay() < 200) {
            spawnerState.setMinSpawnDelay(200);
            spawnerState.setMaxSpawnDelay(800);
            spawnerState.setDelay(200);
            updated = true;
        }

        if (updated) {
            spawnerState.update(true, true);
        }
    }

    /**
     * Placing a spawner in creative costs nothing, so breaking one must not hand a spawner back:
     * paying out either way turned a creative break into a free spawner item. The two halves of
     * that rule live here together so they cannot drift apart again.
     */
    static boolean consumesSpawnerItemOnPlace(GameMode gameMode) {
        return gameMode != GameMode.CREATIVE;
    }

    static boolean returnsSpawnerItemOnBreak(GameMode gameMode) {
        return gameMode != GameMode.CREATIVE;
    }

    public void consumeHeldSpawnerItem(Player player, boolean all) {
        if (player == null || !consumesSpawnerItemOnPlace(player.getGameMode())) {
            return;
        }

        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand == null || hand.getType().isAir()) {
            return;
        }

        consumeHeldSpawnerItem(player, all ? hand.getAmount() : 1);
    }

    public void consumeHeldSpawnerItem(Player player, int amount) {
        consumeHeldSpawnerItem(player, EquipmentSlot.HAND, amount);
    }

    public void consumeHeldSpawnerItem(Player player, EquipmentSlot handSlot, int amount) {
        if (player == null || !consumesSpawnerItemOnPlace(player.getGameMode()) || amount <= 0) {
            return;
        }

        ItemStack hand = handSlot == EquipmentSlot.OFF_HAND
                ? player.getInventory().getItemInOffHand()
                : player.getInventory().getItemInMainHand();
        if (hand == null || hand.getType().isAir()) {
            return;
        }

        int nextAmount = hand.getAmount() - amount;
        if (nextAmount <= 0) {
            if (handSlot == EquipmentSlot.OFF_HAND) {
                player.getInventory().setItemInOffHand(null);
            } else {
                player.getInventory().setItemInMainHand(null);
            }
            return;
        }

        hand.setAmount(nextAmount);
        if (handSlot == EquipmentSlot.OFF_HAND) {
            player.getInventory().setItemInOffHand(hand);
        } else {
            player.getInventory().setItemInMainHand(hand);
        }
    }

    public String prettifyKey(String key) {
        if (key == null || key.isBlank()) {
            return "Spawner";
        }

        return prettifyLabel(key);
    }

    private String prettifyLabel(String value) {
        if (value == null || value.isBlank()) {
            return "unknown";
        }

        String[] tokens = value.toLowerCase(Locale.US).replace('-', '_').split("_");
        StringBuilder builder = new StringBuilder();
        for (String token : tokens) {
            if (token.isBlank()) {
                continue;
            }
            if (!builder.isEmpty()) {
                builder.append(' ');
            }
            builder.append(Character.toUpperCase(token.charAt(0))).append(token.substring(1));
        }
        return builder.toString();
    }

    public Material getTypeIcon(String typeKey) {
        SpawnerTypeDefinition def = getTypeDefinition(typeKey);
        return def == null || def.iconMaterial() == null ? Material.SPAWNER : def.iconMaterial();
    }

    /**
     * The spawner menus are set up in menus.yml and once more in spawners.yml. A change counts in
     * either file, menus.yml wins when both were changed (#430).
     */
    private String menuText(String menusPath, String spawnersPath, String fallback) {
        ConfigManager configs = plugin.getConfigManager();
        String own = configs.ownText("menus.yml", menusPath);
        if (own == null) {
            own = configs.ownText("spawners.yml", spawnersPath);
        }
        return own != null ? own : configs.getMenus().getString(menusPath, fallback);
    }

    private int menuNumber(String menusPath, String spawnersPath, int fallback) {
        ConfigManager configs = plugin.getConfigManager();
        Object own = configs.ownValue("menus.yml", menusPath);
        if (own == null) {
            own = configs.ownValue("spawners.yml", spawnersPath);
        }
        return own instanceof Number number
                ? number.intValue()
                : configs.getMenus().getInt(menusPath, fallback);
    }

    public int normalizeSize(int size) {
        int normalized = Math.max(9, ((size + 8) / 9) * 9);
        return Math.min(54, normalized);
    }
}
