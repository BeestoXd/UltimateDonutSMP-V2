package com.bx.ultimateDonutSmp2.listeners;

import com.bx.ultimateDonutSmp2.utils.Viewer;
import org.bukkit.Bukkit;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventException;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.event.entity.EntityEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryInteractEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Level;

/** Registers listeners like the server does, and makes the player of an event its {@link Viewer}. */
public final class ViewerEvents {

    private ViewerEvents() {
    }

    public static void register(Listener listener, Plugin plugin) {
        Set<Method> methods = new LinkedHashSet<>();
        try {
            methods.addAll(List.of(listener.getClass().getMethods()));
            methods.addAll(List.of(listener.getClass().getDeclaredMethods()));
        } catch (NoClassDefFoundError missing) {
            plugin.getLogger().log(Level.SEVERE, "The events of " + listener.getClass().getName()
                    + " can't be used, because this server has no " + missing.getMessage() + ".");
            return;
        }
        for (Method method : methods) {
            EventHandler handler = method.getAnnotation(EventHandler.class);
            if (handler != null && !method.isBridge() && !method.isSynthetic()) {
                register(listener, plugin, method, handler);
            }
        }
    }

    private static void register(Listener listener, Plugin plugin, Method method, EventHandler handler) {
        Class<? extends Event> type = method.getParameterTypes()[0].asSubclass(Event.class);
        method.setAccessible(true);
        Bukkit.getPluginManager().registerEvent(type, listener, handler.priority(), (self, event) -> {
            if (type.isInstance(event)) {
                handle(self, method, event);
            }
        }, plugin, handler.ignoreCancelled());
    }

    private static void handle(Listener listener, Method method, Event event) throws EventException {
        Throwable failure = Viewer.call(viewerOf(event), () -> {
            try {
                method.invoke(listener, event);
                return null;
            } catch (InvocationTargetException thrown) {
                return thrown.getCause();
            } catch (IllegalAccessException refused) {
                return refused;
            }
        });
        if (failure != null) {
            throw new EventException(failure);
        }
    }

    static Player viewerOf(Event event) {
        HumanEntity human = switch (event) {
            case PlayerEvent player -> player.getPlayer();
            case InventoryInteractEvent click -> click.getWhoClicked();
            case InventoryOpenEvent open -> open.getPlayer();
            case InventoryCloseEvent close -> close.getPlayer();
            case BlockBreakEvent block -> block.getPlayer();
            case BlockPlaceEvent block -> block.getPlayer();
            case BlockDamageEvent block -> block.getPlayer();
            case SignChangeEvent sign -> sign.getPlayer();
            case EntityEvent entity when entity.getEntity() instanceof Player player -> player;
            default -> null;
        };
        return human instanceof Player player ? player : null;
    }
}
