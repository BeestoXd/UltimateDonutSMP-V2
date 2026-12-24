package com.bx.ultimateDonutSmp2.models;

import java.util.Locale;

/**
 * Which sidebar layout a player sees.
 *
 * <p>MODERN is the labelled layout ("$ Money 25.70K"); LEGACY is the compact one that puts the
 * player's name in the title and drops the labels. Turning the sidebar off entirely is a
 * separate flag, {@link PlayerData#isScoreboardVisible()}, so a player who hides the board keeps
 * the style they picked for when they turn it back on.
 */
public enum ScoreboardStyle {
    MODERN,
    LEGACY,
    SPRITE;

    public ScoreboardStyle next() {
        return switch (this) {
            case MODERN -> LEGACY;
            case LEGACY -> SPRITE;
            case SPRITE -> MODERN;
        };
    }

    /** Config section this style reads its title and lines from. */
    public String configKey() {
        return switch (this) {
            case MODERN -> "LABELED";
            case LEGACY -> "COMPACT";
            case SPRITE -> "SPRITE";
        };
    }

    public String display() {
        return switch (this) {
            case MODERN -> "Modern";
            case LEGACY -> "Legacy";
            case SPRITE -> "Sprite";
        };
    }

    /**
     * Reads what {@link #toStorage} wrote.
     *
     * @return null if the player never picked a style. Every player used to be saved as LEGACY, so
     *         that name can't be told apart from a choice and counts as none.
     */
    public static ScoreboardStyle fromStorage(String raw) {
        return raw == null || raw.isBlank() || "LEGACY".equalsIgnoreCase(raw.trim()) ? null : parse(raw);
    }

    /** A picked compact layout is stored as COMPACT, which older versions read the same way. */
    public static String toStorage(ScoreboardStyle picked) {
        if (picked == null) {
            return "LEGACY";
        }
        return picked == LEGACY ? "COMPACT" : picked.name();
    }

    public static ScoreboardStyle parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return MODERN;
        }
        // The constant names are what the player table stores, and what SCOREBOARD.MODE used to hold.
        return switch (raw.trim().toUpperCase(Locale.ROOT)) {
            case "LEGACY", "COMPACT" -> LEGACY;
            case "SPRITE" -> SPRITE;
            default -> MODERN;
        };
    }
}
