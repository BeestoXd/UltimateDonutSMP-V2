package com.bx.ultimateDonutSmp2.listeners;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.models.PlayerData;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.PlayerSettingUtils;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.TranslatableComponent;
import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.advancement.Advancement;
import org.bukkit.advancement.AdvancementDisplayType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerAdvancementDoneEvent;
import org.bukkit.event.world.WorldLoadEvent;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.util.Locale;
import java.util.UUID;

public class PlayerAdvancementDoneListener implements Listener {

    private static final MethodHandle ADVANCEMENT_SET;

    static {
        MethodHandle advSet = null;
        try {
            Method m = PlayerAdvancementDoneEvent.class.getMethod("message");
            Class<?> componentClass = m.getReturnType();
            if (componentClass != null && !"java.lang.String".equals(componentClass.getName())) {
                advSet = MethodHandles.lookup().unreflect(
                        PlayerAdvancementDoneEvent.class.getMethod("message", componentClass));
            }
        } catch (Throwable ignored) {
        }
        ADVANCEMENT_SET = advSet;
    }

    private final UltimateDonutSmp2 plugin;

    public PlayerAdvancementDoneListener(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
        disableVanillaAnnouncements();
    }

    private void disableVanillaAnnouncements() {
        for (World world : Bukkit.getWorlds()) {
            setAnnounceAdvancements(world, false);
        }
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        setAnnounceAdvancements(event.getWorld(), false);
    }

    @SuppressWarnings("unchecked")
    private void setAnnounceAdvancements(World world, boolean value) {
        if (world == null) {
            return;
        }
        try {
            GameRule<Boolean> rule = (GameRule<Boolean>) GameRule.getByName("announceAdvancements");
            if (rule != null) {
                world.setGameRule(rule, value);
            }
        } catch (Throwable ignored) {
        }
    }

    public static void clearAdvancementMessage(PlayerAdvancementDoneEvent event) {
        if (ADVANCEMENT_SET != null && event != null) {
            try {
                ADVANCEMENT_SET.invokeWithArguments(event, (Object) null);
            } catch (Throwable ignored) {
            }
        }
    }

    @EventHandler
    public void onAdvancementDone(PlayerAdvancementDoneEvent event) {
        clearAdvancementMessage(event);

        Advancement adv = event.getAdvancement();
        if (adv.getDisplay() == null) {
            return;
        }

        Player player = event.getPlayer();
        String title = adv.getDisplay().getTitle();
        if (title == null || title.isEmpty()) {
            return;
        }

        String displayName = plugin.getHideManager() != null 
                ? plugin.getHideManager().publicName(player) 
                : player.getDisplayName();
        BaseComponent announcement = announcement(displayName, adv.getDisplay().getType(), adv.getKey(), title);

        plugin.getSpigotScheduler().forEachOnlinePlayer(p -> {
            if (shouldReceiveAdvancement(p, player.getUniqueId())) {
                p.spigot().sendMessage(announcement);
            }
        });
    }

    /** In the words of the game, so every client shows it in its own language. */
    static BaseComponent announcement(
            String displayName,
            AdvancementDisplayType type,
            NamespacedKey key,
            String title
    ) {
        BaseComponent name = new TextComponent(title);
        if (NamespacedKey.MINECRAFT.equals(key.getNamespace())) {
            TranslatableComponent translated = new TranslatableComponent(
                    "advancements." + key.getKey().replace('/', '.') + ".title");
            translated.setFallback(title);
            name = translated;
        }
        TextComponent bracket = new TextComponent("[");
        bracket.addExtra(name);
        bracket.addExtra("]");
        bracket.setColor(type == AdvancementDisplayType.GOAL ? ChatColor.GOLD
                : type == AdvancementDisplayType.CHALLENGE ? ChatColor.DARK_PURPLE
                : ChatColor.GREEN);

        String frame = type == null ? "task" : type.name().toLowerCase(Locale.ROOT);
        TranslatableComponent line = new TranslatableComponent(
                "chat.type.advancement." + frame, ColorUtils.toBaseComponent(displayName), bracket);
        line.setColor(ChatColor.GRAY);
        return line;
    }

    private boolean shouldReceiveAdvancement(Player receiver, UUID subject) {
        PlayerData receiverData = plugin.getPlayerDataManager().get(receiver);
        return PlayerSettingUtils.showsMessageAbout(plugin,
                receiverData == null ? null : receiverData.getAdvancementMessagesChoice(),
                receiver.getUniqueId(), subject);
    }
}
