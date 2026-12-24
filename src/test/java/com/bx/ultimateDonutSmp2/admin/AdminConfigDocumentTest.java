package com.bx.ultimateDonutSmp2.admin;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminConfigDocumentTest {

    @Test
    void editsShopTitleWithoutDroppingTheFileBanner() throws Exception {
        String original = Files.readString(Path.of("src/main/resources/shop.yml"));
        String banner = original.lines()
                .filter(line -> line.startsWith("# UltimateDonutSMP"))
                .findFirst()
                .orElseThrow();
        AdminConfigDocument document = AdminConfigDocument.parse("shop.yml", original);
        AdminConfigDocument.ScalarNode title = assertInstanceOf(
                AdminConfigDocument.ScalarNode.class,
                document.resolve(List.of("SHARD-STORE", "TITLE"))
        );
        assertEquals("&8Shard Shop", title.raw());

        String updated = document.apply(List.of(
                AdminConfigDocument.Edit.scalar(List.of("SHARD-STORE", "TITLE"), "&8New Shop")
        ));
        assertTrue(updated.contains(banner));
        assertTrue(updated.contains("TITLE: \"&8New Shop\""));
        // SHARD-SHOP-PAGE (the /shop category) keeps its own "&8Shard Shop" title, so exactly one must remain.
        assertEquals(1, updated.split("TITLE: \"&8Shard Shop\"", -1).length - 1);

        AdminConfigDocument again = AdminConfigDocument.parse("shop.yml", updated);
        assertEquals("&8New Shop", assertInstanceOf(
                AdminConfigDocument.ScalarNode.class,
                again.resolve(List.of("SHARD-STORE", "TITLE"))
        ).raw());
        assertEquals("54", assertInstanceOf(
                AdminConfigDocument.ScalarNode.class,
                again.resolve(List.of("SHARD-STORE", "SIZE"))
        ).raw());
    }

    @Test
    void editsLoreListAndNestedSpawnerMaterial() throws Exception {
        String shop = Files.readString(Path.of("src/main/resources/shop.yml"));
        AdminConfigDocument document = AdminConfigDocument.parse("shop.yml", shop);
        AdminConfigDocument.ListNode lore = assertInstanceOf(
                AdminConfigDocument.ListNode.class,
                document.resolve(List.of("SHARD-STORE", "PICKAXE-SILK", "LORE"))
        );
        assertTrue(lore.scalarElements());
        assertEquals("&fBreaks 9 Blocks at Once", assertInstanceOf(
                AdminConfigDocument.ScalarNode.class, lore.elements().get(0)).raw());

        String updated = document.apply(List.of(AdminConfigDocument.Edit.list(
                List.of("SHARD-STORE", "PICKAXE-SILK", "LORE"),
                List.of("&fBreaks 9 Blocks at Once", "&7New line")
        )));
        AdminConfigDocument again = AdminConfigDocument.parse("shop.yml", updated);
        AdminConfigDocument.ListNode edited = assertInstanceOf(
                AdminConfigDocument.ListNode.class,
                again.resolve(List.of("SHARD-STORE", "PICKAXE-SILK", "LORE"))
        );
        assertEquals(2, edited.elements().size());
        assertEquals("&7New line", assertInstanceOf(
                AdminConfigDocument.ScalarNode.class, edited.elements().get(1)).raw());
        assertTrue(updated.contains("# Shard Shop Menu"));

        String stash = Files.readString(Path.of("src/main/resources/spawn-stash.yml"));
        AdminConfigDocument spawn = AdminConfigDocument.parse("spawn-stash.yml", stash);
        assertEquals("SPAWNER", assertInstanceOf(
                AdminConfigDocument.ScalarNode.class,
                spawn.resolve(List.of("TYPES", "1", "BLOCKS", "1", "MATERIAL"))
        ).raw());
        assertEquals("SKELETON", assertInstanceOf(
                AdminConfigDocument.ScalarNode.class,
                spawn.resolve(List.of("TYPES", "1", "BLOCKS", "1", "SPAWNER_TYPE"))
        ).raw());
        String changed = spawn.apply(List.of(AdminConfigDocument.Edit.scalar(
                List.of("TYPES", "1", "BLOCKS", "1", "MATERIAL"), "STONE"
        )));
        assertEquals("STONE", assertInstanceOf(
                AdminConfigDocument.ScalarNode.class,
                AdminConfigDocument.parse("spawn-stash.yml", changed)
                        .resolve(List.of("TYPES", "1", "BLOCKS", "1", "MATERIAL"))
        ).raw());
        assertTrue(changed.contains("DISPLAY_NAME:"));
    }

    @Test
    void rejectsASizeThatIsNotAWholeNumber() throws Exception {
        String original = Files.readString(Path.of("src/main/resources/shop.yml"));
        AdminConfigDocument document = AdminConfigDocument.parse("shop.yml", original);
        AdminConfigEditException error = assertThrows(AdminConfigEditException.class, () -> document.apply(List.of(
                AdminConfigDocument.Edit.scalar(List.of("SHARD-STORE", "SIZE"), "big")
        )));
        assertTrue(error.getMessage().contains("Example:"));
        assertTrue(error.getMessage().contains("whole number") || error.getMessage().contains("Size"));
    }

    @Test
    void keepsWrappedQuotesAndBlockText() throws Exception {
        String hide = Files.readString(Path.of("src/main/resources/hide.yml"));
        AdminConfigDocument document = AdminConfigDocument.parse("hide.yml", hide);
        AdminConfigDocument.ScalarNode wrapped = assertInstanceOf(
                AdminConfigDocument.ScalarNode.class,
                document.resolve(List.of("MESSAGES", "PERMISSION-REMOVED"))
        );
        assertTrue(wrapped.raw().contains("longer available"));
        assertFalse(wrapped.raw().contains("\n"));

        AdminConfigDocument.ScalarNode check = assertInstanceOf(
                AdminConfigDocument.ScalarNode.class,
                document.resolve(List.of("MESSAGES", "CHECK"))
        );
        assertTrue(check.block());
        assertTrue(check.raw().contains("Hide check"));
        assertTrue(check.raw().contains("Real name"));

        String updated = document.apply(List.of(
                AdminConfigDocument.Edit.scalar(List.of("MESSAGES", "CHECK"), "&bhide check\n&7alias: &f{alias}")
        ));
        assertTrue(updated.contains("PERMISSION-REMOVED:"));
        AdminConfigDocument.ScalarNode edited = assertInstanceOf(
                AdminConfigDocument.ScalarNode.class,
                AdminConfigDocument.parse("hide.yml", updated).resolve(List.of("MESSAGES", "CHECK"))
        );
        assertTrue(edited.raw().contains("alias"));
    }

    @Test
    void theFirstOptionOfAListEntryKeepsItsName() throws Exception {
        assertEquals("""
                BUTTONS:
                - LABEL: "&fMarket" # shown
                  COMMAND: ah
                - LABEL: '&fShop'
                  COMMAND: shop
                """, edit("""
                BUTTONS:
                - LABEL: "&fAuction" # shown
                  COMMAND: ah
                - LABEL: '&fShop'
                  COMMAND: shop
                """, AdminConfigDocument.Edit.scalar(List.of("BUTTONS", "0", "LABEL"), "&fMarket")));
    }

    @Test
    void aColonInsideAValueOrANameIsPartOfIt() throws Exception {
        String yaml = """
                ENCHANTMENTS:
                - efficiency:5
                - unbreaking:3
                PRICES:
                  ENCHANTED_BOOK: 12.5
                  ENCHANTED_BOOK:LUNGE:3: 187.0
                """;
        AdminConfigDocument document = AdminConfigDocument.parse("test.yml", yaml);
        assertEquals("12.5", assertInstanceOf(AdminConfigDocument.ScalarNode.class,
                document.resolve(List.of("PRICES", "ENCHANTED_BOOK"))).raw());
        assertEquals(yaml.replace("unbreaking:3", "\"unbreaking:4\"").replace("187.0", "200.0"), document.apply(List.of(
                AdminConfigDocument.Edit.list(List.of("ENCHANTMENTS"), List.of("efficiency:5", "unbreaking:4")),
                AdminConfigDocument.Edit.scalar(List.of("PRICES", "ENCHANTED_BOOK:LUNGE:3"), "200"))));
    }

    @Test
    void aListKeepsItsEmptyLinesAndComments() throws Exception {
        String yaml = """
                LORE:
                  # what it does
                  - '&7Breaks 9 blocks'
                  - ''
                  # how long
                  - '&7Time left: {time}'
                NEXT: 1
                """;
        assertEquals(yaml.replace("  # how long\n", "  - \"&7Fast\"\n  # how long\n"), edit(yaml,
                AdminConfigDocument.Edit.list(List.of("LORE"),
                        List.of("&7Breaks 9 blocks", "", "&7Fast", "&7Time left: {time}"))));
        assertEquals(yaml.replace("  - '&7Breaks 9 blocks'\n", ""), edit(yaml,
                AdminConfigDocument.Edit.list(List.of("LORE"), List.of("", "&7Time left: {time}"))));
        assertEquals("LORE: []\nNEXT: 1\n", edit(yaml, AdminConfigDocument.Edit.list(List.of("LORE"), List.of())));
    }

    @Test
    void aListOnOneLineStaysAList() throws Exception {
        assertEquals("WORLDS: [world, \"lobby\", 'world_nether']\n", edit("WORLDS: [world, 'world_nether']\n",
                AdminConfigDocument.Edit.list(List.of("WORLDS"), List.of("world", "lobby", "world_nether"))));
        assertEquals("WORLDS:\n  - \"world\"\n  - \"lobby\"\nNEXT: 1\n", edit("WORLDS: []\nNEXT: 1\n",
                AdminConfigDocument.Edit.list(List.of("WORLDS"), List.of("world", "lobby"))));
    }

    @Test
    void textWithSeveralLinesKeepsThem() throws Exception {
        assertEquals("TITLE: \"&6Hi\\nyou\"\n", edit("TITLE: \"&6Hi\\nthere\"\n",
                AdminConfigDocument.Edit.scalar(List.of("TITLE"), "&6Hi\nyou")));
        assertEquals("CHECK: |-\n  first\n\n  last\nNEXT: 1\n", edit("CHECK: |-\n  first\n  second\nNEXT: 1\n",
                AdminConfigDocument.Edit.scalar(List.of("CHECK"), "first\n\nlast\n")));
    }

    @Test
    void wordsThatYamlReadsAsSomethingElseAreQuoted() throws Exception {
        for (String word : List.of("on", "no", "null", "12", "1e5", "*all", "-", "2025-01-01", "a: b", "#1")) {
            String edited = edit("NAME: plain\n", AdminConfigDocument.Edit.scalar(List.of("NAME"), word));
            assertEquals("NAME: \"" + word + "\"\n", edited);
        }
        assertEquals("NAME: DIAMOND_SWORD\n", edit("NAME: plain\n",
                AdminConfigDocument.Edit.scalar(List.of("NAME"), "DIAMOND_SWORD")));
    }

    @Test
    void aPriceOrPercentageCanHaveDecimals() throws Exception {
        assertEquals("PAYMENT-TAX-PERCENT: 2.5\n", edit("PAYMENT-TAX-PERCENT: 2\n",
                AdminConfigDocument.Edit.scalar(List.of("PAYMENT-TAX-PERCENT"), "2.5")));
        assertEquals("SLOT: 10\n", edit("SLOT: 9\n", AdminConfigDocument.Edit.scalar(List.of("SLOT"), "010")));
        assertThrows(AdminConfigEditException.class,
                () -> edit("SLOT: 9\n", AdminConfigDocument.Edit.scalar(List.of("SLOT"), "2.5")));
    }

    @Test
    void namesTheLineOfAMistake() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> AdminConfigDocument.parse("menus.yml", "A: 1\r\nB: 'x\r\nC: 2\r\n"));
        assertTrue(error.getMessage().startsWith("menus.yml line "), error.getMessage());
    }

    private static String edit(String yaml, AdminConfigDocument.Edit edit) throws AdminConfigEditException {
        return AdminConfigDocument.parse("test.yml", yaml).apply(List.of(edit));
    }

    @Test
    void parsesEveryBundledConfigExceptLanguages() throws Exception {
        Path resources = Path.of("src/main/resources");
        try (Stream<Path> paths = Files.list(resources)) {
            for (Path path : paths.filter(candidate -> {
                String name = candidate.getFileName().toString();
                return name.endsWith(".yml") && !name.equals("plugin.yml");
            }).toList()) {
                String text = Files.readString(path);
                AdminConfigDocument.parse(path.getFileName().toString(), text);
            }
        }
    }
}
