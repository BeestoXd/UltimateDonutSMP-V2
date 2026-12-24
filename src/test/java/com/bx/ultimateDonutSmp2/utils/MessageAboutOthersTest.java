package com.bx.ultimateDonutSmp2.utils;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.FriendsManager;
import com.bx.ultimateDonutSmp2.models.PlayerData;
import com.bx.ultimateDonutSmp2.models.ThreeChoice;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sun.misc.Unsafe;

import java.lang.reflect.Field;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Who sees that somebody died, joined or got an advancement (#442). */
class MessageAboutOthersTest {

    private static final UUID VIEWER = UUID.randomUUID();
    private static final UUID FOLLOWED = UUID.randomUUID();
    private static final UUID STRANGER = UUID.randomUUID();

    private UltimateDonutSmp2 plugin;

    @BeforeEach
    void theViewerFollowsOnePlayer() throws Exception {
        plugin = allocate(UltimateDonutSmp2.class);
        Field friends = UltimateDonutSmp2.class.getDeclaredField("friendsManager");
        friends.setAccessible(true);
        friends.set(plugin, allocate(OneFriend.class));
    }

    @Test
    void anyoneShowsEverybody() {
        assertTrue(shows(ThreeChoice.ANYONE, STRANGER));
        assertTrue(shows(null, STRANGER), "a player without stored settings sees the feed");
    }

    @Test
    void friendsShowsOnlyThePeopleTheViewerFollows() {
        assertTrue(shows(ThreeChoice.FRIENDS_FOLLOWED, FOLLOWED));
        assertTrue(shows(ThreeChoice.FRIENDS_FOLLOWED, VIEWER), "their own messages belong to them");
        assertFalse(shows(ThreeChoice.FRIENDS_FOLLOWED, STRANGER));
    }

    @Test
    void offShowsNobody() {
        assertFalse(shows(ThreeChoice.OFF, FOLLOWED));
        assertFalse(shows(ThreeChoice.OFF, VIEWER));
    }

    /** 1 used to be the only value for "on" and showed everybody, whatever its name said. */
    @Test
    void whoeverHadTheFeedOnKeepsSeeingEverybody() {
        assertEquals(ThreeChoice.ANYONE, ThreeChoice.fromInt(1));
        assertEquals(ThreeChoice.OFF, ThreeChoice.fromInt(0));
        PlayerData data = new PlayerData(VIEWER, "Viewer");
        assertEquals(ThreeChoice.ANYONE, data.getDeathMessagesChoice());
        assertEquals(ThreeChoice.ANYONE, data.getAdvancementMessagesChoice());
        assertEquals(ThreeChoice.ANYONE, data.getJoinLeaveMessagesChoice());
    }

    private boolean shows(ThreeChoice choice, UUID subject) {
        return PlayerSettingUtils.showsMessageAbout(plugin, choice, VIEWER, subject);
    }

    public static class OneFriend extends FriendsManager {
        public OneFriend(UltimateDonutSmp2 plugin) {
            super(plugin);
        }

        @Override
        public boolean isFollowing(UUID follower, UUID followed) {
            return VIEWER.equals(follower) && FOLLOWED.equals(followed);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> T allocate(Class<T> type) throws Exception {
        Field unsafe = Unsafe.class.getDeclaredField("theUnsafe");
        unsafe.setAccessible(true);
        return (T) ((Unsafe) unsafe.get(null)).allocateInstance(type);
    }
}
