package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.utils.SidebarObjectTags;
import net.kyori.adventure.text.Component;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Team;

import java.lang.reflect.Method;

final class PaperSidebarBridge {
    private static final Method PREFIX = find(Team.class, "prefix");
    private static final Method SUFFIX = find(Team.class, "suffix");
    private static final Method DISPLAY_NAME = find(Objective.class, "displayName");

    private PaperSidebarBridge() {
    }

    private static Method find(Class<?> owner, String name) {
        try {
            return owner.getMethod(name, Component.class);
        } catch (ReflectiveOperationException | LinkageError e) {
            return null;   // Spigot: no component API on Team/Objective
        }
    }

    static void apply(Team team, String text) {
        if (PREFIX != null && SUFFIX != null) {
            try {
                PREFIX.invoke(team, SidebarObjectTags.toComponent(text));
                SUFFIX.invoke(team, Component.empty());
                return;
            } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
                // fall through to the text-only path
            }
        }
        team.setPrefix(SidebarObjectTags.strip(text));   // Spigot / failure: text only
        team.setSuffix("");
    }

    static void applyTitle(Objective objective, String text) {
        if (DISPLAY_NAME != null) {
            try {
                DISPLAY_NAME.invoke(objective, SidebarObjectTags.toComponent(text));
                return;
            } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
                // fall through to legacy display name
            }
        }
        objective.setDisplayName(SidebarObjectTags.strip(text));
    }
}
