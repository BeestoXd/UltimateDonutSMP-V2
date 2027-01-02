package com.bx.ultimateDonutSmp2.utils;

import com.bx.ultimateDonutSmp2.dialogs.DialogText;
import com.bx.ultimateDonutSmp2.managers.ScoreboardManager;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The shard in front of an amount looks the same in the scoreboard, in a lore and in a dialog. */
class ShardIconTest {

    /** Measured on donutsmp.net: the texture of the amethyst shard times #DF7AF5, in all three places. */
    private static final Map<String, String> ICON = Map.of(
            "atlas", "minecraft:items", "sprite", "minecraft:item/amethyst_shard", "color", "#DF7AF5");
    private static final String SYMBOL = "\u00A7x\u00A7A\u00A73\u00A70\u00A73\u00A7F\u00A79\u2605";
    private static final UUID JAVA = UUID.fromString("069a79f4-44e9-4726-a5be-fca90e38aaf5");
    private static final UUID BEDROCK = new UUID(0L, 2535451234567890L);

    /** What Paper's item meta has and the one of Spigot doesn't. */
    public interface PaperLore {
        void lore(List<? extends Component> lore);
    }

    @Test
    void theCompactScoreboardHasItAndTheLabelledOneKeepsItsStar() throws Exception {
        YamlConfiguration board = YamlConfiguration.loadConfiguration(new File("src/main/resources/scoreboard.yml"));
        // Color by color what donutsmp.net shows. The spaces at the end are what makes its board that wide.
        assertEquals(List.of(
                "&#00FF00$ &f%economy_nicestMoney%",
                "<shard> &f%economy_nicestShards%",
                "&#FF0000\uD83D\uDDE1 &f%economy_kills%",
                "&#FC7703\u2620 &f%economy_deaths%",
                "&#FFE600\u231A &f%economy_playtime%  "
        ), board.getStringList("SCOREBOARD.COMPACT.LINES").subList(0, 5));
        for (String lines : List.of("SCOREBOARD.LABELED.LINES", "SCOREBOARD.LINES")) {
            assertTrue(board.getStringList(lines).stream().anyMatch(line -> line.startsWith("&#A303F9\u2605 &7Shards")), lines);
            assertFalse(board.getStringList(lines).stream().anyMatch(ShardIcon::isIn), lines);
        }
        Component line = SidebarObjectTags.toComponent(boardLine("<shard> &f35", player(JAVA)));
        assertEquals(1, icons(line), json(line));
        assertTrue(json(line).contains("35"), json(line));
    }

    @Test
    void anOwnerCanPutItInAnyScoreboardLine() throws Exception {
        assertEquals(1, icons(SidebarObjectTags.toComponent(boardLine("<shard> &7Shards &f35", player(JAVA)))));
        assertEquals(SYMBOL + "\u00A7r \u00A77Shards \u00A7f35", boardLine("<shard> &7Shards &f35", player(BEDROCK)));
    }

    @Test
    void bedrockPlayersSeeTheSymbolInsteadOfTheNameOfAPicture() throws Exception {
        assertEquals(SYMBOL + "\u00A7r \u00A7f35", boardLine("<shard> &f35", player(BEDROCK)));
        assertEquals(" Kills", boardLine("<item:diamond_sword> Kills", player(BEDROCK)));
    }

    /** ViaBackwards puts the fallback in as it is, so anything but plain text would break the whole line. */
    @Test
    void olderClientsGetTheSymbolAsPlainText() {
        JsonObject icon = GsonComponentSerializer.gson().serializeToTree(ShardIcon.component()).getAsJsonObject();
        assertTrue(icon.get("fallback").isJsonPrimitive(), icon.toString());
        assertEquals("\u2605", icon.get("fallback").getAsString());
    }

    @Test
    void theSymbolGivesTheTextBehindItItsColorBack() {
        String colored = ColorUtils.colorize(SidebarObjectTags.encodeShard("&7You have <shard> shards"));
        assertEquals("\u00A77You have " + SYMBOL + "\u00A7r\u00A77 shards", SidebarObjectTags.strip(colored));
    }

    @Test
    void aLoreLineHasThePictureOnPaper() throws Exception {
        List<Component> shown = new ArrayList<>();
        applyLore(meta(shown, null, ItemMeta.class, PaperLore.class),
                List.of("&7You have <shard> &#B34BFF&l35", "&7Usage: /give <item>"));
        assertEquals(2, shown.size());
        String json = json(shown.getFirst());
        assertEquals(1, icons(shown.getFirst()), json);
        assertTrue(json.contains("\"bold\":true,\"color\":\"#B34BFF\",\"text\":\"35\""), json);
        assertTrue(json(shown.get(1)).contains("<item>"), "only <shard> is a picture in a lore");
    }

    @Test
    void aLoreLineHasTheSymbolOnSpigot() throws Exception {
        List<String> shown = new ArrayList<>();
        applyLore(meta(null, shown, ItemMeta.class), List.of("<shard> &#B34BFF&l1.5K"));
        assertEquals(List.of(SYMBOL + "\u00A7r \u00A7x\u00A7B\u00A73\u00A74\u00A7B\u00A7F\u00A7F\u00A7l1.5K"), shown);
    }

    @Test
    void dialogsHaveTheSamePicture() {
        Component line = DialogText.of("<shard> &#B34BFF&l5,500&#B34BFF  +10% Bonus", null);
        String json = json(line);
        assertEquals(1, icons(line), json);
        assertTrue(json.contains("{\"bold\":true,\"italic\":false,\"color\":\"#B34BFF\",\"text\":\"5,500\"}"), json);
        assertTrue(json.contains("{\"italic\":false,\"color\":\"#B34BFF\",\"text\":\"  +10% Bonus\"}"), json);
        assertFalse(json.contains("<shard>"), json);
    }

    private static String boardLine(String raw, Player player) throws Exception {
        Method formatLine = ScoreboardManager.class.getDeclaredMethod("formatLine", String.class, Player.class);
        formatLine.setAccessible(true);
        return (String) formatLine.invoke(null, raw, player);
    }

    private static void applyLore(ItemMeta meta, List<String> lore) throws Exception {
        Method applyLore = ItemUtils.class.getDeclaredMethod("applyLore", ItemMeta.class, List.class);
        applyLore.setAccessible(true);
        applyLore.invoke(null, meta, lore);
    }

    @SuppressWarnings("unchecked")
    private static ItemMeta meta(List<Component> components, List<String> texts, Class<?>... types) {
        return (ItemMeta) Proxy.newProxyInstance(ShardIconTest.class.getClassLoader(), types, (proxy, method, args) -> {
            switch (method.getName()) {
                case "lore" -> components.addAll((List<? extends Component>) args[0]);
                case "setLore" -> texts.addAll((List<String>) args[0]);
                default -> {
                }
            }
            return null;
        });
    }

    private static Player player(UUID uuid) {
        return (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
                (proxy, method, args) -> "getUniqueId".equals(method.getName()) ? uuid : null);
    }

    /** How many pictures of a shard there are, with exactly this texture and this color. */
    private static int icons(Component component) {
        return icons(GsonComponentSerializer.gson().serializeToTree(component));
    }

    private static int icons(JsonElement element) {
        if (element.isJsonArray()) {
            return element.getAsJsonArray().asList().stream().mapToInt(ShardIconTest::icons).sum();
        }
        if (!element.isJsonObject()) {
            return 0;
        }
        JsonObject object = element.getAsJsonObject();
        boolean icon = ICON.entrySet().stream().allMatch(part -> object.has(part.getKey())
                && part.getValue().equals(object.get(part.getKey()).getAsString()));
        return (icon ? 1 : 0) + object.entrySet().stream().mapToInt(entry -> icons(entry.getValue())).sum();
    }

    private static String json(Component component) {
        return GsonComponentSerializer.gson().serialize(component);
    }
}
