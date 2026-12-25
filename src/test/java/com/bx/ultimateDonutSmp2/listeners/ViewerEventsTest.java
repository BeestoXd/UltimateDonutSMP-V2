package com.bx.ultimateDonutSmp2.listeners;

import org.bukkit.entity.Player;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.ServerListPingEvent;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.net.InetAddress;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class ViewerEventsTest {

    @Test
    void thePlayerOfAnEventIsItsViewer() throws Exception {
        Player player = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
                (proxy, method, args) -> null);

        assertSame(player, ViewerEvents.viewerOf(new PlayerQuitEvent(player, "bye")));
        assertSame(player, ViewerEvents.viewerOf(new FoodLevelChangeEvent(player, 5)));
        assertNull(ViewerEvents.viewerOf(new ServerListPingEvent(
                "localhost", InetAddress.getLoopbackAddress(), "motd", 0, 20)));
    }
}
