package com.bx.ultimateDonutSmp2;

import com.bx.ultimateDonutSmp2.amethyst.*;
import com.bx.ultimateDonutSmp2.api.EconomyExpansion;
import com.bx.ultimateDonutSmp2.api.EconomyLeaderboardExpansion;
import com.bx.ultimateDonutSmp2.api.EconomyRankExpansion;
import com.bx.ultimateDonutSmp2.api.FriendsExpansion;
import com.bx.ultimateDonutSmp2.api.HideExpansion;
import com.bx.ultimateDonutSmp2.api.PvpExpansion;
import com.bx.ultimateDonutSmp2.api.UltimateDonutSmp2Expansion;
import com.bx.ultimateDonutSmp2.api.UdsExpansion;
import com.bx.ultimateDonutSmp2.commands.*;
import com.bx.ultimateDonutSmp2.hooks.VaultEconomyHook;
import com.bx.ultimateDonutSmp2.listeners.*;
import com.bx.ultimateDonutSmp2.managers.*;
import com.bx.ultimateDonutSmp2.tasks.*;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.PlayerSettingDefaults;
import com.bx.ultimateDonutSmp2.utils.ShutdownStep;
import com.bx.ultimateDonutSmp2.utils.SpigotScheduler;
import com.bx.ultimateDonutSmp2.utils.Viewer;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.command.SimpleCommandMap;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class UltimateDonutSmp2 extends JavaPlugin {

    /** Repeating tasks whose interval is a setting. */
    private final List<IntervalTask> intervalTasks = new ArrayList<>();
    private static UltimateDonutSmp2 instance;
    private SpigotScheduler SpigotScheduler;

    // ── Managers ──────────────────────────────────────────────────────────────
    private ConfigManager configManager;
    private LanguageManager languageManager;
    private CurrencyManager currencyManager;
    private FeatureManager featureManager;
    private DatabaseManager databaseManager;
    private PlayerLogsManager playerLogsManager;
    private PlayerDataManager playerDataManager;
    private JoinSessionPreloader joinSessionPreloader;
    private StartupJoinWarmup startupJoinWarmup;
    private MovementChunkWarmup movementChunkWarmup;
    private PlayerVisibilityManager playerVisibilityManager;
    private ExplosionParticleFilter explosionParticleFilter;
    private BossSoundRangeFilter bossSoundRangeFilter;
    private EconomyManager economyManager;
    private ChatManager chatManager;
    private IgnoreManager ignoreManager;
    private FriendsManager friendsManager;
    private PrivateMessageManager privateMessageManager;
    private TeamManager teamManager;
    private HomeManager homeManager;
    private HomeBedrockManager homeBedrockManager;
    private PlayerSkinManager playerSkinManager;
    private BountyManager bountyManager;
    private WarpManager warpManager;
    private CuboidManager cuboidManager;
    private SpawnManager spawnManager;
    private CombatManager combatManager;
    private FastCrystalManager fastCrystalManager;
    private TPAManager tpaManager;
    private ShardManager shardManager;
    private ClearLagManager clearLagManager;
    private CrateManager crateManager;
    private CrateVisualManager crateVisualManager;
    private KeyAllManager keyAllManager;
    private AFKManager afkManager;
    private HoverStatsManager hoverStatsManager;
    private WorthManager worthManager;
    private BalancedPriceManager balancedPriceManager;
    private FarmingMetaManager farmingMetaManager;
    private MoneyNametagManager moneyNametagManager;
    private ShopManager shopManager;
    private OrdersManager ordersManager;
    private OrdersBedrockManager ordersBedrockManager;
    private QuickBuyBedrockManager quickBuyBedrockManager;
    private QuickBuySearchPrompt quickBuySearchPrompt;
    private BedrockChatPrompt bedrockChatPrompt;
    private EnchantmentsManager enchantmentsManager;
    private FilterManager filterManager;
    private DuelManager duelManager;
    private FfaManager ffaManager;
    private PvpManager pvpManager;
    private PvpMatchManager pvpMatchManager;
    private AuctionHouseManager auctionHouseManager;
    private AuctionOrderBotManager auctionOrderBotManager;
    private ServerNotificationManager serverNotificationManager;
    private LeaderboardManager leaderboardManager;
    private ScoreboardManager scoreboardManager;
    private TablistManager tablistManager;
    private TeleportManager teleportManager;
    private RTPManager rtpManager;
    private RTPZoneManager rtpZoneManager;
    private RTPQueueManager rtpQueueManager;
    private FirstJoinSpawnManager firstJoinSpawnManager;
    private RespawnRtpManager respawnRtpManager;
    private PortalManager portalManager;
    private AmethystToolsManager amethystToolsManager;
    private EnderChestManager enderChestManager;
    private EnderPearlManager enderPearlManager;
    private FreezeManager freezeManager;
    private GodModeManager godModeManager;
    private InvseeManager invseeManager;
    private ProfileViewerManager profileViewerManager;
    private PunishmentManager punishmentManager;
    private OffenseManager offenseManager;
    private StatsWipeManager statsWipeManager;
    private PlayerWipeManager playerWipeManager;
    private PlayerUnwipeManager playerUnwipeManager;
    private ServerWipeManager serverWipeManager;
    private SpawnerManager spawnerManager;
    private SpawnStashManager spawnStashManager;
    private FakePlayerManager fakePlayerManager;
    private HideManager hideManager;
    private VoiceChatConsentManager voiceChatConsentManager;
    private NetworkStatusManager networkStatusManager;
    private RedisManager redisManager;
    private MaintenanceManager maintenanceManager;
    private NetworkStaffChatManager networkStaffChatManager;
    private NetworkStaffAlertManager networkStaffAlertManager;
    private CrossServerManager crossServerManager;
    private StaffModeManager staffModeManager;
    private DiscordWebhookManager discordWebhookManager;
    private LunarRichPresenceManager lunarRichPresenceManager;
    private PingManager pingManager;
    private LuckPermsTablistRefreshBridge luckPermsTablistRefreshBridge;
    private LuckPermsStaffModeContextBridge luckPermsStaffModeContextBridge;
    private SkinsRestorerTablistRefreshBridge skinsRestorerTablistRefreshBridge;
    private OptimizationManager optimizationManager;
    private CrashProtectionManager crashProtectionManager;
    private AnvilModerationManager anvilModerationManager;
    private UpdateManager updateManager;
    private PlayerSettingToggles playerSettingToggles;
    /** Null on a server without the 1.21.6 dialog API; every caller checks before use. */
    private com.bx.ultimateDonutSmp2.dialogs.DialogManager dialogManager;
    private com.bx.ultimateDonutSmp2.dialogs.ChestDialogs chestDialogs;
    private com.bx.ultimateDonutSmp2.menus.MenuNavigationTracker menuNavigationTracker;
    private BedrockScreens bedrockScreens;
    private BedrockSetup bedrockSetup;

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    /**
     * Runs before the worlds and their datapacks are read. A committed server wipe has to move
     * reset-world folders here, because Paper will not unload the overworld while the process is
     * up. The pause-screen datapack is written here too.
     */
    @Override
    public void onLoad() {
        ServerWipeManager.moveCommittedWorldsBeforeWorldLoad(this);
        com.bx.ultimateDonutSmp2.dialogs.PauseScreenDatapack.writeBeforeWorldLoad(this);
    }

    @Override
    public void onEnable() {
        if (!checkMinecraftVersionSupport() || !checkProtocolLibInstalled() || !checkPlaceholderApi()) {
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        instance = this;

        printStartupBanner();

        SpigotScheduler = new SpigotScheduler(this);

        // 1. Config & database (no dependencies)
        ColorUtils.init();

        configManager = new ConfigManager(this);
        configManager.loadAll();
        languageManager = new LanguageManager(this);
        languageManager.load();
        crashProtectionManager = new CrashProtectionManager(this);
        currencyManager = new CurrencyManager(this);
        featureManager = new FeatureManager(this);
        optimizationManager = new OptimizationManager(this);
        optimizationManager.start();
        menuNavigationTracker = new com.bx.ultimateDonutSmp2.menus.MenuNavigationTracker(this);
        bedrockScreens = new BedrockScreens(getSpigotScheduler()::runEntityLater);
        bedrockSetup = new BedrockSetup(this);

        databaseManager = new DatabaseManager(this);
        databaseManager.initialize();
        if (!databaseManager.isReady()) {
            // Everything past this point reads or writes the database. Carrying on would only
            // bury the real cause, logged just above, under an unrelated error from a manager.
            getLogger().severe("UltimateDonutSmp2 is disabling itself because its database could not be opened."
                    + " Fix database.yml as described above and restart the server.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        playerLogsManager = new PlayerLogsManager(this);
        serverWipeManager = new ServerWipeManager(this);
        serverWipeManager.recoverOrRecreatePendingWorlds();

        // 2. Data managers (depend on DB / config)
        playerDataManager = new PlayerDataManager(this);
        joinSessionPreloader = new JoinSessionPreloader(this);
        PlayerSettingDefaults.initialize();
        playerVisibilityManager = new PlayerVisibilityManager(this);
        if (getServer().getPluginManager().isPluginEnabled("ProtocolLib")) {
            explosionParticleFilter = new ExplosionParticleFilter(this);
            bossSoundRangeFilter = new BossSoundRangeFilter(this);
        } else {
            getLogger().info("ProtocolLib is not installed; packet-based explosion particle filtering is disabled.");
        }
        economyManager = new EconomyManager(this);
        
        // Register Vault economy early so other plugins checking in their onEnable won't fail
        registerVaultEconomyProvider();
        
        chatManager = new ChatManager(this);
        ignoreManager = new IgnoreManager(this);
        friendsManager = new FriendsManager(this);
        privateMessageManager = new PrivateMessageManager(this);
        teamManager = new TeamManager(this);
        teamManager.loadAll();
        homeManager = new HomeManager(this);
        playerSkinManager = new PlayerSkinManager(this);
        playerSkinManager.loadCache();
        bountyManager = new BountyManager(this);
        bountyManager.loadAll();
        warpManager = new WarpManager(this);
        warpManager.loadAll();
        cuboidManager = new CuboidManager(this);
        cuboidManager.loadAll();

        spawnManager = new SpawnManager(this);
        spawnManager.load();

        // 3. Gameplay managers
        combatManager = new CombatManager(this);
        fastCrystalManager = new FastCrystalManager(this);
        tpaManager = new TPAManager(this);
        shardManager = new ShardManager(this);
        amethystToolsManager = new AmethystToolsManager(this);
        clearLagManager = new ClearLagManager(this);
        crateManager = new CrateManager(this);
        crateVisualManager = new CrateVisualManager(this);
        keyAllManager = new KeyAllManager(this);
        afkManager = new AFKManager(this);
        hoverStatsManager = new HoverStatsManager(this);
        worthManager = new WorthManager(this);
        balancedPriceManager = new BalancedPriceManager(this);
        farmingMetaManager = new FarmingMetaManager(this);
        farmingMetaManager.load();
        moneyNametagManager = new MoneyNametagManager(this);
        shopManager = new ShopManager(this);
        quickBuySearchPrompt = new QuickBuySearchPrompt(this);
        bedrockChatPrompt = new BedrockChatPrompt(this);
        filterManager = new FilterManager(this);
        enchantmentsManager = new EnchantmentsManager(this);
        ordersManager = new OrdersManager(this);
        if (getServer().getPluginManager().isPluginEnabled("floodgate")) {
            try {
                ordersBedrockManager = new OrdersBedrockManager(this);
            } catch (LinkageError error) {
                getLogger().warning("Floodgate is present but its API could not be loaded; Orders will use Java GUIs.");
            }
            try {
                homeBedrockManager = new HomeBedrockManager(this);
            } catch (LinkageError error) {
                getLogger().warning("Floodgate is present but its API could not be loaded; Homes will use Java GUIs.");
            }
            try {
                quickBuyBedrockManager = new QuickBuyBedrockManager(this);
            } catch (LinkageError error) {
                getLogger().warning("Floodgate is present but its API could not be loaded; Quick Buy will use the chest catalogue.");
            }
            try {
                bedrockChatPrompt.useForms(new BedrockTextForm());
            } catch (LinkageError error) {
                getLogger().warning("Floodgate is present but its API could not be loaded; Bedrock players will be asked in chat.");
            }
        }
        duelManager = new DuelManager(this);
        ffaManager = new FfaManager(this);
        pvpManager = new PvpManager(this);
        pvpMatchManager = new PvpMatchManager(this);
        auctionHouseManager = new AuctionHouseManager(this);
        auctionOrderBotManager = new AuctionOrderBotManager(this);
        serverNotificationManager = new ServerNotificationManager(this);
        leaderboardManager = new LeaderboardManager(this);
        enderChestManager = new EnderChestManager(this);
        enderPearlManager = new EnderPearlManager(this);
        freezeManager = new FreezeManager(this);
        godModeManager = new GodModeManager();
        staffModeManager = new StaffModeManager(this);
        invseeManager = new InvseeManager(this);
        profileViewerManager = new ProfileViewerManager(this);
        punishmentManager = new PunishmentManager(this);
        offenseManager = new OffenseManager(this);
        anvilModerationManager = new AnvilModerationManager(this);
        anvilModerationManager.load();
        statsWipeManager = new StatsWipeManager(this);
        playerWipeManager = new PlayerWipeManager(this);
        playerUnwipeManager = new PlayerUnwipeManager(this);
        spawnerManager = new SpawnerManager(this);
        spawnStashManager = new SpawnStashManager(this);
        fakePlayerManager = new FakePlayerManager(this);
        redisManager = new RedisManager(this);
        getServer().getMessenger().registerOutgoingPluginChannel(this, "BungeeCord");
        networkStatusManager = new NetworkStatusManager(this);
        networkStaffChatManager = new NetworkStaffChatManager(this);
        networkStaffAlertManager = new NetworkStaffAlertManager(this);
        crossServerManager = new CrossServerManager(this);
        ordersManager.initializeNetworkSync();
        maintenanceManager = new MaintenanceManager(this);
        maintenanceManager.initializeRedisListener();
        maintenanceManager.startExpiryTask();
        new MaintenanceProtocolLibBridge(this).initialize();
        new ServerListProtocolLibBridge(this).initialize();
        new TitleProtocolLibBridge(this).initialize();
        duelManager.initializeCrossServer();
        discordWebhookManager = new DiscordWebhookManager(this);
        pingManager = new PingManager(this);
        initializeLunarRichPresenceManager();

        // 4. Display managers
        scoreboardManager = new ScoreboardManager(this);
        tablistManager = new TablistManager(this);
        hideManager = new HideManager(this);
        hideManager.loadAll();
        voiceChatConsentManager = new VoiceChatConsentManager(this);
        voiceChatConsentManager.registerVoicechatHook();
        teleportManager = new TeleportManager(this);
        rtpManager = new RTPManager(this);
        rtpZoneManager = new RTPZoneManager(this);
        rtpQueueManager = new RTPQueueManager(this);
        firstJoinSpawnManager = new FirstJoinSpawnManager(this);
        respawnRtpManager = new RespawnRtpManager(this);
        portalManager = new PortalManager(this);
        portalManager.loadAll();
        playerSettingToggles = new PlayerSettingToggles(this);
        if (com.bx.ultimateDonutSmp2.dialogs.DialogSupport.isAvailable()) {
            dialogManager = new com.bx.ultimateDonutSmp2.dialogs.DialogManager(this);
            dialogManager.refreshPauseScreen();
        }
        chestDialogs = new com.bx.ultimateDonutSmp2.dialogs.ChestDialogs(this);
        initializeLuckPermsTablistRefreshBridge();
        initializeLuckPermsStaffModeContextBridge();
        initializeSkinsRestorerTablistRefreshBridge();

        // 5. Listeners
        registerListeners();

        // 6. Commands
        registerCommands();

        // 7. Background tasks
        intervalTasks.addAll(List.of(
                ScoreboardTask.create(this),
                MoneyNametagTask.create(this),
                LunarTeammatesTask.create(this),
                OrdersExpiryTask.create(this),
                AuctionHouseExpiryTask.create(this),
                SpawnerGenerationTask.create(this)));
        refreshTaskIntervals();
        TablistTask.start(this);
        ShardTask.start(this); // passive "everywhere" shards (per minute)
        ShardCuboidTask.start(this); // spawn cuboid countdown + reward (per second)
        RTPZoneTask.start(this);
        RTPCacheTask.start(this);
        ClearLagTask.start(this);
        KeyAllTask.start(this);
        AutoSaveTask.start(this);
        AFKCheckTask.start(this);
        FarmingMetaTask.start(this); // farming meta rotation check (every 30 s)
        AuctionOrderBotTask.start(this);
        AmethystToolsTask.start(this);
        DuelMatchTask.start(this);
        FfaMatchTask.start(this);
        PvpArenaTask.start(this);

        // 8. PlaceholderAPI expansion
        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new EconomyExpansion(this).register();
            new UltimateDonutSmp2Expansion(this).register();
            new UdsExpansion(this).register();
            new HideExpansion(this).register();
            new FriendsExpansion(this).register();
            new PvpExpansion(this).register();
            new EconomyLeaderboardExpansion(this).register();
            new EconomyRankExpansion(this).register();
            getLogger().info("PlaceholderAPI expansion registered.");
        }

        if (maintenanceManager != null && !maintenanceManager.isMaintenanceActive()) {
            maintenanceManager.broadcastOnline();
        }

        updateManager = new UpdateManager(this);
        updateManager.checkForUpdates();

        com.bx.ultimateDonutSmp2.managers.SellStatsExporter.startEmbeddedHttpServer(this);

        syncCommands();
        startupJoinWarmup = new StartupJoinWarmup(this);
        startupJoinWarmup.start();
        movementChunkWarmup = new MovementChunkWarmup(this);

        getLogger().info("UltimateDonutSmp2 enabled successfully.");
        if (tpaManager != null) {
            tpaManager.startTpautoReminder();
        }
    }

    private <T> void shutDown(T part, Consumer<T> action) {
        ShutdownStep.run(getLogger(), part, action);
    }

    @Override
    public void onDisable() {
        shutDown(bedrockScreens, part -> part.shutdown());
        shutDown(tpaManager, part -> part.stopTpautoReminder());
        shutDown("sell statistics", part -> com.bx.ultimateDonutSmp2.managers.SellStatsExporter.stopEmbeddedHttpServer());
        boolean suppressWipeSaves = serverWipeManager != null
                && serverWipeManager.shouldSuppressShutdownSaves();
        shutDown(joinSessionPreloader, part -> part.clear());
        shutDown(startupJoinWarmup, part -> part.shutdown());
        shutDown(teleportManager, part -> part.restoreAllRtpChunkThrottles());
        shutDown(rtpQueueManager, part -> part.shutdown());
        shutDown(worthManager, part -> getServer().getOnlinePlayers().forEach(part::clearWorthDisplay));
        shutDown(moneyNametagManager, part -> part.shutdown());

        if (!suppressWipeSaves) {
            shutDown(enderChestManager, part -> part.shutdown());
        }
        shutDown(freezeManager, part -> part.shutdown());
        shutDown(staffModeManager, part -> part.shutdown());
        shutDown(godModeManager, part -> part.clearAll());
        shutDown(invseeManager, part -> part.shutdown());
        shutDown(spawnStashManager, part -> part.shutdown());
        shutDown(fakePlayerManager, part -> part.shutdown());
        shutDown(hideManager, part -> part.shutdown());
        shutDown(explosionParticleFilter, part -> part.shutdown());
        shutDown(bossSoundRangeFilter, part -> part.shutdown());
        shutDown(playerVisibilityManager, part -> part.clear());
        shutDown(networkStatusManager, part -> part.shutdown());
        shutDown(networkStaffChatManager, part -> part.shutdown());
        shutDown(networkStaffAlertManager, part -> part.shutdown());
        shutDown(luckPermsTablistRefreshBridge, part -> part.shutdown());
        shutDown(luckPermsStaffModeContextBridge, part -> part.shutdown());
        shutDown(skinsRestorerTablistRefreshBridge, part -> part.shutdown());
        shutDown(lunarRichPresenceManager, part -> part.shutdown());
        shutDown(optimizationManager, part -> part.shutdown());
        shutDown(ordersManager, part -> part.shutdown());
        // Saves and lets go of every player while Redis is still there to hear it.
        shutDown(crossServerManager, part -> part.shutdown(!suppressWipeSaves));
        shutDown(redisManager, part -> part.shutdown());
        shutDown(duelManager, part -> part.shutdown());
        shutDown(ffaManager, part -> part.shutdown());
        shutDown(pvpMatchManager, part -> part.shutdown());
        shutDown(pvpManager, part -> part.shutdown());
        if (!suppressWipeSaves) {
            shutDown(spawnerManager, part -> part.shutdown());
        }
        shutDown(crateManager, part -> part.clearAllSessions());
        shutDown(crateVisualManager, part -> part.shutdown());
        shutDown(privateMessageManager, part -> part.clear());
        shutDown(ignoreManager, part -> part.clear());
        shutDown(portalManager, part -> part.shutdown());
        shutDown(auctionHouseManager, part -> part.shutdown());
        shutDown(shopManager, part -> part.shutdown());
        shutDown(playerSkinManager, part -> part.saveCache());

        // Save all online players and close DB
        if (!suppressWipeSaves) {
            shutDown(playerDataManager, part -> part.saveAll());
        }
        shutDown(databaseManager, part -> part.close());
        getServer().getServicesManager().unregisterAll(this);
        getLogger().info("UltimateDonutSmp2 disabled.");
    }

    // ── Startup Banner ─────────────────────────────────────────────────────────

    private void printStartupBanner() {
        var console = getServer().getConsoleSender();
        String v = getDescription().getVersion();

        console.sendMessage("");
        console.sendMessage("§6§l  ██╗   ██╗██╗  ████████╗██╗███╗   ███╗ █████╗ ████████╗███████╗");
        console.sendMessage("§6§l  ██║   ██║██║  ╚══██╔══╝██║████╗ ████║██╔══██╗╚══██╔══╝██╔════╝");
        console.sendMessage("§6§l  ██║   ██║██║     ██║   ██║██╔████╔██║███████║   ██║   █████╗  ");
        console.sendMessage("§6§l  ██║   ██║██║     ██║   ██║██║╚██╔╝██║██╔══██║   ██║   ██╔══╝  ");
        console.sendMessage("§6§l  ╚██████╔╝███████╗██║   ██║██║ ╚═╝ ██║██║  ██║   ██║   ███████╗");
        console.sendMessage("§6§l   ╚═════╝ ╚══════╝╚═╝   ╚═╝╚═╝     ╚═╝╚═╝  ╚═╝   ╚═╝   ╚══════╝");
        console.sendMessage("");
        console.sendMessage("§e§l  ██████╗  ██████╗ ███╗   ██╗██╗   ██╗████████╗    ███████╗███╗   ███╗██████╗     ██╗   ██╗██████╗ ");
        console.sendMessage("§e§l  ██╔══██╗██╔═══██╗████╗  ██║██║   ██║╚══██╔══╝    ██╔════╝████╗ ████║██╔══██╗    ██║   ██║╚════██╗");
        console.sendMessage("§e§l  ██║  ██║██║   ██║██╔██╗ ██║██║   ██║   ██║       ███████╗██╔████╔██║██████╔╝    ██║   ██║ █████╔╝");
        console.sendMessage("§e§l  ██║  ██║██║   ██║██║╚██╗██║██║   ██║   ██║       ╚════██║██║╚██╔╝██║██╔═══╝     ╚██╗ ██╔╝██╔═══╝ ");
        console.sendMessage("§e§l  ██████╔╝╚██████╔╝██║ ╚████║╚██████╔╝   ██║       ███████║██║ ╚═╝ ██║██║          ╚████╔╝ ███████╗");
        console.sendMessage("§e§l  ╚═════╝  ╚═════╝ ╚═╝  ╚═══╝ ╚═════╝    ╚═╝       ╚══════╝╚═╝     ╚═╝╚═╝           ╚═══╝  ╚══════╝");
        console.sendMessage("");
        console.sendMessage("§8  ═════════════════════════════════════════════════════════════════════════════════════════════════");
        console.sendMessage("§7                                  §fMade by §b§lbeestoxd §8| §fversion §a§l" + v);
        console.sendMessage("§7                              §fDiscord: §9§nhttps://dsc.gg/hellstarr");
        console.sendMessage("§8  ═════════════════════════════════════════════════════════════════════════════════════════════════");
        console.sendMessage("");
        console.sendMessage("§8  ╔═══════════════════════════════════════════════════════════════════════════╗");
        console.sendMessage("§8  ║                                                                         ║");
        console.sendMessage("§8  ║  §e§l⚠ §6§lNote                                                              §8║");
        console.sendMessage("§8  ║                                                                         ║");
        console.sendMessage("§8  ║  §fGuys, please donate to this project or this plugin if you really      §8║");
        console.sendMessage("§8  ║  §fLike this plugin, for the donation link just DM me on Discord,        §8║");
        console.sendMessage("§8  ║  §fAnd for those who have donated to me, may god bless you and may       §8║");
        console.sendMessage("§8  ║  §fYou always be healthy and i am very grateful for the donations        §8║");
        console.sendMessage("§8  ║  §fThat have been given to me §e:)                                       §8║");
        console.sendMessage("§8  ║                                                                         ║");
        console.sendMessage("§8  ╚═══════════════════════════════════════════════════════════════════════════╝");
        console.sendMessage("");
    }

    // ── Registration helpers ──────────────────────────────────────────────────

    private boolean checkPlaceholderApi() {
        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            return true;
        }

        getLogger().severe("====================================================");
        getLogger().severe("[UltimateDonutSmp2] ERROR: PlaceholderAPI is required to run this plugin!");
        getLogger().severe("[UltimateDonutSmp2] Please install PlaceholderAPI and restart your server.");
        getLogger().severe("[UltimateDonutSmp2] Disabling plugin...");
        getLogger().severe("====================================================");
        return false;
    }

    private void registerListeners() {
        ViewerEvents.register(new PlayerContextListener(this), this);
        PlayerJoinQuitListener joinQuitListener = new PlayerJoinQuitListener(this);
        ViewerEvents.register(joinQuitListener, this);
        ViewerEvents.register(new PlayerDeathListener(this), this);
        ViewerEvents.register(new ChatListener(this), this);
        CombatListener combatListener = new CombatListener(this);
        ViewerEvents.register(combatListener, this);
        ViewerEvents.register(new GodModeListener(this), this);
        ViewerEvents.register(new FastCrystalListener(this), this);
        ViewerEvents.register(new ExplosionDamageListener(this), this);
        PlayerRespawnListener respawnListener = new PlayerRespawnListener(this);
        ViewerEvents.register(respawnListener, this);
        ViewerEvents.register(new PlayerMoveListener(this), this);
        ViewerEvents.register(new PlayerActivityListener(this), this);
        ViewerEvents.register(new PortalListener(this), this);
        ViewerEvents.register(new CuboidWandListener(this), this);
        ViewerEvents.register(new InventoryClickListener(this), this);
        ViewerEvents.register(bedrockScreens, this);
        ViewerEvents.register(bedrockSetup, this);
        ViewerEvents.register(new CrateChestListener(this), this);
        ViewerEvents.register(new EnderChestListener(this), this);
        ViewerEvents.register(enderPearlManager, this);
        FreezeListener freezeListener = new FreezeListener(this);
        ViewerEvents.register(freezeListener, this);
        ViewerEvents.register(new StaffModeListener(this), this);
        ViewerEvents.register(new InvseeListener(this), this);
        ViewerEvents.register(new PlayerStatsListener(this), this);
        ViewerEvents.register(new PhantomListener(this), this);
        ViewerEvents.register(new MobSpawnListener(this), this);
        ViewerEvents.register(new EntityPressureListener(this), this);
        ViewerEvents.register(new PlayerSettingEffectsListener(this), this);
        if (bossSoundRangeFilter != null) {
            ViewerEvents.register(bossSoundRangeFilter, this);
        }
        if (getServer().getPluginManager().isPluginEnabled("ProtocolLib")) {
            worthManager.setPacketDisplayActive(true);
            ViewerEvents.register(new WorthPacketDisplay(this), this);
        } else {
            ViewerEvents.register(new WorthDisplayListener(this), this);
        }
        ViewerEvents.register(new DuelListener(this), this);
        ViewerEvents.register(new FfaListener(this), this);
        PvpListener pvpListener = new PvpListener(this);
        ViewerEvents.register(pvpListener, this);
        if (SpigotScheduler.isFolia()) {
            ViewerEvents.register(new FoliaRespawnListener(
                    this, respawnListener, pvpListener, joinQuitListener, freezeListener, combatListener), this);
        }
        ViewerEvents.register(new AmethystToolsListener(this), this);
        ViewerEvents.register(new SpawnerBlockListener(this), this);
        ViewerEvents.register(new SpawnerInteractListener(this), this);
        ViewerEvents.register(new SpawnStashListener(this), this);
        ViewerEvents.register(new PunishmentCommandAliasListener(this), this);
        ViewerEvents.register(new AnvilModerationListener(this), this);
        ViewerEvents.register(new PlayerAdvancementDoneListener(this), this);
        ViewerEvents.register(new ItemDropListener(this), this);
        if (dialogManager != null) {
            ViewerEvents.register(new com.bx.ultimateDonutSmp2.dialogs.DialogListener(this, dialogManager), this);
        }
        ViewerEvents.register(chestDialogs, this);
    }

    private void registerCommands() {
        UniversalCommandTabCompleter universalCommandTabCompleter = new UniversalCommandTabCompleter(this);
        registerFallbackTabCompleters(universalCommandTabCompleter);

        // Team
        TeamCommand teamCmd = new TeamCommand(this);
        setExecutor("team", teamCmd, FeatureManager.Feature.TEAMS);
        ChatCommand chatCommand = new ChatCommand(this);
        ChatTabCompleter chatTabCompleter = new ChatTabCompleter();
        setExecutor("chat", chatCommand, FeatureManager.Feature.CHAT);
        setTabCompleter("chat", chatTabCompleter);
        IgnoreCommand ignoreCommand = new IgnoreCommand(this);
        IgnoreTabCompleter ignoreTabCompleter = new IgnoreTabCompleter(this);
        setExecutor("ignore", ignoreCommand, FeatureManager.Feature.IGNORE);
        setTabCompleter("ignore", ignoreTabCompleter);
        setExecutor("unignore", ignoreCommand, FeatureManager.Feature.IGNORE);
        setTabCompleter("unignore", ignoreTabCompleter);
        MessageCommand messageCommand = new MessageCommand(this);
        MessageTabCompleter messageTabCompleter = new MessageTabCompleter(this);
        setExecutor("msg", messageCommand, FeatureManager.Feature.MESSAGING);
        setTabCompleter("msg", messageTabCompleter);
        setExecutor("reply", messageCommand, FeatureManager.Feature.MESSAGING);
        setTabCompleter("reply", messageTabCompleter);
        setExecutor("pm", new PrivateMessageToggleCommand(this), FeatureManager.Feature.MESSAGING);

        // Homes
        HomeCommand homeCmd = new HomeCommand(this);
        setExecutor("home", homeCmd, FeatureManager.Feature.HOMES);
        setExecutor("homes", homeCmd, FeatureManager.Feature.HOMES);
        setExecutor("sethome", homeCmd, FeatureManager.Feature.HOMES);
        setExecutor("delhome", homeCmd, FeatureManager.Feature.HOMES);
        setExecutor("renamehome", homeCmd, FeatureManager.Feature.HOMES);

        // Spawn / AFK
        setExecutor("spawn", new SpawnCommand(this), FeatureManager.Feature.SPAWN);
        setExecutor("afk", new AFKCommand(this), FeatureManager.Feature.AFK);
        setExecutor("setspawn", new SetSpawnCommand(this), FeatureManager.Feature.SPAWN);
        setExecutor("setafk", new SetAfkCommand(this), FeatureManager.Feature.AFK);

        // Teleport
        TPACommand tpaCmd = new TPACommand(this);
        setExecutor("tpa", tpaCmd, FeatureManager.Feature.TPA);
        setExecutor("tpahere", tpaCmd, FeatureManager.Feature.TPA);
        setExecutor("tpaccept", tpaCmd, FeatureManager.Feature.TPA);
        setExecutor("tpadeny", tpaCmd, FeatureManager.Feature.TPA);
        setExecutor("tpacancel", tpaCmd, FeatureManager.Feature.TPA);
        setExecutor("tpauto", new TPAutoCommand(this), FeatureManager.Feature.TPA, FeatureManager.Feature.TPA_AUTO);
        setExecutor("tpahereauto", new TPAHereAutoCommand(this), FeatureManager.Feature.TPA,
                FeatureManager.Feature.TPA_AUTO);

        // Economy
        BalanceCommand balCmd = new BalanceCommand(this);
        setExecutor("balance", balCmd);
        setExecutor("pay", new PayCommand(this));
        setExecutor("addmoney", new AddMoneyCommand(this));
        setExecutor("removemoney", new RemoveMoneyCommand(this));
        setExecutor("setmoney", new SetMoneyCommand(this));
        setExecutor("logs", new LogsCommand(this));
        ChatLogCommand chatLogCommand = new ChatLogCommand(this);
        setExecutor("chatlog", chatLogCommand);
        setTabCompleter("chatlog", chatLogCommand);

        ShardsCommand shardsCmd = new ShardsCommand(this);
        setExecutor("shards", shardsCmd, FeatureManager.Feature.SHARDS);
        setExecutor("shardpay", new ShardPayCommand(this), FeatureManager.Feature.SHARDS);
        ShardAdminCommand shardAdminCommand = new ShardAdminCommand(this);
        setExecutor("addshards", shardAdminCommand, FeatureManager.Feature.SHARDS);
        setExecutor("removeshards", shardAdminCommand, FeatureManager.Feature.SHARDS);
        setExecutor("setshards", shardAdminCommand, FeatureManager.Feature.SHARDS);
        CrateCommand crateCmd = new CrateCommand(this);
        setExecutor("crate", crateCmd, FeatureManager.Feature.CRATES);
        setExecutor("crates", crateCmd, FeatureManager.Feature.CRATES);
        setExecutor("keys", crateCmd, FeatureManager.Feature.CRATES);
        setTabCompleter("crate", crateCmd);
        setTabCompleter("crates", crateCmd);
        setTabCompleter("keys", crateCmd);

        // Shop / Sell / Worth
        ShopCommand shopCommand = new ShopCommand(this);
        setExecutor("shop", shopCommand, FeatureManager.Feature.SHOP);
        setExecutor("quickbuy", shopCommand, FeatureManager.Feature.SHOP);
        setExecutor("shardshop", shopCommand, FeatureManager.Feature.SHOP, FeatureManager.Feature.SHARDS);
        setExecutor("orders", new OrdersCommand(this), FeatureManager.Feature.ORDERS);
        setExecutor("duel", new DuelCommand(this), FeatureManager.Feature.DUELS);
        setExecutor("create", new CreateCommand(this), FeatureManager.Feature.DUELS);
        setExecutor("queue", new QueueCommand(this), FeatureManager.Feature.DUELS);
        setExecutor("leave", new LeaveCommand(this));
        setExecutor("draw", new DrawCommand(this), FeatureManager.Feature.DUELS);
        setExecutor("arena", new ArenaCommand(this), FeatureManager.Feature.DUELS);
        setExecutor("ffa", new FfaCommand(this), FeatureManager.Feature.FFA);
        setExecutor("ffastats", new FfaStatsCommand(this), FeatureManager.Feature.FFA);
        setExecutor("ffaarena", new FfaArenaCommand(this), FeatureManager.Feature.FFA);
        setExecutor("pvp", new PvpCommand(this), FeatureManager.Feature.PVP_ARENA);
        AuctionHouseCommand auctionHouseCommand = new AuctionHouseCommand(this);
        setExecutor("auctionhouse", auctionHouseCommand, FeatureManager.Feature.AUCTION_HOUSE);
        setTabCompleter("auctionhouse", auctionHouseCommand);
        setExecutor("enderchest", new EnderChestCommand(this), FeatureManager.Feature.ENDER_CHEST);
        setExecutor("ecsee", new EcseeCommand(this), FeatureManager.Feature.ENDER_CHEST);
        SellCommand sellCmd = new SellCommand(this);
        setExecutor("sell", sellCmd, FeatureManager.Feature.SELL);
        setExecutor("sellmulti", sellCmd, FeatureManager.Feature.SELL);
        setTabCompleter("sellmulti", sellCmd);
        setExecutor("sellmultiplier", sellCmd, FeatureManager.Feature.SELL);
        setTabCompleter("sellmultiplier", sellCmd);
        setExecutor("sellprogress", sellCmd, FeatureManager.Feature.SELL);
        setTabCompleter("sellprogress", sellCmd);
        setExecutor("sellhand", sellCmd, FeatureManager.Feature.SELL);
        setExecutor("sellall", sellCmd, FeatureManager.Feature.SELL);
        setExecutor("sellhistory", sellCmd, FeatureManager.Feature.SELL);
        SellStatsCommand sellStatsCmd = new SellStatsCommand(this);
        setExecutor("topsell", sellStatsCmd, FeatureManager.Feature.SELL);
        setTabCompleter("topsell", sellStatsCmd);
        setExecutor("worth", new WorthCommand(this), FeatureManager.Feature.SELL, FeatureManager.Feature.WORTH);
        setExecutor("meta", new MetaCommand(this), FeatureManager.Feature.SELL, FeatureManager.Feature.WORTH);

        // RTP
        setExecutor("rtp", new RTPCommand(this), FeatureManager.Feature.RTP);
        setExecutor("rtpq", new RTPQueueCommand(this), FeatureManager.Feature.RTP);

        // Stats / Leaderboard
        setExecutor("stats", new StatsCommand(this), FeatureManager.Feature.STATS);
        setExecutor("ping", new PingCommand(this), FeatureManager.Feature.STATS);
        setExecutor("playtime", new PlaytimeCommand(this), FeatureManager.Feature.STATS);
        LeaderboardCommand lbCmd = new LeaderboardCommand(this);
        setExecutor("leaderboard", lbCmd, FeatureManager.Feature.LEADERBOARDS);
        setExecutor("freeze", new FreezeCommand(this));
        setExecutor("fly", new FlyCommand(this));
        setExecutor("flyspeed", new FlySpeedCommand(this));
        setExecutor("kill", new KillCommand(this));
        setExecutor("subscription", new SubscriptionCommand(this));
        setExecutor("heal", new HealCommand(this));
        setExecutor("feed", new FeedCommand(this));
        registerGodModeCommand(new GodModeCommand(this));
        GamemodeCommand gamemodeCommand = new GamemodeCommand(this);
        setExecutor("gamemode", gamemodeCommand, FeatureManager.Feature.GAMEMODE);
        setTabCompleter("gamemode", gamemodeCommand);
        setExecutor("staffmode", new StaffModeCommand(this));
        setExecutor("stafflist", new StaffListCommand(this), FeatureManager.Feature.STAFF_MODE);
        setExecutor("staffchat", new StaffChatCommand(this), FeatureManager.Feature.STAFF_CHAT);
        setExecutor("helpop", new HelpopCommand(this), FeatureManager.Feature.STAFF_ALERTS);
        setExecutor("report", new ReportCommand(this), FeatureManager.Feature.STAFF_ALERTS);
        setExecutor("rename", new RenameCommand(this));
        setExecutor("randomteleport", new RandomTeleportCommand(this));
        setExecutor("teleport", new TeleportCommand(this));
        setExecutor("alts", new AltsCommand(this));
        setExecutor("vanish", new VanishCommand(this), FeatureManager.Feature.STAFF_MODE);
        setExecutor("invsee", new InvseeCommand(this));
        setExecutor("profileviewer", new ProfileViewerCommand(this), FeatureManager.Feature.PROFILE_VIEWER);
        setExecutor("seehomes", new SeeHomesCommand(this), FeatureManager.Feature.PROFILE_VIEWER);
        setExecutor("punishments", new PunishmentHistoryCommand(this), FeatureManager.Feature.PUNISHMENTS);
        PunishmentCommand punishmentCommand = new PunishmentCommand(this);
        setExecutor("ban", punishmentCommand, FeatureManager.Feature.PUNISHMENTS);
        setExecutor("tempban", punishmentCommand, FeatureManager.Feature.PUNISHMENTS);
        setExecutor("mute", punishmentCommand, FeatureManager.Feature.PUNISHMENTS);
        setExecutor("tempmute", punishmentCommand, FeatureManager.Feature.PUNISHMENTS);
        setExecutor("vcmute", punishmentCommand, FeatureManager.Feature.PUNISHMENTS);
        setExecutor("warn", punishmentCommand, FeatureManager.Feature.PUNISHMENTS);
        setExecutor("kick", punishmentCommand, FeatureManager.Feature.PUNISHMENTS);
        setExecutor("blacklist", punishmentCommand, FeatureManager.Feature.PUNISHMENTS);
        setExecutor("unban", punishmentCommand, FeatureManager.Feature.PUNISHMENTS);
        setExecutor("unmute", punishmentCommand, FeatureManager.Feature.PUNISHMENTS);
        setExecutor("vcunmute", punishmentCommand, FeatureManager.Feature.PUNISHMENTS);
        setExecutor("unblacklist", punishmentCommand, FeatureManager.Feature.PUNISHMENTS);
        OffendCommand offendCommand = new OffendCommand(this);
        setExecutor("offend", offendCommand, FeatureManager.Feature.PUNISHMENTS);
        setTabCompleter("offend", offendCommand);

        // Bounty
        setExecutor("bounty", new BountyCommand(this), FeatureManager.Feature.BOUNTY);

        // Warps
        WarpCommand warpCmd = new WarpCommand(this);
        WarpManagerCommand warpManagerCmd = new WarpManagerCommand(this);
        WarpTabCompleter warpTabCompleter = new WarpTabCompleter(this);
        setExecutor("warp", warpCmd, FeatureManager.Feature.WARPS);
        setTabCompleter("warp", warpTabCompleter);
        setExecutor("warpmanager", warpManagerCmd, FeatureManager.Feature.WARPS);
        setTabCompleter("warpmanager", warpTabCompleter);
        setExecutor("setwarp", warpManagerCmd, FeatureManager.Feature.WARPS);
        setTabCompleter("setwarp", warpTabCompleter);
        setExecutor("delwarp", warpManagerCmd, FeatureManager.Feature.WARPS);
        setTabCompleter("delwarp", warpTabCompleter);

        PortalManagerCommand portalManagerCmd = new PortalManagerCommand(this);
        PortalTabCompleter portalTabCompleter = new PortalTabCompleter(this);
        setExecutor("portalmanager", portalManagerCmd, FeatureManager.Feature.PORTALS);
        setTabCompleter("portalmanager", portalTabCompleter);

        // Misc toggles
        setExecutor("nightvision", new NightVisionCommand(this), FeatureManager.Feature.NIGHT_VISION);
        setExecutor("phantom", new PhantomCommand(this), FeatureManager.Feature.PHANTOM);
        setExecutor("findplayer", new FindPlayerCommand(this), FeatureManager.Feature.FIND_PLAYER);
        setExecutor("menu", new MenuCommand(this));
        setExecutor("settings", new SettingsCommand(this), FeatureManager.Feature.SETTINGS);

        // Social / info
        SocialCommand socialCmd = new SocialCommand(this);
        setExecutor("discord", socialCmd, FeatureManager.Feature.SOCIAL);
        setExecutor("twitter", socialCmd, FeatureManager.Feature.SOCIAL);
        setExecutor("store", socialCmd, FeatureManager.Feature.SOCIAL);
        setExecutor("website", socialCmd, FeatureManager.Feature.SOCIAL);
        setExecutor("social", socialCmd, FeatureManager.Feature.SOCIAL);

        setExecutor("rules", new RulesCommand(this), FeatureManager.Feature.RULES);
        setExecutor("ranks", new RanksCommand(this), FeatureManager.Feature.RANKS);
        setExecutor("safety", new SafetyCommand(this), FeatureManager.Feature.SAFETY);
        setExecutor("voicechatconsent", new VoiceChatConsentCommand(this),
                FeatureManager.Feature.VOICE_CHAT);

        FriendsCommand friendsCommand = new FriendsCommand(this);
        setExecutor("friends", friendsCommand, FeatureManager.Feature.FRIENDS);
        setExecutor("friend", friendsCommand, FeatureManager.Feature.FRIENDS);
        setExecutor("follow", friendsCommand, FeatureManager.Feature.FRIENDS);
        setExecutor("unfollow", friendsCommand, FeatureManager.Feature.FRIENDS);
        FriendsTabCompleter friendsTabCompleter = new FriendsTabCompleter(this);
        setTabCompleter("friends", friendsTabCompleter);
        setTabCompleter("friend", friendsTabCompleter);
        setTabCompleter("follow", friendsTabCompleter);
        setTabCompleter("unfollow", friendsTabCompleter);
        setExecutor("whereami", new WhereAmICommand(this));
        setExecutor("help", new HelpCommand(this), FeatureManager.Feature.HELP);
        setExecutor("servers", new ServersCommand(this), FeatureManager.Feature.NETWORK_SERVERS);

        setExecutor("spawner", new SpawnerCommand(this), FeatureManager.Feature.SPAWNERS);
        setExecutor("spawnstash", new SpawnStashCommand(this), FeatureManager.Feature.SPAWN_STASH);
        setExecutor("fakeplayer", new FakePlayerCommand(this), FeatureManager.Feature.STAFF_MODE);
        HideCommand hideCommand = new HideCommand(this);
        setExecutor("hide", hideCommand, FeatureManager.Feature.HIDE);
        setExecutor("disguise", hideCommand, FeatureManager.Feature.HIDE);
        setTabCompleter("hide", hideCommand);
        setTabCompleter("disguise", hideCommand);

        // Admin
        setExecutor("clearlag", new ClearLagCommand(this), FeatureManager.Feature.CLEAR_LAG);
        setExecutor("cuboid", new CuboidCommand(this), FeatureManager.Feature.CUBOIDS);
        AmethystToolCommand amethystToolCommand = new AmethystToolCommand(this);
        setExecutor("amethysttool", amethystToolCommand, FeatureManager.Feature.AMETHYST_TOOLS);
        setTabCompleter("amethysttool", amethystToolCommand);
        amethystToolCommand.registerDynamicAliases();
        UltimateDonutSmp2Command ultimateDonutSmp2Command = new UltimateDonutSmp2Command(this);
        setExecutor("ultimatedonutsmp2", ultimateDonutSmp2Command);
        setTabCompleter("ultimatedonutsmp2", ultimateDonutSmp2Command);
        setExecutor("uds2a", new AdminConfigCommand(this));
        MaintenanceCommand maintenanceCommand = new MaintenanceCommand(this);
        setExecutor("maintenance", maintenanceCommand, FeatureManager.Feature.MAINTENANCE);
        setTabCompleter("maintenance", maintenanceCommand);
        ServerWipeCommand serverWipeCommand = new ServerWipeCommand(this);
        setExecutor("serverwipe", serverWipeCommand);
        setTabCompleter("serverwipe", serverWipeCommand);
        PlayerWipeCommand playerWipeCommand = new PlayerWipeCommand(this);
        setExecutor("playerwipe", playerWipeCommand);
        setTabCompleter("playerwipe", playerWipeCommand);
        PlayerUnwipeCommand playerUnwipeCommand = new PlayerUnwipeCommand(this);
        setExecutor("playerunwipe", playerUnwipeCommand);
        setTabCompleter("playerunwipe", playerUnwipeCommand);

        AnvilModerationCommand anvilModCommand = new AnvilModerationCommand(this);
        setExecutor("amod", anvilModCommand);
        setTabCompleter("amod", anvilModCommand);
    }

    private final Map<String, PluginCommand> pluginCommandCache = new HashMap<>();

    public PluginCommand fetchPluginCommand(String commandName) {
        if (commandName == null) {
            return null;
        }
        String key = commandName.trim().toLowerCase(Locale.ROOT);
        PluginCommand cached = pluginCommandCache.get(key);
        if (cached != null) {
            return cached;
        }
        PluginCommand command = getCommand(key);
        if (command != null) {
            pluginCommandCache.put(key, command);
        }
        return command;
    }

    private void setExecutor(String commandName, CommandExecutor executor, FeatureManager.Feature... requiredFeatures) {
        PluginCommand command = fetchPluginCommand(commandName);
        if (command == null) {
            getLogger().warning("Command missing from plugin.yml: " + commandName);
            return;
        }

        FeatureCommandExecutor featureExecutor = new FeatureCommandExecutor(this, executor, requiredFeatures);
        command.setExecutor(featureExecutor);
        if (executor instanceof TabCompleter) {
            command.setTabCompleter(featureExecutor);
        }
    }

    private void registerGodModeCommand(GodModeCommand executor) {
        PluginCommand command = getCommand("god");
        if (command != null) {
            command.setExecutor(new FeatureCommandExecutor(this, executor));
            return;
        }

        if (!executor.registerDynamically()) {
            getLogger().warning("Command missing from plugin.yml and dynamic registration failed: god");
        }
    }

    @SuppressWarnings("unused")
    private void setTabCompleter(String commandName, TabCompleter tabCompleter) {
        PluginCommand pluginCommand = getCommand(commandName);
        if (pluginCommand == null) {
            getLogger().warning("Command missing from plugin.yml: " + commandName);
            return;
        }
        pluginCommand.setTabCompleter((sender, tabCommand, alias, args) -> {
            if (!isTabCompletionFeatureEnabled(tabCommand.getName())) {
                return java.util.Collections.emptyList();
            }
            var completions = tabCompleter.onTabComplete(sender, tabCommand, alias, args);
            return completions == null ? java.util.Collections.emptyList() : completions;
        });
    }

    private void registerFallbackTabCompleters(TabCompleter tabCompleter) {
        for (String commandName : getDescription().getCommands().keySet()) {
            PluginCommand command = getCommand(commandName);
            if (command == null) {
                getLogger().warning("Command missing from plugin.yml: " + commandName);
                continue;
            }
            command.setTabCompleter(tabCompleter);
        }
    }

    private boolean isTabCompletionFeatureEnabled(String commandName) {
        if (featureManager == null) {
            return true;
        }
        for (FeatureManager.Feature feature : FeatureManager.featuresForCommand(commandName)) {
            if (feature != null && !featureManager.isEnabled(feature)) {
                return false;
            }
        }
        return true;
    }

    private void registerVaultEconomyProvider() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) {
            return;
        }

        getServer().getServicesManager().register(
                net.milkbowl.vault.economy.Economy.class,
                new VaultEconomyHook(this),
                this,
                ServicePriority.Highest);
        getLogger().info("Vault economy provider registered.");
    }

    public void initializeLunarRichPresenceManager() {
        if (!featureManager.isEnabled(FeatureManager.Feature.LUNAR_RICH_PRESENCE)
                || !configManager.getConfig().getBoolean("LUNAR.RICH-PRESENCE.ENABLED", true)) {
            return;
        }

        if (!isClassAvailable("com.lunarclient.apollo.Apollo")) {
            getLogger().warning("Lunar Rich Presence is enabled, but the Apollo plugin/API is not installed.");
            return;
        }

        try {
            lunarRichPresenceManager = new LunarRichPresenceManager(this);
        } catch (Throwable error) {
            lunarRichPresenceManager = null;
            getLogger().log(java.util.logging.Level.WARNING, "Failed to initialize Lunar Rich Presence.", error);
        }
    }

    private void initializeLuckPermsTablistRefreshBridge() {
        if (getServer().getPluginManager().getPlugin("LuckPerms") == null
                && !isClassAvailable("net.luckperms.api.LuckPermsProvider")) {
            return;
        }

        try {
            luckPermsTablistRefreshBridge = new LuckPermsTablistRefreshBridge(this);
            luckPermsTablistRefreshBridge.start();
        } catch (Throwable error) {
            luckPermsTablistRefreshBridge = null;
            getLogger().log(java.util.logging.Level.WARNING, "Failed to initialize LuckPerms tablist refresh bridge.",
                    error);
        }
    }

    private void initializeLuckPermsStaffModeContextBridge() {
        if (getServer().getPluginManager().getPlugin("LuckPerms") == null
                && !isClassAvailable("net.luckperms.api.LuckPermsProvider")) {
            return;
        }

        try {
            luckPermsStaffModeContextBridge = new LuckPermsStaffModeContextBridge(this);
            luckPermsStaffModeContextBridge.start();
        } catch (Throwable error) {
            luckPermsStaffModeContextBridge = null;
            getLogger().log(java.util.logging.Level.WARNING, "Failed to initialize LuckPerms Staff Mode context bridge.",
                    error);
        }
    }

    private void initializeSkinsRestorerTablistRefreshBridge() {
        if (!isClassAvailable("net.skinsrestorer.api.SkinsRestorerProvider")) {
            return;
        }

        try {
            skinsRestorerTablistRefreshBridge = new SkinsRestorerTablistRefreshBridge(this);
            skinsRestorerTablistRefreshBridge.start();
        } catch (Throwable error) {
            skinsRestorerTablistRefreshBridge = null;
            getLogger().log(java.util.logging.Level.WARNING, "Failed to initialize SkinsRestorer tablist refresh bridge.",
                    error);
        }
    }

    private boolean isClassAvailable(String className) {
        try {
            Class.forName(className, false, getClassLoader());
            return true;
        } catch (ClassNotFoundException ignored) {
            return false;
        }
    }

    private boolean checkProtocolLibInstalled() {
        if (!getServer().getPluginManager().isPluginEnabled("ProtocolLib")) {
            getLogger().severe("====================================================");
            getLogger().severe("[UltimateDonutSmp2] ERROR: ProtocolLib is required to run this plugin!");
            getLogger().severe("[UltimateDonutSmp2] Please install ProtocolLib and restart your server.");
            getLogger().severe("[UltimateDonutSmp2] Disabling plugin...");
            getLogger().severe("====================================================");
            return false;
        }
        return true;
    }

    private boolean checkMinecraftVersionSupport() {
        boolean isFolia = isClassAvailable("io.papermc.paper.threadedregions.RegionizedServer");
        String minVersion = MIN_SUPPORTED_MINECRAFT;
        String maxVersion = MAX_SUPPORTED_MINECRAFT;
        String platformName = isFolia ? "Folia" : "Spigot/Paper";

        String bukkitVersion = getServer().getBukkitVersion();
        String mcVersion = minecraftVersion(bukkitVersion);

        String[] parts = mcVersion.split("\\.");
        if (parts.length > 3) {
            mcVersion = parts[0] + "." + parts[1] + "." + parts[2];
        }

        if (!isSupportedMinecraftVersion(mcVersion, minVersion, maxVersion)) {
            getLogger().severe("====================================================");
            getLogger().severe("ERROR: Unsupported Minecraft version!");
            getLogger().severe("Platform detected: " + platformName);
            getLogger().severe("Current MC Version: " + mcVersion);
            getLogger().severe("Supported Range: " + minVersion + " - " + maxVersion);
            getLogger().severe("The plugin is disabling itself.");
            getLogger().severe("====================================================");
            return false;
        }
        return true;
    }

    /** "26.4.1" out of "26.4.1-R0.1-SNAPSHOT" on Spigot and "26.4.1.build.90-beta" on Paper. */
    public static String minecraftVersion(String bukkitVersion) {
        Matcher version = Pattern.compile("^\\s*(\\d+(?:\\.\\d+)*)").matcher(bukkitVersion);
        return version.find() ? version.group(1) : "";
    }

    static final String MIN_SUPPORTED_MINECRAFT = "26.1.2";
    static final String MAX_SUPPORTED_MINECRAFT = "26.4.1";

    /**
     * The upper bound names the newest version that was tested. Later hotfixes of the same line are
     * accepted as well, with "26.4.1" that is every 26.4.x, and only 26.5 and newer are refused.
     */
    static boolean isSupportedMinecraftVersion(String mcVersion, String minVersion, String maxVersion) {
        if (mcVersion == null || mcVersion.isBlank()) {
            return false;
        }
        String[] parts = mcVersion.trim().split("\\.");
        String releaseLine = parts.length >= 2 ? parts[0] + "." + parts[1] : mcVersion.trim();
        return compareVersions(mcVersion, minVersion) >= 0 && compareVersions(releaseLine, maxVersion) <= 0;
    }

    static int compareVersions(String v1, String v2) {
        String[] parts1 = v1.split("\\.");
        String[] parts2 = v2.split("\\.");
        int length = Math.max(parts1.length, parts2.length);
        for (int i = 0; i < length; i++) {
            int p1 = 0;
            if (i < parts1.length) {
                String clean = parts1[i].replaceAll("[^0-9]", "");
                if (!clean.isEmpty()) {
                    try {
                        p1 = Integer.parseInt(clean);
                    } catch (NumberFormatException ignored) {}
                }
            }
            int p2 = 0;
            if (i < parts2.length) {
                String clean = parts2[i].replaceAll("[^0-9]", "");
                if (!clean.isEmpty()) {
                    try {
                        p2 = Integer.parseInt(clean);
                    } catch (NumberFormatException ignored) {}
                }
            }
            if (p1 < p2) return -1;
            if (p1 > p2) return 1;
        }
        return 0;
    }

    // ── Static accessor ───────────────────────────────────────────────────────

    /**
     * Applies a changed cuboid, or a new use of one, without reading all files again (#445). The
     * config in memory already has the change.
     */
    public void refreshCuboidUsers() {
        spawnManager.load();
        shardManager.reloadSettings();
        rtpZoneManager.reloadSettings();
        rtpQueueManager.reload();
        portalManager.loadAll();
    }

    /** Lets the repeating tasks go on with the intervals that are in the config files now. */
    public void refreshTaskIntervals() {
        intervalTasks.forEach(IntervalTask::refresh);
    }

    /** Some of the texts are kept until the next reload, so they are read in the language of the server. */
    public void reloadAllPluginConfigurations() {
        Viewer.run(null, this::reloadConfigurations);
    }

    private void reloadConfigurations() {
        if (teleportManager != null) {
            teleportManager.restoreAllRtpChunkThrottles();
        }
        configManager.reload();
        languageManager.reload();
        var switchedFeatures = featureManager.reload();
        if (dialogManager != null) {
            dialogManager.refreshPauseScreen();
        }
        crashProtectionManager.reload();
        currencyManager.reload();
        optimizationManager.reload();
        warpManager.loadAll();
        spawnManager.load();
        worthManager.reload();
        worthManager.resyncOnlineWorthDisplays();
        if (balancedPriceManager != null) {
            balancedPriceManager.reload();
        }
        farmingMetaManager.load();
        moneyNametagManager.reload();
        filterManager.reload();
        enchantmentsManager.reload();
        shopManager.reload();
        ordersManager.reload();
        duelManager.reload();
        ffaManager.reload();
        pvpManager.reload();
        pvpMatchManager.reload();
        auctionHouseManager.reload();
        if (auctionOrderBotManager != null) {
            auctionOrderBotManager.reload();
        }
        rtpManager.reload();
        rtpQueueManager.reload();
        portalManager.loadAll();
        crateManager.reload();
        crateVisualManager.reload();
        keyAllManager.reload();
        shardManager.reloadSettings();
        rtpZoneManager.reloadSettings();
        firstJoinSpawnManager.reloadSettings();
        respawnRtpManager.reloadSettings();
        enderChestManager.reload();
        if (offenseManager != null) {
            offenseManager.reload();
        }
        freezeManager.reload();
        staffModeManager.reload();
        invseeManager.reload();
        configManager.reloadSpawners();
        configManager.reloadSpawnStash();
        configManager.reloadNetwork();
        configManager.reloadDatabase();
        configManager.reloadDiscord();
        spawnerManager.reload();
        spawnStashManager.reload();
        fakePlayerManager.reload();
        hideManager.reload();
        voiceChatConsentManager.refreshSettings();
        networkStatusManager.reload();
        networkStaffChatManager.reload();
        networkStaffAlertManager.reload();
        crossServerManager.reload();
        discordWebhookManager.reload();
        if (maintenanceManager != null) {
            maintenanceManager.load();
        }
        // networkStaffChatManager.reload() reloads Redis, which drops every subscription. Orders,
        // duels and maintenance subscribed before that, so they have to subscribe again here.
        ordersManager.initializeNetworkSync();
        duelManager.initializeCrossServer();
        if (maintenanceManager != null) {
            maintenanceManager.initializeRedisListener();
        }
        if (anvilModerationManager != null) {
            anvilModerationManager.load();
        }
        if (updateManager != null) {
            updateManager.checkForUpdates();
        }
        refreshTaskIntervals();
        switchedFeatures.forEach(featureManager::applyRuntimeState);
        leaderboardManager.invalidateAll();
        scoreboardManager.updateAll();
        tablistManager.updateAll();
        if (lunarRichPresenceManager != null) {
            lunarRichPresenceManager.reload();
        } else {
            initializeLunarRichPresenceManager();
        }

        if (playerDataManager != null) {
            playerDataManager.refreshRemovedSettingOptions();
        }

        for (Player player : getServer().getOnlinePlayers()) {
            tablistManager.updateTablistName(player);
            worthManager.clearWorthDisplay(player);
            worthManager.syncWorthDisplay(player);
        }

        com.bx.ultimateDonutSmp2.managers.SellStatsExporter.restartEmbeddedHttpServer(this);

        syncCommands();
    }

    public static UltimateDonutSmp2 getInstance() {
        return instance;
    }

    public NamespacedKey getKey(String key) {
        return new NamespacedKey(this, key);
    }

    public SpigotScheduler getSpigotScheduler() {
        return SpigotScheduler;
    }

    // ── Getters ───────────────────────────────────────────────────────────────

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public LanguageManager getLanguageManager() {
        return languageManager;
    }

    public PlayerSettingToggles getPlayerSettingToggles() {
        return playerSettingToggles;
    }

    /** Null when the server cannot render dialogs, so callers fall back to their chest menu. */
    public com.bx.ultimateDonutSmp2.dialogs.DialogManager getDialogManager() {
        return dialogManager;
    }

    /** The screens that only exist as dialogs, as chests for servers without dialogs. */
    public com.bx.ultimateDonutSmp2.dialogs.ChestDialogs getChestDialogs() {
        return chestDialogs;
    }

    public com.bx.ultimateDonutSmp2.menus.MenuNavigationTracker getMenuNavigationTracker() {
        return menuNavigationTracker;
    }

    public UpdateManager getUpdateManager() {
        return updateManager;
    }

    public CurrencyManager getCurrencyManager() {
        return currencyManager;
    }

    public FeatureManager getFeatureManager() {
        return featureManager;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public PlayerLogsManager getPlayerLogsManager() {
        return playerLogsManager;
    }

    public PlayerDataManager getPlayerDataManager() {
        return playerDataManager;
    }

    public JoinSessionPreloader getJoinSessionPreloader() {
        return joinSessionPreloader;
    }

    public StartupJoinWarmup getStartupJoinWarmup() {
        return startupJoinWarmup;
    }

    public MovementChunkWarmup getMovementChunkWarmup() {
        return movementChunkWarmup;
    }

    public PlayerVisibilityManager getPlayerVisibilityManager() {
        return playerVisibilityManager;
    }

    public ExplosionParticleFilter getExplosionParticleFilter() {
        return explosionParticleFilter;
    }

    public EconomyManager getEconomyManager() {
        return economyManager;
    }

    public ChatManager getChatManager() {
        return chatManager;
    }

    public IgnoreManager getIgnoreManager() {
        return ignoreManager;
    }

    public FriendsManager getFriendsManager() {
        return friendsManager;
    }

    public PrivateMessageManager getPrivateMessageManager() {
        return privateMessageManager;
    }

    public TeamManager getTeamManager() {
        return teamManager;
    }

    public HomeManager getHomeManager() {
        return homeManager;
    }

    public PlayerSkinManager getPlayerSkinManager() {
        return playerSkinManager;
    }

    public BountyManager getBountyManager() {
        return bountyManager;
    }

    public WarpManager getWarpManager() {
        return warpManager;
    }

    public CuboidManager getCuboidManager() {
        return cuboidManager;
    }

    public SpawnManager getSpawnManager() {
        return spawnManager;
    }

    public SpawnStashManager getSpawnStashManager() {
        return spawnStashManager;
    }

    public FakePlayerManager getFakePlayerManager() {
        return fakePlayerManager;
    }

    public HideManager getHideManager() {
        return hideManager;
    }

    public VoiceChatConsentManager getVoiceChatConsentManager() {
        return voiceChatConsentManager;
    }

    public CombatManager getCombatManager() {
        return combatManager;
    }

    public FastCrystalManager getFastCrystalManager() {
        return fastCrystalManager;
    }

    public TPAManager getTPAManager() {
        return tpaManager;
    }

    public ShardManager getShardManager() {
        return shardManager;
    }

    public ClearLagManager getClearLagManager() {
        return clearLagManager;
    }

    public CrateManager getCrateManager() {
        return crateManager;
    }

    public CrateVisualManager getCrateVisualManager() {
        return crateVisualManager;
    }

    public KeyAllManager getKeyAllManager() {
        return keyAllManager;
    }

    public AFKManager getAFKManager() {
        return afkManager;
    }

    public HoverStatsManager getHoverStatsManager() {
        return hoverStatsManager;
    }

    public WorthManager getWorthManager() {
        return worthManager;
    }

    public BalancedPriceManager getBalancedPriceManager() {
        return balancedPriceManager;
    }

    public FarmingMetaManager getFarmingMetaManager() {
        return farmingMetaManager;
    }

    public MoneyNametagManager getMoneyNametagManager() {
        return moneyNametagManager;
    }

    public ShopManager getShopManager() {
        return shopManager;
    }

    public OrdersManager getOrdersManager() {
        return ordersManager;
    }

    public BedrockScreens getBedrockScreens() {
        return bedrockScreens;
    }

    public BedrockSetup getBedrockSetup() {
        return bedrockSetup;
    }

    public OrdersBedrockManager getOrdersBedrockManager() {
        return ordersBedrockManager;
    }

    public boolean openQuickBuyBedrockCatalogue(Player player, int targetSlot) {
        if (quickBuyBedrockManager == null || player == null) {
            return false;
        }
        return quickBuyBedrockManager.openCatalogue(player, targetSlot, "", 0);
    }

    public QuickBuyBedrockManager getQuickBuyBedrockManager() {
        return quickBuyBedrockManager;
    }

    public QuickBuySearchPrompt getQuickBuySearchPrompt() {
        return quickBuySearchPrompt;
    }

    public BedrockChatPrompt getBedrockChatPrompt() {
        return bedrockChatPrompt;
    }

    public HomeBedrockManager getHomeBedrockManager() {
        return homeBedrockManager;
    }

    public PingManager getPingManager() {
        return pingManager;
    }

    public EnchantmentsManager getEnchantmentsManager() {
        return enchantmentsManager;
    }

    public FilterManager getFilterManager() {
        return filterManager;
    }

    public DuelManager getDuelManager() {
        return duelManager;
    }

    public FfaManager getFfaManager() {
        return ffaManager;
    }

    public PvpManager getPvpManager() {
        return pvpManager;
    }

    public PvpMatchManager getPvpMatchManager() {
        return pvpMatchManager;
    }

    public AuctionHouseManager getAuctionHouseManager() {
        return auctionHouseManager;
    }

    public AuctionOrderBotManager getAuctionOrderBotManager() {
        return auctionOrderBotManager;
    }

    public ServerNotificationManager getServerNotificationManager() {
        return serverNotificationManager;
    }

    public LeaderboardManager getLeaderboardManager() {
        return leaderboardManager;
    }

    public ScoreboardManager getScoreboardManager() {
        return scoreboardManager;
    }

    public TablistManager getTablistManager() {
        return tablistManager;
    }

    public TeleportManager getTeleportManager() {
        return teleportManager;
    }

    public RTPManager getRtpManager() {
        return rtpManager;
    }

    public RTPZoneManager getRtpZoneManager() {
        return rtpZoneManager;
    }

    public RTPQueueManager getRtpQueueManager() {
        return rtpQueueManager;
    }

    public FirstJoinSpawnManager getFirstJoinSpawnManager() {
        return firstJoinSpawnManager;
    }

    public RespawnRtpManager getRespawnRtpManager() {
        return respawnRtpManager;
    }

    public PortalManager getPortalManager() {
        return portalManager;
    }

    public AmethystToolsManager getAmethystToolsManager() {
        return amethystToolsManager;
    }

    public EnderChestManager getEnderChestManager() {
        return enderChestManager;
    }

    public EnderPearlManager getEnderPearlManager() {
        return enderPearlManager;
    }

    public FreezeManager getFreezeManager() {
        return freezeManager;
    }

    public GodModeManager getGodModeManager() {
        return godModeManager;
    }

    public StaffModeManager getStaffModeManager() {
        return staffModeManager;
    }

    public InvseeManager getInvseeManager() {
        return invseeManager;
    }

    public LuckPermsStaffModeContextBridge getLuckPermsStaffModeContextBridge() {
        return luckPermsStaffModeContextBridge;
    }

    public ProfileViewerManager getProfileViewerManager() {
        return profileViewerManager;
    }

    public PunishmentManager getPunishmentManager() {
        return punishmentManager;
    }

    public OffenseManager getOffenseManager() {
        return offenseManager;
    }

    public AnvilModerationManager getAnvilModerationManager() {
        return anvilModerationManager;
    }

    public StatsWipeManager getStatsWipeManager() {
        return statsWipeManager;
    }

    public PlayerWipeManager getPlayerWipeManager() {
        return playerWipeManager;
    }

    public PlayerUnwipeManager getPlayerUnwipeManager() {
        return playerUnwipeManager;
    }

    public ServerWipeManager getServerWipeManager() {
        return serverWipeManager;
    }

    public SpawnerManager getSpawnerManager() {
        return spawnerManager;
    }

    public NetworkStatusManager getNetworkStatusManager() {
        return networkStatusManager;
    }

    public RedisManager getRedisManager() {
        return redisManager;
    }

    public MaintenanceManager getMaintenanceManager() {
        return maintenanceManager;
    }

    public NetworkStaffChatManager getNetworkStaffChatManager() {
        return networkStaffChatManager;
    }

    public NetworkStaffAlertManager getNetworkStaffAlertManager() {
        return networkStaffAlertManager;
    }

    public CrossServerManager getCrossServerManager() {
        return crossServerManager;
    }

    public DiscordWebhookManager getDiscordWebhookManager() {
        return discordWebhookManager;
    }

    public LunarRichPresenceManager getLunarRichPresenceManager() {
        return lunarRichPresenceManager;
    }

    public OptimizationManager getOptimizationManager() {
        return optimizationManager;
    }

    public CrashProtectionManager getCrashProtectionManager() {
        return crashProtectionManager;
    }

    public void syncCommands() {
        if (getDescription() == null || getDescription().getCommands() == null) {
            return;
        }
        for (String commandName : getDescription().getCommands().keySet()) {
            FeatureManager.Feature[] features = FeatureManager.featuresForCommand(commandName);
            if (features != null && features.length > 0) {
                syncCommandState(commandName, features);
            }
        }
        if (getServer() != null) {
            for (org.bukkit.entity.Player player : getServer().getOnlinePlayers()) {
                try {
                    player.updateCommands();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private void syncCommandState(String commandName, FeatureManager.Feature... features) {
        boolean enabled = featureManager.areEnabled(features);
        boolean unregisterMode = featureManager.getDisabledCommandAction() == FeatureManager.DisabledCommandAction.UNREGISTER;
        PluginCommand command = fetchPluginCommand(commandName);
        if (command == null) {
            return;
        }

        try {
            Method method = getServer().getClass().getMethod("getCommandMap");
            CommandMap commandMap = (CommandMap) method.invoke(getServer());

            Field knownCommandsField = SimpleCommandMap.class.getDeclaredField("knownCommands");
            knownCommandsField.setAccessible(true);
            @SuppressWarnings("unchecked")
            Map<String, Command> knownCommands = (Map<String, Command>) knownCommandsField.get(commandMap);

            List<String> names = new ArrayList<>();
            names.add(commandName);
            names.addAll(command.getAliases());
            String fallbackPrefix = getDescription().getName().toLowerCase(Locale.ROOT);
            names.addAll(names.stream().map(name -> fallbackPrefix + ":" + name).toList());

            // Paper builds the command list of a player in the background and fails with an error when
            // the map changes meanwhile, so a name that is right already is left alone.
            if (enabled || !unregisterMode) {
                command.register(commandMap);
                for (String name : names) {
                    if (knownCommands.get(name) != command) {
                        knownCommands.put(name, command);
                    }
                }
            } else {
                command.unregister(commandMap);
                for (String name : names) {
                    if (knownCommands.get(name) == command) {
                        knownCommands.remove(name);
                    }
                }
            }
        } catch (Exception e) {
            getLogger().log(Level.WARNING, "Failed to sync command state for: " + commandName, e);
        }
    }
}
