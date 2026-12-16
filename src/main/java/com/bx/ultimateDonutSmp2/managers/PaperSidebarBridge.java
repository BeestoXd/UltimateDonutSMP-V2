package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.utils.SidebarObjectTags;
import net.kyori.adventure.text.Component;
import org.bukkit.scoreboard.Team;

import java.lang.reflect.Method;

final class PaperSidebarBridge {
    private static final Method PREFIX = find("prefix");
    private static final Method SUFFIX = find("suffix");

    private PaperSidebarBridge() {
    }

    private static Method find(String name) {
        try {
            return Team.class.getMethod(name, Component.class);
        } catch (ReflectiveOperationException | LinkageError e) {
            return null;   // Spigot: no component API on Team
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
}
