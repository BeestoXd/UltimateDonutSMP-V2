package com.bx.ultimateDonutSmp2.menus;

import com.bx.ultimateDonutSmp2.utils.ItemUtils;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Optional 9-column letter-grid layout for chest menus.
 *
 * <p>When a menu section omits {@code LAYOUT} (or leaves it empty), the layout is inactive and the
 * menu keeps its numeric {@code SLOT}, {@code SIZE}, and page-capacity settings unchanged.
 *
 * <p>When {@code LAYOUT} is configured, each string represents a 9-slot chest row (up to 6 rows):
 * <ul>
 *     <li>{@code I} or {@code .} (or {@code ITEM-SYMBOL}) marks dynamic content slots in row-major order.</li>
 *     <li>{@code X} (or {@code FILLER-SYMBOL}) renders {@code FILLER-MATERIAL} (default
 *         {@code LIGHT_GRAY_STAINED_GLASS_PANE}; {@code AIR} leaves the slot empty).</li>
 *     <li>Space or {@code -} leaves the slot empty.</li>
 *     <li>Each control maps to its configured {@code SYMBOL} (if set) or its default letter.</li>
 * </ul>
 */
public final class MenuGridLayout {

    public static final Material DEFAULT_FILLER_MATERIAL = Material.LIGHT_GRAY_STAINED_GLASS_PANE;
    public static final char DEFAULT_FILLER_SYMBOL = 'X';
    public static final char DEFAULT_ITEM_SYMBOL = 'I';
    private static final int ROW_WIDTH = 9;
    private static final int MAX_ROWS = 6;

    public record ControlSpec(String key, String configSubPath, char defaultSymbol, int fallbackSlot) {}

    private final boolean active;
    private final int rowCount;
    private final Material fillerMaterial;
    private final List<Integer> fillerSlots;
    private final List<Integer> contentSlots;
    private final Map<String, List<Integer>> controlSlots;

    private MenuGridLayout(
            boolean active,
            int rowCount,
            Material fillerMaterial,
            List<Integer> fillerSlots,
            List<Integer> contentSlots,
            Map<String, List<Integer>> controlSlots
    ) {
        this.active = active;
        this.rowCount = rowCount;
        this.fillerMaterial = fillerMaterial;
        this.fillerSlots = List.copyOf(fillerSlots);
        this.contentSlots = List.copyOf(contentSlots);
        Map<String, List<Integer>> copy = new LinkedHashMap<>();
        controlSlots.forEach((key, slots) -> copy.put(key, List.copyOf(slots)));
        this.controlSlots = Collections.unmodifiableMap(copy);
    }

    public static MenuGridLayout parse(ConfigurationSection section, List<ControlSpec> controls) {
        return parse(section, section, controls);
    }

    public static MenuGridLayout parse(
            ConfigurationSection layoutSection,
            ConfigurationSection controlsSection,
            List<ControlSpec> controls
    ) {
        List<ControlSpec> specs = controls == null ? List.of() : controls;
        ConfigurationSection controlSource = controlsSection != null ? controlsSection : layoutSection;
        Material fillerMaterial = resolveFillerMaterial(layoutSection);
        List<String> rows = readRows(layoutSection);

        if (rows.isEmpty()) {
            Map<String, List<Integer>> fallbackSlots = new LinkedHashMap<>();
            for (ControlSpec spec : specs) {
                int slot = readControlSlot(layoutSection, controlSource, spec);
                fallbackSlots.put(spec.key(), List.of(slot));
            }
            return new MenuGridLayout(false, 0, fillerMaterial, List.of(), List.of(), fallbackSlots);
        }

        char fillerSymbol = readSingleSymbol(layoutSection, "FILLER-SYMBOL", "FILLER_SYMBOL", DEFAULT_FILLER_SYMBOL);
        char itemSymbol = readSingleSymbol(layoutSection, "ITEM-SYMBOL", "ITEM_SYMBOL", DEFAULT_ITEM_SYMBOL);

        Map<Character, String> symbolToControl = new HashMap<>();
        Set<String> explicitControls = new HashSet<>();
        Set<Character> claimedSymbols = new HashSet<>();

        for (ControlSpec spec : specs) {
            Character explicit = readControlSymbol(layoutSection, controlSource, spec.configSubPath() + ".SYMBOL");
            if (explicit != null) {
                symbolToControl.put(explicit, spec.key());
                explicitControls.add(spec.key());
                claimedSymbols.add(explicit);
            }
        }
        for (ControlSpec spec : specs) {
            if (explicitControls.contains(spec.key())) {
                continue;
            }
            char def = Character.toUpperCase(spec.defaultSymbol());
            if (!claimedSymbols.contains(def) && def != fillerSymbol && def != itemSymbol && def != '.') {
                symbolToControl.put(def, spec.key());
                claimedSymbols.add(def);
            }
        }

        List<Integer> filler = new ArrayList<>();
        List<Integer> content = new ArrayList<>();
        Map<String, List<Integer>> mappedControls = new LinkedHashMap<>();
        for (ControlSpec spec : specs) {
            mappedControls.put(spec.key(), new ArrayList<>());
        }

        for (int row = 0; row < rows.size(); row++) {
            String line = rows.get(row);
            for (int col = 0; col < ROW_WIDTH; col++) {
                char raw = col < line.length() ? line.charAt(col) : ' ';
                if (raw == ' ' || raw == '-') {
                    continue;
                }
                int slot = row * ROW_WIDTH + col;
                char sym = Character.toUpperCase(raw);
                String controlKey = symbolToControl.get(sym);
                if (controlKey != null) {
                    mappedControls.get(controlKey).add(slot);
                } else if (sym == fillerSymbol) {
                    filler.add(slot);
                } else if (sym == itemSymbol || sym == '.') {
                    content.add(slot);
                }
            }
        }

        return new MenuGridLayout(true, rows.size(), fillerMaterial, filler, content, mappedControls);
    }

    public static int resolveSize(ConfigurationSection section, int fallbackSize) {
        List<String> rows = readRows(section);
        if (rows.isEmpty()) {
            return fallbackSize;
        }
        return rows.size() * ROW_WIDTH;
    }

    public static int resolveContentCapacity(
            ConfigurationSection section,
            List<ControlSpec> controls,
            int fallbackCapacity
    ) {
        MenuGridLayout layout = parse(section, controls);
        if (!layout.isActive()) {
            return fallbackCapacity;
        }
        return Math.max(1, layout.contentSlots().size());
    }

    public boolean isActive() {
        return active;
    }

    public int inventorySize(int fallbackSize) {
        return active ? rowCount * ROW_WIDTH : fallbackSize;
    }

    public Material fillerMaterial() {
        return fillerMaterial;
    }

    public List<Integer> fillerSlots() {
        return fillerSlots;
    }

    public List<Integer> contentSlots() {
        return contentSlots;
    }

    public int contentSlotAt(int index) {
        if (!active) {
            return index;
        }
        return index >= 0 && index < contentSlots.size() ? contentSlots.get(index) : -1;
    }

    public int contentIndexForSlot(int slot) {
        if (!active) {
            return slot;
        }
        return contentSlots.indexOf(slot);
    }

    public int contentCapacity(int fallbackCapacity) {
        return active ? contentSlots.size() : fallbackCapacity;
    }

    public List<Integer> slotsFor(String key) {
        return controlSlots.getOrDefault(key, List.of());
    }

    public boolean matchesControl(String key, int slot) {
        return slotsFor(key).contains(slot);
    }

    public void applyFiller(BaseMenu menu) {
        if (!active || menu == null || fillerMaterial == null || fillerMaterial.isAir()) {
            return;
        }
        ItemStack pane = ItemUtils.createPlaceholder(fillerMaterial);
        for (int slot : fillerSlots) {
            menu.set(slot, pane);
        }
    }

    public void place(BaseMenu menu, String key, ItemStack item) {
        if (menu == null || item == null) {
            return;
        }
        for (int slot : slotsFor(key)) {
            menu.set(slot, item);
        }
    }

    private static List<String> readRows(ConfigurationSection section) {
        if (section == null || !section.isList("LAYOUT")) {
            return List.of();
        }
        List<String> raw = section.getStringList("LAYOUT");
        if (raw.isEmpty()) {
            return List.of();
        }
        List<String> rows = new ArrayList<>(Math.min(MAX_ROWS, raw.size()));
        boolean hasAnyChar = false;
        for (String line : raw) {
            if (line == null) {
                continue;
            }
            rows.add(line);
            if (!line.isEmpty()) {
                hasAnyChar = true;
            }
            if (rows.size() >= MAX_ROWS) {
                break;
            }
        }
        return hasAnyChar ? rows : List.of();
    }

    private static Material resolveFillerMaterial(ConfigurationSection section) {
        if (section == null) {
            return DEFAULT_FILLER_MATERIAL;
        }
        String raw = section.getString("FILLER-MATERIAL");
        if (raw == null || raw.isBlank()) {
            raw = section.getString("FILLER_MATERIAL");
        }
        if (raw == null || raw.isBlank()) {
            return DEFAULT_FILLER_MATERIAL;
        }
        return ItemUtils.parseMaterial(raw, DEFAULT_FILLER_MATERIAL);
    }

    private static char readSingleSymbol(
            ConfigurationSection section,
            String primaryKey,
            String altKey,
            char fallback
    ) {
        Character configured = readOptionalSymbol(section, primaryKey);
        if (configured == null && altKey != null) {
            configured = readOptionalSymbol(section, altKey);
        }
        return configured != null ? configured : fallback;
    }

    private static int readControlSlot(
            ConfigurationSection primary,
            ConfigurationSection fallback,
            ControlSpec spec
    ) {
        String path = spec.configSubPath() + ".SLOT";
        if (primary != null && primary.contains(path)) {
            return primary.getInt(path, spec.fallbackSlot());
        }
        if (fallback != null && fallback.contains(path)) {
            return fallback.getInt(path, spec.fallbackSlot());
        }
        return spec.fallbackSlot();
    }

    private static Character readControlSymbol(
            ConfigurationSection primary,
            ConfigurationSection fallback,
            String path
    ) {
        Character symbol = readOptionalSymbol(primary, path);
        if (symbol != null) {
            return symbol;
        }
        return fallback != primary ? readOptionalSymbol(fallback, path) : null;
    }

    private static Character readOptionalSymbol(ConfigurationSection section, String path) {
        if (section == null || path == null) {
            return null;
        }
        String raw = section.getString(path);
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        return Character.toUpperCase(trimmed.charAt(0));
    }
}
