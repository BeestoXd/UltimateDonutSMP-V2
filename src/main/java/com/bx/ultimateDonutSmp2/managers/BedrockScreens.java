package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.menus.BaseMenu;
import com.bx.ultimateDonutSmp2.utils.BedrockPlayers;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;
import java.util.function.Predicate;

/**
 * Opens menus for Bedrock players at a moment their client can take them.
 *
 * <p>A Bedrock client plays an animation when a chest or a form goes away, and a chest that arrives in
 * the meantime is taken down with it (#386). So the old screen is closed first and the new one follows
 * once the animation is over. A menu that is waiting counts as open: if it never makes it to the
 * screen, it is still closed properly, because some menus hold items that have to go back.
 */
public final class BedrockScreens implements Listener {

    /** From one screen going away to the next chest. Clients kept chests from 450 ms on. */
    static final long SETTLE_MILLIS = 550L;
    /** Nobody closes a menu this fast. The client threw it out by itself. */
    static final long BOUNCE_MILLIS = 400L;
    /** How long a chest can hang behind an open chat screen before the client gives it up. */
    static final long BEHIND_CHAT_MILLIS = 2_500L;
    static final long CHAT_PATIENCE_MILLIS = 60_000L;
    /** Between two tries while the chat is open. Looking around ends the wait early. */
    static final long CHAT_RETRY_MILLIS = 3_000L;
    private static final int MAX_BOUNCES = 2;
    private static final long MILLIS_PER_TICK = 50L;

    /** Runs something for a player a number of ticks from now. */
    public interface Delay {
        void run(Player player, Runnable task, long ticks);
    }

    private record Opening(BaseMenu menu, int attempt, long at) {
    }

    private final Predicate<Player> bedrock;
    private final Predicate<Player> containerOpen;
    private final Delay delay;
    private final LongSupplier clock;
    private final Map<UUID, Long> screenGoneAt = new ConcurrentHashMap<>();
    private final Map<UUID, Long> chatOpenUntil = new ConcurrentHashMap<>();
    private final Map<UUID, Opening> waiting = new ConcurrentHashMap<>();
    private final Map<UUID, Opening> shown = new ConcurrentHashMap<>();

    public BedrockScreens(Delay delay) {
        this(BedrockPlayers::isBedrock, BedrockScreens::hasContainerOpen, delay,
                () -> System.nanoTime() / 1_000_000L);
    }

    BedrockScreens(
            Predicate<Player> bedrock,
            Predicate<Player> containerOpen,
            Delay delay,
            LongSupplier clock
    ) {
        this.bedrock = bedrock;
        this.containerOpen = containerOpen;
        this.delay = delay;
        this.clock = clock;
    }

    /**
     * Takes over opening {@code menu} when the player's client isn't ready for it yet.
     *
     * @return false when the caller can open it right away, which is always the case for Java players
     */
    public boolean defer(Player player, BaseMenu menu) {
        if (player == null || menu == null || !bedrock.test(player)) {
            return false;
        }
        UUID id = player.getUniqueId();
        Opening replaced = waiting.remove(id);
        if (replaced != null && replaced.menu() != menu) {
            replaced.menu().onClose(player);
        }
        if (containerOpen.test(player)) {
            // Before the new menu exists on the server: closing it afterwards would name the wrong
            // window, and the client would keep the old chest.
            player.closeInventory();
            screenGone(player);
        }
        long wait = remainingMillis(id);
        if (wait <= 0L) {
            shown.put(id, new Opening(menu, 0, clock.getAsLong()));
            return false;
        }
        schedule(player, menu, 0, wait);
        return true;
    }

    /**
     * Runs something that may open a screen this class doesn't see, such as a command button that
     * belongs to another plugin's menu. Java players get it on the next tick.
     */
    public void afterScreen(Player player, Runnable task) {
        long wait = bedrock.test(player) ? remainingMillis(player.getUniqueId()) : 0L;
        delay.run(player, task, ticks(wait));
    }

    /** A chest, a form or a dialog just left this player's screen. */
    public void screenGone(Player player) {
        if (player != null && bedrock.test(player)) {
            screenGoneAt.put(player.getUniqueId(), clock.getAsLong());
        }
    }

    /**
     * The player answered in chat. Bedrock leaves the chat screen open after that, and no chest can
     * open behind it, so the next menu is offered again until they have closed it (#388).
     */
    public void chatIsOpen(Player player) {
        if (player != null && bedrock.test(player)) {
            chatOpenUntil.put(player.getUniqueId(), clock.getAsLong() + CHAT_PATIENCE_MILLIS);
        }
    }

    /** Nobody can look around with the chat in front of them, so it is gone by now. */
    void looksAround(Player player) {
        UUID id = player.getUniqueId();
        if (chatOpenUntil.remove(id) == null) {
            return;
        }
        Opening opening = waiting.remove(id);
        if (opening != null) {
            schedule(player, opening.menu(), 0, SETTLE_MILLIS);
        }
    }

    /**
     * Whether a menu was closed by the client without the player having seen it. It is opened again
     * then, and must not be treated as closed.
     */
    public boolean reopens(Player player, BaseMenu menu, boolean closedByPlayer) {
        if (player == null) {
            return false;
        }
        UUID id = player.getUniqueId();
        Opening opening = shown.get(id);
        if (opening == null || opening.menu() != menu) {
            return false;
        }
        shown.remove(id);
        if (!closedByPlayer || !player.isOnline()) {
            return false;
        }
        long now = clock.getAsLong();
        long open = now - opening.at();
        boolean bounced = open < BOUNCE_MILLIS && opening.attempt() < MAX_BOUNCES;
        boolean behindChat = open < BEHIND_CHAT_MILLIS && now < chatOpenUntil.getOrDefault(id, 0L);
        if (!bounced && !behindChat) {
            chatOpenUntil.remove(id);
            return false;
        }
        schedule(player, menu, opening.attempt() + 1, behindChat ? CHAT_RETRY_MILLIS : SETTLE_MILLIS);
        return true;
    }

    /** Whether {@code menu} is about to appear on the player's screen. */
    public boolean isWaiting(Player player, BaseMenu menu) {
        Opening opening = player == null ? null : waiting.get(player.getUniqueId());
        return opening != null && opening.menu() == menu;
    }

    /** Whether any menu is about to appear on the player's screen. */
    public boolean isWaiting(Player player) {
        return player != null && waiting.containsKey(player.getUniqueId());
    }

    /** Gives up on a waiting menu, and closes it the way a menu on screen would be. */
    public void discard(Player player) {
        Opening opening = player == null ? null : waiting.remove(player.getUniqueId());
        if (opening != null) {
            opening.menu().onClose(player);
        }
    }

    public void shutdown() {
        for (UUID id : waiting.keySet()) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) {
                discard(player);
            }
        }
        waiting.clear();
        shown.clear();
    }

    private void schedule(Player player, BaseMenu menu, int attempt, long waitMillis) {
        UUID id = player.getUniqueId();
        Opening opening = new Opening(menu, attempt, clock.getAsLong());
        waiting.put(id, opening);
        delay.run(player, () -> {
            if (!waiting.remove(id, opening)) {
                return;
            }
            if (!player.isOnline() || containerOpen.test(player)) {
                menu.onClose(player);
                return;
            }
            shown.put(id, new Opening(menu, attempt, clock.getAsLong()));
            menu.showNow(player);
        }, ticks(waitMillis));
    }

    private static long ticks(long millis) {
        return Math.max(1L, (millis + MILLIS_PER_TICK - 1L) / MILLIS_PER_TICK);
    }

    private long remainingMillis(UUID id) {
        Long gone = screenGoneAt.get(id);
        return gone == null ? 0L : gone + SETTLE_MILLIS - clock.getAsLong();
    }

    private static boolean hasContainerOpen(Player player) {
        return player.getOpenInventory() != null && isContainer(player.getOpenInventory().getType().name());
    }

    /** The player's own inventory screen is always "open" and doesn't count. */
    private static boolean isContainer(String inventoryType) {
        return !"CRAFTING".equals(inventoryType) && !"CREATIVE".equals(inventoryType);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player && isContainer(event.getInventory().getType().name())) {
            screenGone(player);
        }
    }

    /** A click proves that the menu is on screen, so the chat can't be in front of it any more. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClick(InventoryClickEvent event) {
        chatOpenUntil.remove(event.getWhoClicked().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (chatOpenUntil.isEmpty() || event.getTo() == null) {
            return;
        }
        // Being pushed around doesn't count, that happens behind the chat as well.
        if (event.getFrom().getYaw() != event.getTo().getYaw()
                || event.getFrom().getPitch() != event.getTo().getPitch()) {
            looksAround(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        discard(player);
        UUID id = player.getUniqueId();
        screenGoneAt.remove(id);
        chatOpenUntil.remove(id);
        shown.remove(id);
    }
}
