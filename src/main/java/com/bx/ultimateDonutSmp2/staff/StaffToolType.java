package com.bx.ultimateDonutSmp2.staff;

import java.util.Locale;

public enum StaffToolType {
    VANISH("VANISH"),
    FREEZE("FREEZE"),
    STAFF_LIST("ONLINE_STAFF"),
    BETTER_VIEW("CLEAR_VIEW"),
    RANDOM_TELEPORT("JUMP_TO_PLAYER"),
    SPECTATOR("SPECTATOR"),
    /**
     * Marker for admin defined items from {@code CUSTOM-ITEMS}. The concrete definition is
     * identified by a second persistent data tag rather than by this constant.
     */
    CUSTOM("CUSTOM");

    private final String configKey;

    StaffToolType(String configKey) {
        this.configKey = configKey;
    }

    public String getConfigKey() {
        return configKey;
    }

    public static StaffToolType fromPersistentId(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }

        try {
            return StaffToolType.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
