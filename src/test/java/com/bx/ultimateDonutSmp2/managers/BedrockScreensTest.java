package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.menus.BaseMenu;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A Bedrock client closes a chest that arrives while the previous screen is still going away, so
 * nothing behind a first menu could be used there (#386).
 */
class BedrockScreensTest {

    private static final UUID ID = UUID.fromString("00000000-0000-0000-0009-000000000001");

    private long now = 1_000_000L;
    private boolean bedrock = true;
    private boolean online = true;
    private boolean containerOpen;
    private final List<String> calls = new ArrayList<>();
    private final List<Scheduled> scheduled = new ArrayList<>();
    private final Player player = player();
    private final BedrockScreens screens = new BedrockScreens(
            ignored -> bedrock,
            ignored -> containerOpen,
            (target, task, ticks) -> scheduled.add(new Scheduled(task, now + ticks * 50L)),
            () -> now
    );

    @Test
    void javaPlayersGetEveryMenuAtOnce() {
        bedrock = false;
        containerOpen = true;
        assertFalse(screens.defer(player, new Menu("next")));
        assertTrue(calls.isEmpty(), "their open chest is replaced, not closed first");
    }

    @Test
    void theFirstMenuOpensAtOnceOnBedrockToo() {
        assertFalse(screens.defer(player, new Menu("first")));
        assertTrue(scheduled.isEmpty());
    }

    @Test
    void aSecondMenuClosesTheFirstAndWaitsForTheClient() {
        containerOpen = true;
        Menu second = new Menu("second");
        assertTrue(screens.defer(player, second));
        assertEquals(List.of("closeInventory"), calls);
        assertTrue(screens.isWaiting(player, second), "it counts as open while it waits");

        advance(BedrockScreens.SETTLE_MILLIS - 100L);
        assertEquals(List.of("closeInventory"), calls);
        advance(100L);
        assertEquals(List.of("closeInventory", "open", "shown second"), calls);
        assertFalse(screens.isWaiting(player));
    }

    @Test
    void onlyTheRestOfTheWaitIsLeftAfterAForm() {
        screens.screenGone(player);
        now += 300L;
        assertTrue(screens.defer(player, new Menu("menu")));
        assertEquals(now + 250L, scheduled.getFirst().at());
    }

    @Test
    void aMenuThatNeverAppearedStillGivesItsItemsBack() {
        screens.screenGone(player);
        screens.defer(player, new Menu("listing"));
        screens.discard(player);
        assertEquals(List.of("closed listing"), calls);
        advance(1_000L);
        assertEquals(List.of("closed listing"), calls, "and it doesn't open later");
    }

    @Test
    void theNewerMenuWins() {
        screens.screenGone(player);
        screens.defer(player, new Menu("old"));
        screens.defer(player, new Menu("new"));
        advance(1_000L);
        assertEquals(List.of("closed old", "open", "shown new"), calls);
    }

    @Test
    void openingTheSameMenuTwiceDoesNotReturnItsItems() {
        screens.screenGone(player);
        Menu menu = new Menu("listing");
        screens.defer(player, menu);
        screens.defer(player, menu);
        advance(1_000L);
        assertEquals(List.of("open", "shown listing"), calls);
    }

    @Test
    void somethingElseOnScreenIsNotReplaced() {
        screens.screenGone(player);
        screens.defer(player, new Menu("listing"));
        containerOpen = true;
        advance(1_000L);
        assertEquals(List.of("closed listing"), calls);
    }

    @Test
    void aMenuTheClientThrewOutComesBackTwiceAtMost() {
        Menu menu = new Menu("menu");
        screens.defer(player, menu);
        for (int attempt = 0; attempt < 2; attempt++) {
            now += 100L;
            assertTrue(screens.reopens(player, menu, true));
            advance(BedrockScreens.SETTLE_MILLIS + 50L);
        }
        now += 100L;
        assertFalse(screens.reopens(player, menu, true));
    }

    @Test
    void aMenuClosedByThePlayerStaysClosed() {
        Menu menu = new Menu("menu");
        screens.defer(player, menu);
        now += BedrockScreens.BOUNCE_MILLIS;
        assertFalse(screens.reopens(player, menu, true));
        assertTrue(scheduled.isEmpty());
    }

    @Test
    void aMenuBehindTheChatKeepsComingUntilTheChatIsClosed() {
        screens.chatIsOpen(player);
        Menu menu = new Menu("results");
        screens.defer(player, menu);
        for (int attempt = 0; attempt < 5; attempt++) {
            now += 1_200L;
            assertTrue(screens.reopens(player, menu, true), "attempt " + attempt);
            assertTrue(screens.isWaiting(player, menu));
            advance(BedrockScreens.CHAT_RETRY_MILLIS + 50L);
        }
        now += 10_000L;
        assertFalse(screens.reopens(player, menu, true), "it was on screen long enough to be read");
    }

    @Test
    void lookingAroundShowsThatTheChatIsClosed() {
        screens.chatIsOpen(player);
        Menu menu = new Menu("results");
        screens.defer(player, menu);
        now += 1_200L;
        assertTrue(screens.reopens(player, menu, true));

        now += 300L;
        screens.looksAround(player);
        advance(BedrockScreens.SETTLE_MILLIS);
        assertEquals(List.of("open", "shown results"), calls, "no need to wait for the next try");

        now += 1_200L;
        assertFalse(screens.reopens(player, menu, true), "this time the player closed it");
        advance(BedrockScreens.CHAT_RETRY_MILLIS);
        assertEquals(List.of("open", "shown results"), calls);
    }

    @Test
    void theChatIsGivenUpAfterAMinute() {
        screens.chatIsOpen(player);
        Menu menu = new Menu("results");
        now += BedrockScreens.CHAT_PATIENCE_MILLIS;
        screens.defer(player, menu);
        now += 1_200L;
        assertFalse(screens.reopens(player, menu, true));
    }

    @Test
    void commandButtonsWaitForTheClientAsWell() {
        screens.afterScreen(player, () -> calls.add("command"));
        assertEquals(now + 50L, scheduled.getLast().at(), "nothing was on screen");

        screens.screenGone(player);
        screens.afterScreen(player, () -> calls.add("command"));
        assertEquals(now + BedrockScreens.SETTLE_MILLIS, scheduled.getLast().at());

        bedrock = false;
        screens.afterScreen(player, () -> calls.add("command"));
        assertEquals(now + 50L, scheduled.getLast().at(), "Java players don't have to wait");
    }

    @Test
    void leavingDoesNotReopenAnything() {
        Menu menu = new Menu("menu");
        screens.defer(player, menu);
        now += 100L;
        online = false;
        assertFalse(screens.reopens(player, menu, true));
    }

    private void advance(long millis) {
        long end = now + millis;
        for (Scheduled task : List.copyOf(scheduled)) {
            if (task.at() <= end) {
                scheduled.remove(task);
                now = task.at();
                task.task().run();
            }
        }
        now = end;
    }

    private record Scheduled(Runnable task, long at) {
    }

    private final class Menu extends BaseMenu {

        private final String name;

        private Menu(String name) {
            super(null, name, 27);
            this.name = name;
        }

        @Override
        public void build(Player viewer) {
        }

        @Override
        protected void onShown(Player viewer) {
            calls.add("shown " + name);
        }

        @Override
        public void onClose(Player viewer) {
            calls.add("closed " + name);
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    private Player player() {
        return (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
                (self, method, args) -> switch (method.getName()) {
                    case "getUniqueId" -> ID;
                    case "isOnline" -> online;
                    case "closeInventory" -> {
                        calls.add("closeInventory");
                        containerOpen = false;
                        yield null;
                    }
                    case "openInventory" -> {
                        calls.add("open");
                        yield null;
                    }
                    case "hashCode" -> ID.hashCode();
                    case "equals" -> self == args[0];
                    default -> null;
                });
    }
}
