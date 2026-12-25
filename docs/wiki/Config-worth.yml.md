# `worth.yml`

The master price list. Every sell command and every worth tooltip in the plugin resolves
through this file, which makes it the single biggest lever on your economy.

`PRICES` holds the prices themselves, grouped into the categories the `/worth` browser sorts
by. `CONTAINER` decides whether a shulker box is valued as the sum of its contents — and
`MAX-CONTAINER-DEPTH` stops someone nesting containers to inflate a sale. `DISPLAY` and the
`PRICE-TAG` section of `config.yml` control the tooltip players see while holding an item;
they can turn that off individually with the `worthdisplay` setting.

`META` drives the rotating farming meta, which temporarily boosts a chosen crop's value;
its live state is kept separately in `farming-meta-data.yml`.

| | |
| :--- | :--- |
| **On disk** | `plugins/UltimateDonutSmp2/worth.yml` |
| **Commands** | `/worth`, `/sell`, `/sellhand`, `/sellall`, `/meta` |
| **Player-facing text** | `CONFIG.WORTH` in `languages/<locale>.yml`. A text you change in this file wins over it |
| **Reload** | `/ultimatedonutsmp2 reload` |

## Sections in this file

| Section | Type | Contents |
| :--- | :--- | :--- |
| [`DISPLAY`](#section-display) | section | 1 keys |
| [`CONTAINER`](#section-container) | section | 5 keys |
| [`BROWSER`](#section-browser) | section | 9 keys |
| [`META`](#section-meta) | section | 6 keys |
| [`PRICES`](#section-prices) | section | 9 keys |
| [`UNSELLABLE-ITEMS`](#section-unsellable-items) | list | 2 entries |

---

## Section: `DISPLAY`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `DISPLAY.FORMAT` | `string` | Any text | `&#00FC00$ &f{price}` | Fallback tooltip line when PRICE-TAG.FORMAT is unset. Currency icon and compact amount only — do not prefix this with ~. |

<details>
<summary>Default <code>DISPLAY</code> block as shipped</summary>

```yaml
# Configuration section for Display.
DISPLAY:
  # Fallback tooltip line when PRICE-TAG.FORMAT is unset. Currency icon and compact
  # amount only — do not prefix this with ~. Available options: Any valid string text
  FORMAT: '&#00FC00$ &f{price}'
```

</details>

---

## Section: `CONTAINER`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CONTAINER.ENABLED` | `boolean` | `true`, `false` | `true` | Turns the `CONTAINER` section on or off. |
| `CONTAINER.INCLUDE-CONTAINER-BASE-PRICE` | `boolean` | `true`, `false` | `true` | On/off for include container base price. |
| `CONTAINER.RETURN-EMPTY-CONTAINER` | `boolean` | `true`, `false` | `true` | Gives a shulker box or bundle back empty after what was in it is sold. With false it is sold as well, unless something is left in it that nobody buys. |
| `CONTAINER.ALLOW-NESTED-CONTAINERS` | `boolean` | `true`, `false` | `false` | On/off for allow nested containers. |
| `CONTAINER.MAX-CONTAINER-DEPTH` | `integer` | Any integer | `1` | Max container depth. |

<details>
<summary>Default <code>CONTAINER</code> block as shipped</summary>

```yaml
# Configuration section for Container.
CONTAINER:
  # Determines whether Enabled is enabled or disabled. Available options: true, false
  ENABLED: true
  # Determines whether Include Container Base Price is enabled or disabled. Available options: true, false
  INCLUDE-CONTAINER-BASE-PRICE: true
  # Gives a shulker box or bundle back empty after what was in it is sold. With false it is sold as
  # well, unless something is left in it that nobody buys. Available options: true, false
  RETURN-EMPTY-CONTAINER: true
  # Determines whether Allow Nested Containers is enabled or disabled. Available options: true, false
  ALLOW-NESTED-CONTAINERS: false
  # The numerical value for Max Container Depth. Available options: Any valid integer
  MAX-CONTAINER-DEPTH: 1
```

</details>

---

## Section: `BROWSER`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `BROWSER.TITLE` | `string` | Any text | `&8What Items Are Worth` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `BROWSER.SIZE` | `integer` | Any integer | `54` | Chest size. Must be a multiple of 9 between 9 and 54. |
| `BROWSER.ITEMS-PER-PAGE` | `integer` | Any integer | `45` | Items per page. |
| `BROWSER.DEFAULT-SORT` | `string` | Any text | `PRICE_HIGH_TO_LOW` | How the list is sorted when it opens TYPES : -&gt; CATEGORY , PRICE_HIGH_TO_LOW , PRICE_LOW_TO_HIGH , NAME_A_TO_Z |
| `BROWSER.SORTS` | `list` | A list of values | _list of 3 items_ | What the sort button goes through. DEFAULT-SORT is always one of them |
| `BROWSER.SHORT-ENTRIES` | `boolean` | `true`, `false` | `true` | true shows an item with its normal name and SHORT-LORE below it. false uses NAME and LORE |
| `BROWSER.CATEGORY-SORT` | `list` | A list of values | _list of 9 items_ | The category sort list. |

<details>
<summary>Default contents of <code>BROWSER.SORTS</code> (3 items)</summary>

```yaml
SORTS:
  - 'PRICE_HIGH_TO_LOW'
  - 'PRICE_LOW_TO_HIGH'
  - 'NAME_A_TO_Z'
```

</details>

<details>
<summary>Default contents of <code>BROWSER.CATEGORY-SORT</code> (9 items)</summary>

```yaml
CATEGORY-SORT:
  - 'CROPS'
  - 'ORES'
  - 'MOBS'
  - 'NATURAL'
  - 'GEAR'
  - 'FISH'
  - 'BOOK'
  - 'POTION'
  - 'BLOCKS'
```

</details>

### `BROWSER.CONTROLS`

Where the buttons are in the bottom row, from 0 on the left to 8 on the right. -1 leaves one out. FILTER goes through the categories of filter.yml. Their texts are in PRICE-LIST-MENU in menus.yml

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `BROWSER.CONTROLS.PREVIOUS` | `integer` | Any integer | `0` | Previous. |
| `BROWSER.CONTROLS.SORT` | `integer` | Any integer | `3` | Sort. |
| `BROWSER.CONTROLS.RELOAD` | `integer` | Any integer | `4` | Reload. |
| `BROWSER.CONTROLS.FILTER` | `integer` | Any integer | `5` | Filter. |
| `BROWSER.CONTROLS.NEXT` | `integer` | Any integer | `8` | Next. |
| `BROWSER.CONTROLS.INFO` | `integer` | Any integer | `-1` | Info. |
| `BROWSER.CONTROLS.CLOSE` | `integer` | Any integer | `-1` | Close. |

### `BROWSER.ITEM`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `BROWSER.ITEM.NAME` | `string` | Any text | `&b{item}` | Display name shown to players. |
| `BROWSER.ITEM.LORE` | `list` | A list of values | _list of 5 items_ | Tooltip lines under the item name. |
| `BROWSER.ITEM.SHORT-LORE` | `string` | Any text | `&#00FC00$ &f{unit_price_short}` | {unit_price_short} is the price without a $, like 1.5K. The placeholders of LORE work too |

<details>
<summary>Default contents of <code>BROWSER.ITEM.LORE</code> (5 items)</summary>

```yaml
LORE:
  - '&7Category: &f{category}'
  - '&7Unit price: {unit_price_compact}'
  - '&7Stack x{stack_size}: {stack_price_compact}'
  - ''
  - '&eClick to send the unit price in chat'
```

</details>

<details>
<summary>Default <code>BROWSER</code> block as shipped</summary>

```yaml
# Configuration section for Browser.
BROWSER:
  TITLE: '&8What Items Are Worth'
  SIZE: 54
  # The numerical value for Items Per Page. Available options: Any valid integer
  ITEMS-PER-PAGE: 45
  # How the list is sorted when it opens
  # TYPES : -> CATEGORY , PRICE_HIGH_TO_LOW , PRICE_LOW_TO_HIGH , NAME_A_TO_Z
  DEFAULT-SORT: PRICE_HIGH_TO_LOW
  # What the sort button goes through. DEFAULT-SORT is always one of them
  SORTS:
  - PRICE_HIGH_TO_LOW
  - PRICE_LOW_TO_HIGH
  - NAME_A_TO_Z
  # Where the buttons are in the bottom row, from 0 on the left to 8 on the right. -1 leaves one out.
  # FILTER goes through the categories of filter.yml. Their texts are in PRICE-LIST-MENU in menus.yml
  CONTROLS:
    PREVIOUS: 0
    SORT: 3
    RELOAD: 4
    FILTER: 5
    NEXT: 8
    INFO: -1
    CLOSE: -1
  # true shows an item with its normal name and SHORT-LORE below it. false uses NAME and LORE
  SHORT-ENTRIES: true
  # Configuration section for Category Sort.
  CATEGORY-SORT:
  - CROPS
  - ORES
  - MOBS
  - NATURAL
  - GEAR
  - FISH
  - BOOK
  - POTION
  - BLOCKS
  # Configuration section for Item.
  ITEM:
    # The text or value for Name. Available options: Any valid string text
    NAME: '&b{item}'
    # Configuration section for Lore.
    LORE:
    - '&7Category: &f{category}'
    - '&7Unit price: {unit_price_compact}'
    - '&7Stack x{stack_size}: {stack_price_compact}'
    - ''
    - '&eClick to send the unit price in chat'
# ... section continues, see the file on disk for the full block
```

</details>

---

## Section: `META`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `META.ENABLED` | `boolean` | `true`, `false` | `false` | Turns the `META` section on or off. |
| `META.MULTIPLIER` | `decimal` | Any decimal number | `1.15` | Multiplier. |
| `META.INTERVAL_DAYS` | `integer` | Any integer | `14` | Interval days. |
| `META.INTERVAL_HOURS` | `integer` | Any integer | `0` | Interval hours. |
| `META.ANNOUNCE_ON_ROTATE` | `boolean` | `true`, `false` | `true` | On/off for announce on rotate. |
| `META.ITEMS` | `list` | Any valid material name | _list of 4 items_ | The items that take turns being the meta, in rotation order. Every entry needs a price under PRICES or it is skipped. |

<details>
<summary>Default contents of <code>META.ITEMS</code> (4 items)</summary>

```yaml
ITEMS:
  - 'KELP'
  - 'IRON_INGOT'
  - 'OAK_LOG'
  - 'COBBLESTONE'
```

</details>

<details>
<summary>Default <code>META</code> block as shipped</summary>

```yaml
# Configuration section for Meta.
META:
  # Determines whether Enabled is enabled or disabled. Available options: true, false
  ENABLED: false
  # The decimal value for Multiplier. Available options: Any decimal number
  MULTIPLIER: 1.15
  # The numerical value for Interval Days. Available options: Any valid integer
  INTERVAL_DAYS: 14
  # The numerical value for Interval Hours. Available options: Any valid integer
  INTERVAL_HOURS: 0
  # Determines whether Announce On Rotate is enabled or disabled. Available options: true, false
  ANNOUNCE_ON_ROTATE: true
  # The items that take turns being the meta, in rotation order. Every entry needs a price
  # under PRICES or it is skipped. Available options: Any valid material name
  ITEMS:
  - KELP
  - IRON_INGOT
  - OAK_LOG
  - COBBLESTONE
```

</details>

---

## Section: `PRICES`

What one item sells for. An item made from others is worth at most what its ingredients cost, even at the highest sell multiplier, because Quick Buy sells everything listed here. Raising a crafted item above its ingredients lets players buy, craft and sell for free money.

### `PRICES.CROPS`

#### Values (52 entries)

| Key | Value | Key | Value | Key | Value |
| :--- | ---: | :--- | ---: | :--- | ---: |
| `WHEAT` | `2.1` | `HAY_BLOCK` | `18.9` | `BEETROOT` | `2.3` |
| `CARROT` | `1.7` | `POTATO` | `1.65` | `POISONOUS_POTATO` | `1.1` |
| `MELON` | `4.95` | `MELON_SLICE` | `0.55` | `PUMPKIN` | `3.8` |
| `BAMBOO` | `0.22` | `COCOA_BEANS` | `1.9` | `CACTUS` | `1.45` |
| `SWEET_BERRIES` | `1.2` | `SUGAR_CANE` | `1.3` | `RED_MUSHROOM` | `2.4` |
| `BROWN_MUSHROOM` | `2.3` | `KELP` | `0.7` | `SEA_PICKLE` | `2.9` |
| `GLOW_BERRIES` | `1.8` | `WHEAT_SEEDS` | `0.3` | `PUMPKIN_SEEDS` | `0.95` |
| `MELON_SEEDS` | `0.55` | `BEETROOT_SEEDS` | `0.35` | `TORCHFLOWER_SEEDS` | `21.0` |
| `TORCHFLOWER` | `26.0` | `NETHER_WART` | `2.7` | `SPRUCE_SAPLING` | `1.7` |
| `TWISTING_VINES` | `0.95` | `NETHER_SPROUTS` | `0.45` | `CRIMSON_FUNGUS` | `3.3` |
| `BONE_MEAL` | `0.3` | `BONE_BLOCK` | `2.7` | `JUNGLE_SAPLING` | `2.6` |
| `BIRCH_SAPLING` | `1.6` | `OAK_SAPLING` | `1.6` | `CHERRY_SAPLING` | `2.7` |
| `DARK_OAK_SAPLING` | `1.9` | `ACACIA_SAPLING` | `1.9` | `WARPED_FUNGUS` | `3.4` |
| `HANGING_ROOTS` | `0.85` | `CRIMSON_ROOTS` | `0.55` | `WARPED_ROOTS` | `0.55` |
| `AZALEA` | `5.6` | `FLOWERING_AZALEA` | `8.6` | `WEEPING_VINES` | `0.95` |
| `CHORUS_FLOWER` | `22.0` | `CHORUS_FRUIT` | `3.4` | `BIG_DRIPLEAF` | `6.6` |
| `SMALL_DRIPLEAF` | `9.2` | `PALE_OAK_SAPLING` | `3.6` | `PITCHER_PLANT` | `34.0` |
| `PITCHER_POD` | `28.0` |  |  |  |  |

### `PRICES.ORES`

#### Values (70 entries)

| Key | Value | Key | Value | Key | Value |
| :--- | ---: | :--- | ---: | :--- | ---: |
| `COAL_ORE` | `7.5` | `DEEPSLATE_COAL_ORE` | `8.2` | `IRON_ORE` | `25.0` |
| `DEEPSLATE_IRON_ORE` | `27.0` | `COPPER_ORE` | `14.5` | `DEEPSLATE_COPPER_ORE` | `15.5` |
| `GOLD_ORE` | `37.0` | `DEEPSLATE_GOLD_ORE` | `40.0` | `REDSTONE_ORE` | `9.2` |
| `DEEPSLATE_REDSTONE_ORE` | `9.8` | `EMERALD_ORE` | `67.0` | `DEEPSLATE_EMERALD_ORE` | `71.0` |
| `LAPIS_ORE` | `38.5` | `DEEPSLATE_LAPIS_ORE` | `41.0` | `DEEPSLATE_DIAMOND_ORE` | `335.0` |
| `NETHER_GOLD_ORE` | `17.0` | `NETHER_QUARTZ_ORE` | `9.8` | `DIAMOND_ORE` | `315.0` |
| `DIAMOND_BLOCK` | `1260.0` | `NETHERITE_BLOCK` | `22850.0` | `EMERALD_BLOCK` | `112.0` |
| `REDSTONE_BLOCK` | `12.6` | `IRON_BLOCK` | `97.2` | `LAPIS_BLOCK` | `23.4` |
| `GOLD_BLOCK` | `145.0` | `COPPER_BLOCK` | `16.2` | `CHARCOAL` | `1.05` |
| `COAL` | `3.2` | `COAL_BLOCK` | `28.8` | `RAW_IRON` | `10.8` |
| `RAW_IRON_BLOCK` | `97.2` | `RAW_GOLD` | `16.2` | `RAW_GOLD_BLOCK` | `145.0` |
| `DIAMOND` | `140.0` | `EMERALD` | `12.5` | `QUARTZ` | `4.2` |
| `RAW_COPPER` | `1.8` | `RAW_COPPER_BLOCK` | `16.2` | `IRON_INGOT` | `10.8` |
| `COPPER_INGOT` | `1.8` | `GOLD_INGOT` | `16.2` | `NETHERITE_INGOT` | `2540.0` |
| `AMETHYST_CLUSTER` | `41.0` | `LARGE_AMETHYST_BUD` | `8.5` | `MEDIUM_AMETHYST_BUD` | `5.5` |
| `SMALL_AMETHYST_BUD` | `3.3` | `AMETHYST_SHARD` | `4.5` | `ECHO_SHARD` | `240.0` |
| `LAPIS_LAZULI` | `2.6` | `IRON_NUGGET` | `1.2` | `GOLD_NUGGET` | `1.8` |
| `ANCIENT_DEBRIS` | `620.0` | `NETHERITE_SCRAP` | `620.0` | `GLOWSTONE_DUST` | `2.2` |
| `GLOWSTONE` | `8.8` | `REDSTONE` | `1.4` | `TUFF_SLAB` | `0.08` |
| `TUFF_STAIRS` | `0.17` | `CHISELED_TUFF` | `0.16` | `POLISHED_TUFF` | `0.17` |
| `POLISHED_TUFF_SLAB` | `0.08` | `POLISHED_TUFF_STAIRS` | `0.17` | `TUFF_BRICKS` | `0.17` |
| `TUFF_BRICK_SLAB` | `0.08` | `TUFF_BRICK_STAIRS` | `0.17` | `CHISELED_TUFF_BRICKS` | `0.16` |
| `COPPER_NUGGET` | `0.2` | `RESIN_BRICK` | `1.9` | `RESIN_CLUMP` | `1.9` |
| `RESIN_BLOCK` | `17.1` |  |  |  |  |

### `PRICES.MOBS`

#### Values (46 entries)

| Key | Value | Key | Value | Key | Value |
| :--- | ---: | :--- | ---: | :--- | ---: |
| `FEATHER` | `1.3` | `STRING` | `1.9` | `COOKED_CHICKEN` | `1.9` |
| `CHICKEN` | `1.9` | `GLOW_INK_SAC` | `7.5` | `BEEF` | `2.8` |
| `COOKED_BEEF` | `2.8` | `LEATHER` | `6.2` | `COOKED_COD` | `2.55` |
| `COD` | `2.55` | `PORKCHOP` | `2.7` | `COOKED_PORKCHOP` | `2.7` |
| `PUFFERFISH` | `6.6` | `RABBIT_HIDE` | `1.6` | `COOKED_RABBIT` | `2.6` |
| `RABBIT` | `2.6` | `COOKED_SALMON` | `3.1` | `SALMON` | `3.1` |
| `MUTTON` | `2.3` | `COOKED_MUTTON` | `2.3` | `BONE` | `2.2` |
| `INK_SAC` | `2.1` | `TROPICAL_FISH` | `5.4` | `SEAGRASS` | `0.35` |
| `ROTTEN_FLESH` | `0.8` | `SPIDER_EYE` | `2.4` | `ENDER_PEARL` | `9.0` |
| `POPPY` | `0.7` | `BLAZE_ROD` | `14.0` | `PRISMARINE_SHARD` | `2.7` |
| `PRISMARINE_CRYSTALS` | `5.2` | `SEA_LANTERN` | `26.0` | `WET_SPONGE` | `48.0` |
| `TIDE_ARMOR_TRIM_SMITHING_TEMPLATE` | `325.0` | `TOTEM_OF_UNDYING` | `165.0` | `GHAST_TEAR` | `34.0` |
| `GUNPOWDER` | `6.5` | `MAGMA_CREAM` | `6.0` | `PHANTOM_MEMBRANE` | `17.0` |
| `ARROW` | `0.38` | `SADDLE` | `23.1` | `SHULKER_SHELL` | `85.0` |
| `SLIME_BALL` | `4.8` | `SLIME_BLOCK` | `43.2` | `BAKED_POTATO` | `0.65` |
| `FISHING_ROD` | `3.95` |  |  |  |  |

### `PRICES.NATURAL`

#### Values (129 entries)

| Key | Value | Key | Value | Key | Value |
| :--- | ---: | :--- | ---: | :--- | ---: |
| `OAK_LOG` | `2.6` | `SPRUCE_LOG` | `2.55` | `BIRCH_LOG` | `2.6` |
| `JUNGLE_LOG` | `2.75` | `ACACIA_LOG` | `2.85` | `DARK_OAK_LOG` | `2.7` |
| `CRIMSON_STEM` | `3.4` | `WARPED_STEM` | `3.4` | `STRIPPED_OAK_LOG` | `2.6` |
| `STRIPPED_SPRUCE_LOG` | `2.55` | `STRIPPED_BIRCH_LOG` | `2.6` | `STRIPPED_JUNGLE_LOG` | `2.75` |
| `STRIPPED_ACACIA_LOG` | `2.85` | `STRIPPED_DARK_OAK_LOG` | `2.7` | `STRIPPED_CRIMSON_STEM` | `3.4` |
| `STRIPPED_WARPED_STEM` | `3.4` | `OAK_WOOD` | `3.45` | `SPRUCE_WOOD` | `3.4` |
| `BIRCH_WOOD` | `3.45` | `JUNGLE_WOOD` | `3.65` | `ACACIA_WOOD` | `3.8` |
| `DARK_OAK_WOOD` | `3.6` | `CRIMSON_HYPHAE` | `4.5` | `WARPED_HYPHAE` | `4.5` |
| `STRIPPED_OAK_WOOD` | `3.45` | `STRIPPED_SPRUCE_WOOD` | `3.4` | `STRIPPED_BIRCH_WOOD` | `3.45` |
| `STRIPPED_JUNGLE_WOOD` | `3.65` | `STRIPPED_ACACIA_WOOD` | `3.8` | `STRIPPED_DARK_OAK_WOOD` | `3.6` |
| `STRIPPED_CRIMSON_HYPHAE` | `4.5` | `STRIPPED_WARPED_HYPHAE` | `4.5` | `OAK_LEAVES` | `0.35` |
| `SPRUCE_LEAVES` | `0.35` | `BIRCH_LEAVES` | `0.35` | `JUNGLE_LEAVES` | `0.35` |
| `ACACIA_LEAVES` | `0.35` | `DARK_OAK_LEAVES` | `0.35` | `NETHER_WART_BLOCK` | `10.1` |
| `WARPED_WART_BLOCK` | `4.4` | `GRASS_BLOCK` | `1.65` | `FERN` | `0.45` |
| `DEAD_BUSH` | `0.65` | `DANDELION` | `0.7` | `BLUE_ORCHID` | `0.95` |
| `PINK_PETALS` | `0.75` | `ALLIUM` | `0.95` | `AZURE_BLUET` | `0.8` |
| `RED_TULIP` | `0.85` | `ORANGE_TULIP` | `0.85` | `WHITE_TULIP` | `0.85` |
| `PINK_TULIP` | `0.85` | `OXEYE_DAISY` | `0.8` | `CORNFLOWER` | `0.85` |
| `AZALEA_LEAVES` | `0.65` | `FLOWERING_AZALEA_LEAVES` | `0.95` | `CHERRY_LEAVES` | `0.55` |
| `MANGROVE_LEAVES` | `0.45` | `LILY_OF_THE_VALLEY` | `0.95` | `WITHER_ROSE` | `62.0` |
| `SUNFLOWER` | `1.15` | `LILAC` | `1.15` | `ROSE_BUSH` | `1.15` |
| `PEONY` | `1.15` | `CLOSED_EYEBLOSSOM` | `3.2` | `OPEN_EYEBLOSSOM` | `3.2` |
| `MANGROVE_PROPAGULE` | `2.2` | `GOAT_HORN` | `55.0` | `FROGSPAWN` | `5.2` |
| `OCHRE_FROGLIGHT` | `24.0` | `PEARLESCENT_FROGLIGHT` | `24.0` | `VERDANT_FROGLIGHT` | `24.0` |
| `BLACK_DYE` | `0.85` | `BLUE_DYE` | `0.85` | `BROWN_DYE` | `0.75` |
| `LIGHT_BLUE_DYE` | `0.48` | `GRAY_DYE` | `0.48` | `CYAN_DYE` | `0.7` |
| `GREEN_DYE` | `0.6` | `LIGHT_GRAY_DYE` | `0.3` | `YELLOW_DYE` | `0.55` |
| `WHITE_DYE` | `0.12` | `RED_DYE` | `0.29` | `PURPLE_DYE` | `0.55` |
| `PINK_DYE` | `0.2` | `ORANGE_DYE` | `0.42` | `MAGENTA_DYE` | `0.37` |
| `LIME_DYE` | `0.36` | `LARGE_FERN` | `0.75` | `SPORE_BLOSSOM` | `19.0` |
| `BRAIN_CORAL` | `3.6` | `BUBBLE_CORAL` | `3.6` | `FIRE_CORAL` | `3.6` |
| `HORN_CORAL` | `3.6` | `TUBE_CORAL` | `3.6` | `BRAIN_CORAL_FAN` | `3.3` |
| `BUBBLE_CORAL_FAN` | `3.3` | `FIRE_CORAL_FAN` | `3.3` | `HORN_CORAL_FAN` | `3.3` |
| `TUBE_CORAL_FAN` | `3.3` | `DEAD_BRAIN_CORAL` | `1.35` | `DEAD_BUBBLE_CORAL` | `1.35` |
| `DEAD_FIRE_CORAL` | `1.35` | `DEAD_HORN_CORAL` | `1.35` | `DEAD_TUBE_CORAL` | `1.35` |
| `DEAD_BRAIN_CORAL_FAN` | `1.25` | `DEAD_BUBBLE_CORAL_FAN` | `1.25` | `DEAD_FIRE_CORAL_FAN` | `1.25` |
| `DEAD_HORN_CORAL_FAN` | `1.25` | `DEAD_TUBE_CORAL_FAN` | `1.25` | `SHROOMLIGHT` | `6.8` |
| `HONEYCOMB_BLOCK` | `7.15` | `CHORUS_PLANT` | `4.1` | `BUSH` | `0.55` |
| `CACTUS_FLOWER` | `2.45` | `FIREFLY_BUSH` | `3.1` | `GOLDEN_DANDELION` | `6.7` |
| `PALE_HANGING_MOSS` | `1.15` | `PALE_MOSS_BLOCK` | `1.9` | `PALE_MOSS_CARPET` | `1.25` |
| `PALE_OAK_LEAVES` | `0.65` | `PALE_OAK_LOG` | `3.8` | `PALE_OAK_WOOD` | `5.05` |
| `SHORT_DRY_GRASS` | `0.35` | `STRIPPED_PALE_OAK_LOG` | `3.8` | `STRIPPED_PALE_OAK_WOOD` | `5.05` |
| `TALL_DRY_GRASS` | `0.55` | `TALL_GRASS` | `0.45` | `WILDFLOWERS` | `0.85` |

### `PRICES.GEAR`

#### Values (135 entries)

| Key | Value | Key | Value | Key | Value |
| :--- | ---: | :--- | ---: | :--- | ---: |
| `DIAMOND_SHOVEL` | `58.4` | `DIAMOND_PICKAXE` | `175.0` | `DIAMOND_AXE` | `175.0` |
| `DIAMOND_HOE` | `116.0` | `DIAMOND_SWORD` | `116.0` | `DIAMOND_HELMET` | `291.0` |
| `DIAMOND_CHESTPLATE` | `466.0` | `DIAMOND_LEGGINGS` | `408.0` | `DIAMOND_BOOTS` | `233.0` |
| `CHAINMAIL_HELMET` | `76.0` | `CHAINMAIL_CHESTPLATE` | `118.0` | `CHAINMAIL_LEGGINGS` | `104.0` |
| `CHAINMAIL_BOOTS` | `67.0` | `LEATHER_HORSE_ARMOR` | `18.0` | `IRON_HORSE_ARMOR` | `84.0` |
| `GOLDEN_HORSE_ARMOR` | `112.0` | `DIAMOND_HORSE_ARMOR` | `430.0` | `IRON_SHOVEL` | `4.6` |
| `IRON_PICKAXE` | `13.6` | `IRON_AXE` | `13.6` | `IRON_HOE` | `9.1` |
| `IRON_SWORD` | `9.05` | `IRON_HELMET` | `22.5` | `IRON_CHESTPLATE` | `36.0` |
| `IRON_LEGGINGS` | `31.5` | `IRON_BOOTS` | `18.0` | `NETHERITE_SHOVEL` | `1510.0` |
| `NETHERITE_PICKAXE` | `1630.0` | `NETHERITE_AXE` | `1630.0` | `NETHERITE_HOE` | `1570.0` |
| `NETHERITE_SWORD` | `1570.0` | `NETHERITE_HELMET` | `1740.0` | `NETHERITE_CHESTPLATE` | `1920.0` |
| `NETHERITE_LEGGINGS` | `1860.0` | `NETHERITE_BOOTS` | `1690.0` | `GOLDEN_SHOVEL` | `6.85` |
| `GOLDEN_PICKAXE` | `20.3` | `GOLDEN_AXE` | `20.3` | `GOLDEN_SWORD` | `13.5` |
| `GOLDEN_HOE` | `13.6` | `GOLDEN_HELMET` | `33.7` | `GOLDEN_CHESTPLATE` | `54.0` |
| `GOLDEN_LEGGINGS` | `47.2` | `GOLDEN_BOOTS` | `27.0` | `BOW` | `2.5` |
| `CROSSBOW` | `7.2` | `LEAD` | `1.95` | `COMPASS` | `18.5` |
| `RECOVERY_COMPASS` | `818.0` | `SHEARS` | `9.0` | `BRUSH` | `1.3` |
| `FLINT_AND_STEEL` | `4.65` | `ELYTRA` | `5200.0` | `FIREWORK_ROCKET` | `0.95` |
| `CLOCK` | `27.5` | `SPYGLASS` | `3.35` | `WOODEN_SHOVEL` | `0.21` |
| `WOODEN_PICKAXE` | `0.43` | `WOODEN_AXE` | `0.43` | `WOODEN_HOE` | `0.32` |
| `WOODEN_SWORD` | `0.27` | `STONE_PICKAXE` | `0.33` | `STONE_AXE` | `0.33` |
| `STONE_SWORD` | `0.2` | `STONE_HOE` | `0.25` | `STONE_SHOVEL` | `0.18` |
| `LEATHER_BOOTS` | `10.3` | `LEATHER_LEGGINGS` | `18.0` | `LEATHER_CHESTPLATE` | `20.6` |
| `LEATHER_HELMET` | `12.9` | `TURTLE_HELMET` | `54.1` | `TRIDENT` | `1350.0` |
| `ARMOR_STAND` | `0.36` | `BUCKET` | `13.5` | `MILK_BUCKET` | `13.5` |
| `POWDER_SNOW_BUCKET` | `13.5` | `LAVA_BUCKET` | `13.5` | `WATER_BUCKET` | `13.5` |
| `SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE` | `175.0` | `VEX_ARMOR_TRIM_SMITHING_TEMPLATE` | `330.0` | `WILD_ARMOR_TRIM_SMITHING_TEMPLATE` | `185.0` |
| `COAST_ARMOR_TRIM_SMITHING_TEMPLATE` | `190.0` | `DUNE_ARMOR_TRIM_SMITHING_TEMPLATE` | `190.0` | `WAYFINDER_ARMOR_TRIM_SMITHING_TEMPLATE` | `240.0` |
| `RAISER_ARMOR_TRIM_SMITHING_TEMPLATE` | `240.0` | `SHAPER_ARMOR_TRIM_SMITHING_TEMPLATE` | `240.0` | `HOST_ARMOR_TRIM_SMITHING_TEMPLATE` | `240.0` |
| `WARD_ARMOR_TRIM_SMITHING_TEMPLATE` | `385.0` | `SILENCE_ARMOR_TRIM_SMITHING_TEMPLATE` | `405.0` | `SNOUT_ARMOR_TRIM_SMITHING_TEMPLATE` | `260.0` |
| `RIB_ARMOR_TRIM_SMITHING_TEMPLATE` | `245.0` | `EYE_ARMOR_TRIM_SMITHING_TEMPLATE` | `345.0` | `SPIRE_ARMOR_TRIM_SMITHING_TEMPLATE` | `355.0` |
| `FLOW_ARMOR_TRIM_SMITHING_TEMPLATE` | `290.0` | `BOLT_ARMOR_TRIM_SMITHING_TEMPLATE` | `290.0` | `BLACK_HARNESS` | `9.5` |
| `BLUE_HARNESS` | `9.5` | `BROWN_HARNESS` | `9.45` | `COPPER_AXE` | `2.35` |
| `COPPER_BOOTS` | `3.0` | `COPPER_CHESTPLATE` | `6.0` | `COPPER_HELMET` | `3.75` |
| `COPPER_HOE` | `1.6` | `COPPER_HORSE_ARMOR` | `38.0` | `COPPER_LEGGINGS` | `5.25` |
| `COPPER_NAUTILUS_ARMOR` | `34.0` | `COPPER_PICKAXE` | `2.35` | `COPPER_SHOVEL` | `0.85` |
| `COPPER_SPEAR` | `0.85` | `COPPER_SWORD` | `1.55` | `CYAN_HARNESS` | `9.45` |
| `DIAMOND_NAUTILUS_ARMOR` | `410.0` | `DIAMOND_SPEAR` | `58.4` | `GOLDEN_NAUTILUS_ARMOR` | `106.0` |
| `GOLDEN_SPEAR` | `6.85` | `GRAY_HARNESS` | `9.4` | `GREEN_HARNESS` | `9.45` |
| `IRON_NAUTILUS_ARMOR` | `78.0` | `IRON_SPEAR` | `4.6` | `LIGHT_BLUE_HARNESS` | `9.4` |
| `LIGHT_GRAY_HARNESS` | `9.35` | `LIME_HARNESS` | `9.4` | `MAGENTA_HARNESS` | `9.4` |
| `NETHERITE_HORSE_ARMOR` | `1880.0` | `NETHERITE_NAUTILUS_ARMOR` | `1860.0` | `NETHERITE_SPEAR` | `1510.0` |
| `NETHERITE_UPGRADE_SMITHING_TEMPLATE` | `400.0` | `ORANGE_HARNESS` | `9.4` | `PINK_HARNESS` | `9.35` |
| `PURPLE_HARNESS` | `9.4` | `RED_HARNESS` | `9.35` | `STONE_SPEAR` | `0.18` |
| `WHITE_HARNESS` | `9.35` | `WOODEN_SPEAR` | `0.21` | `YELLOW_HARNESS` | `9.4` |

### `PRICES.FISH`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PRICES.FISH.TROPICAL_FISH_BUCKET` | `decimal` | Any decimal number | `18.5` | Tropical fish bucket. |
| `PRICES.FISH.PUFFERFISH_BUCKET` | `decimal` | Any decimal number | `19.5` | Pufferfish bucket. |
| `PRICES.FISH.COD_BUCKET` | `decimal` | Any decimal number | `15.5` | Cod bucket. |
| `PRICES.FISH.SALMON_BUCKET` | `decimal` | Any decimal number | `16.0` | Salmon bucket. |
| `PRICES.FISH.AXOLOTL_BUCKET` | `decimal` | Any decimal number | `46.0` | Axolotl bucket. |
| `PRICES.FISH.TADPOLE_BUCKET` | `decimal` | Any decimal number | `22.0` | Tadpole bucket. |
| `PRICES.FISH.HEART_OF_THE_SEA` | `decimal` | Any decimal number | `540.0` | Heart of the sea. |
| `PRICES.FISH.NAME_TAG` | `decimal` | Any decimal number | `0.29` | Name tag. |
| `PRICES.FISH.NAUTILUS_SHELL` | `decimal` | Any decimal number | `62.0` | Nautilus shell. |
| `PRICES.FISH.LILY_PAD` | `decimal` | Any decimal number | `1.7` | Lily pad. |
| `PRICES.FISH.SULFUR_CUBE_BUCKET` | `decimal` | Any decimal number | `41.0` | Sulfur cube bucket. |

### `PRICES.BOOK`

#### Values (133 entries)

| Key | Value | Key | Value | Key | Value |
| :--- | ---: | :--- | ---: | :--- | ---: |
| `BOOK` | `3.2` | `BOOKSHELF` | `11.2` | `WRITABLE_BOOK` | `4.6` |
| `WRITTEN_BOOK` | `4.6` | `ENCHANTED_BOOK` | `12.5` | `ENCHANTED_BOOK:SHARPNESS:1` | `34.0` |
| `ENCHANTED_BOOK:SHARPNESS:2` | `64.6` | `ENCHANTED_BOOK:SHARPNESS:3` | `122.0` | `ENCHANTED_BOOK:SHARPNESS:4` | `233.0` |
| `ENCHANTED_BOOK:SHARPNESS:5` | `443.0` | `ENCHANTED_BOOK:PROTECTION:1` | `42.0` | `ENCHANTED_BOOK:PROTECTION:2` | `79.8` |
| `ENCHANTED_BOOK:PROTECTION:3` | `151.0` | `ENCHANTED_BOOK:PROTECTION:4` | `288.0` | `ENCHANTED_BOOK:FIRE_PROTECTION:1` | `15.0` |
| `ENCHANTED_BOOK:FIRE_PROTECTION:2` | `28.5` | `ENCHANTED_BOOK:FIRE_PROTECTION:3` | `54.1` | `ENCHANTED_BOOK:FIRE_PROTECTION:4` | `102.0` |
| `ENCHANTED_BOOK:FEATHER_FALLING:1` | `24.0` | `ENCHANTED_BOOK:FEATHER_FALLING:2` | `45.6` | `ENCHANTED_BOOK:FEATHER_FALLING:3` | `86.6` |
| `ENCHANTED_BOOK:FEATHER_FALLING:4` | `164.0` | `ENCHANTED_BOOK:BLAST_PROTECTION:1` | `16.0` | `ENCHANTED_BOOK:BLAST_PROTECTION:2` | `30.4` |
| `ENCHANTED_BOOK:BLAST_PROTECTION:3` | `57.7` | `ENCHANTED_BOOK:BLAST_PROTECTION:4` | `109.0` | `ENCHANTED_BOOK:PROJECTILE_PROTECTION:1` | `14.0` |
| `ENCHANTED_BOOK:PROJECTILE_PROTECTION:2` | `26.6` | `ENCHANTED_BOOK:PROJECTILE_PROTECTION:3` | `50.5` | `ENCHANTED_BOOK:PROJECTILE_PROTECTION:4` | `96.0` |
| `ENCHANTED_BOOK:RESPIRATION:1` | `32.0` | `ENCHANTED_BOOK:RESPIRATION:2` | `60.8` | `ENCHANTED_BOOK:RESPIRATION:3` | `115.0` |
| `ENCHANTED_BOOK:AQUA_AFFINITY:1` | `57.0` | `ENCHANTED_BOOK:THORNS:1` | `44.0` | `ENCHANTED_BOOK:THORNS:2` | `83.6` |
| `ENCHANTED_BOOK:THORNS:3` | `158.0` | `ENCHANTED_BOOK:FROST_WALKER:1` | `48.0` | `ENCHANTED_BOOK:FROST_WALKER:2` | `91.2` |
| `ENCHANTED_BOOK:BINDING_CURSE:1` | `9.0` | `ENCHANTED_BOOK:SWIFT_SNEAK:1` | `135.0` | `ENCHANTED_BOOK:SWIFT_SNEAK:2` | `256.0` |
| `ENCHANTED_BOOK:SWIFT_SNEAK:3` | `487.0` | `ENCHANTED_BOOK:DEPTH_STRIDER:1` | `36.0` | `ENCHANTED_BOOK:DEPTH_STRIDER:2` | `68.4` |
| `ENCHANTED_BOOK:DEPTH_STRIDER:3` | `129.0` | `ENCHANTED_BOOK:SOUL_SPEED:1` | `66.0` | `ENCHANTED_BOOK:SOUL_SPEED:2` | `125.0` |
| `ENCHANTED_BOOK:SOUL_SPEED:3` | `238.0` | `ENCHANTED_BOOK:SMITE:1` | `13.0` | `ENCHANTED_BOOK:SMITE:2` | `24.7` |
| `ENCHANTED_BOOK:SMITE:3` | `46.9` | `ENCHANTED_BOOK:SMITE:4` | `89.1` | `ENCHANTED_BOOK:SMITE:5` | `169.0` |
| `ENCHANTED_BOOK:BANE_OF_ARTHROPODS:1` | `7.0` | `ENCHANTED_BOOK:BANE_OF_ARTHROPODS:2` | `13.3` | `ENCHANTED_BOOK:BANE_OF_ARTHROPODS:3` | `25.2` |
| `ENCHANTED_BOOK:BANE_OF_ARTHROPODS:4` | `48.0` | `ENCHANTED_BOOK:BANE_OF_ARTHROPODS:5` | `91.2` | `ENCHANTED_BOOK:KNOCKBACK:1` | `17.0` |
| `ENCHANTED_BOOK:KNOCKBACK:2` | `32.3` | `ENCHANTED_BOOK:FIRE_ASPECT:1` | `62.0` | `ENCHANTED_BOOK:FIRE_ASPECT:2` | `117.0` |
| `ENCHANTED_BOOK:LOOTING:1` | `82.0` | `ENCHANTED_BOOK:LOOTING:2` | `155.0` | `ENCHANTED_BOOK:LOOTING:3` | `296.0` |
| `ENCHANTED_BOOK:SWEEPING_EDGE:1` | `37.0` | `ENCHANTED_BOOK:SWEEPING_EDGE:2` | `70.3` | `ENCHANTED_BOOK:SWEEPING_EDGE:3` | `133.0` |
| `ENCHANTED_BOOK:EFFICIENCY:1` | `27.0` | `ENCHANTED_BOOK:EFFICIENCY:2` | `51.3` | `ENCHANTED_BOOK:EFFICIENCY:3` | `97.4` |
| `ENCHANTED_BOOK:EFFICIENCY:4` | `185.0` | `ENCHANTED_BOOK:EFFICIENCY:5` | `351.0` | `ENCHANTED_BOOK:SILK_TOUCH:1` | `230.0` |
| `ENCHANTED_BOOK:UNBREAKING:1` | `58.0` | `ENCHANTED_BOOK:UNBREAKING:2` | `110.0` | `ENCHANTED_BOOK:UNBREAKING:3` | `209.0` |
| `ENCHANTED_BOOK:FORTUNE:1` | `95.0` | `ENCHANTED_BOOK:FORTUNE:2` | `180.0` | `ENCHANTED_BOOK:FORTUNE:3` | `342.0` |
| `ENCHANTED_BOOK:POWER:1` | `23.0` | `ENCHANTED_BOOK:POWER:2` | `43.7` | `ENCHANTED_BOOK:POWER:3` | `83.0` |
| `ENCHANTED_BOOK:POWER:4` | `157.0` | `ENCHANTED_BOOK:POWER:5` | `299.0` | `ENCHANTED_BOOK:PUNCH:1` | `19.0` |
| `ENCHANTED_BOOK:PUNCH:2` | `36.1` | `ENCHANTED_BOOK:FLAME:1` | `88.0` | `ENCHANTED_BOOK:INFINITY:1` | `210.0` |
| `ENCHANTED_BOOK:LUCK_OF_THE_SEA:1` | `29.0` | `ENCHANTED_BOOK:LUCK_OF_THE_SEA:2` | `55.1` | `ENCHANTED_BOOK:LUCK_OF_THE_SEA:3` | `104.0` |
| `ENCHANTED_BOOK:LURE:1` | `28.0` | `ENCHANTED_BOOK:LURE:2` | `53.2` | `ENCHANTED_BOOK:LURE:3` | `101.0` |
| `ENCHANTED_BOOK:LOYALTY:1` | `39.0` | `ENCHANTED_BOOK:LOYALTY:2` | `74.1` | `ENCHANTED_BOOK:LOYALTY:3` | `140.0` |
| `ENCHANTED_BOOK:IMPALING:1` | `21.0` | `ENCHANTED_BOOK:IMPALING:2` | `39.9` | `ENCHANTED_BOOK:IMPALING:3` | `75.8` |
| `ENCHANTED_BOOK:IMPALING:4` | `144.0` | `ENCHANTED_BOOK:IMPALING:5` | `273.0` | `ENCHANTED_BOOK:RIPTIDE:1` | `46.0` |
| `ENCHANTED_BOOK:RIPTIDE:2` | `87.4` | `ENCHANTED_BOOK:RIPTIDE:3` | `166.0` | `ENCHANTED_BOOK:CHANNELING:1` | `118.0` |
| `ENCHANTED_BOOK:MULTISHOT:1` | `86.0` | `ENCHANTED_BOOK:PIERCING:1` | `18.0` | `ENCHANTED_BOOK:PIERCING:2` | `34.2` |
| `ENCHANTED_BOOK:PIERCING:3` | `64.9` | `ENCHANTED_BOOK:PIERCING:4` | `123.0` | `ENCHANTED_BOOK:QUICK_CHARGE:1` | `41.0` |
| `ENCHANTED_BOOK:QUICK_CHARGE:2` | `77.9` | `ENCHANTED_BOOK:QUICK_CHARGE:3` | `148.0` | `ENCHANTED_BOOK:MENDING:1` | `640.0` |
| `ENCHANTED_BOOK:VANISHING_CURSE:1` | `9.0` | `ENCHANTED_BOOK:DENSITY:1` | `53.0` | `ENCHANTED_BOOK:DENSITY:2` | `100.0` |
| `ENCHANTED_BOOK:DENSITY:3` | `191.0` | `ENCHANTED_BOOK:DENSITY:4` | `363.0` | `ENCHANTED_BOOK:DENSITY:5` | `690.0` |
| `ENCHANTED_BOOK:BREACH:1` | `56.0` | `ENCHANTED_BOOK:BREACH:2` | `106.0` | `ENCHANTED_BOOK:BREACH:3` | `202.0` |
| `ENCHANTED_BOOK:BREACH:4` | `384.0` | `ENCHANTED_BOOK:WIND_BURST:1` | `265.0` | `ENCHANTED_BOOK:WIND_BURST:2` | `503.0` |
| `ENCHANTED_BOOK:WIND_BURST:3` | `956.0` | `ENCHANTED_BOOK:LUNGE:1` | `52.0` | `ENCHANTED_BOOK:LUNGE:2` | `98.8` |
| `ENCHANTED_BOOK:LUNGE:3` | `187.0` |  |  |  |  |

### `PRICES.POTION`

#### Values (91 entries)

| Key | Value | Key | Value | Key | Value |
| :--- | ---: | :--- | ---: | :--- | ---: |
| `POTION` | `0.14` | `SPLASH_POTION` | `1.0` | `LINGERING_POTION` | `6.3` |
| `TIPPED_ARROW` | `0.15` | `POTION:SWIFTNESS` | `0.55` | `POTION:SWIFTNESS:2` | `0.85` |
| `SPLASH_POTION:SWIFTNESS` | `1.45` | `SPLASH_POTION:SWIFTNESS:2` | `1.75` | `LINGERING_POTION:SWIFTNESS` | `6.75` |
| `LINGERING_POTION:SWIFTNESS:2` | `7.05` | `POTION:SLOWNESS` | `0.9` | `POTION:SLOWNESS:2` | `1.2` |
| `SPLASH_POTION:SLOWNESS` | `1.8` | `SPLASH_POTION:SLOWNESS:2` | `2.1` | `LINGERING_POTION:SLOWNESS` | `7.1` |
| `LINGERING_POTION:SLOWNESS:2` | `7.4` | `POTION:STRENGTH` | `0.9` | `POTION:STRENGTH:2` | `1.2` |
| `SPLASH_POTION:STRENGTH` | `1.8` | `SPLASH_POTION:STRENGTH:2` | `2.1` | `LINGERING_POTION:STRENGTH` | `7.1` |
| `LINGERING_POTION:STRENGTH:2` | `7.4` | `POTION:HEALING` | `1.35` | `POTION:HEALING:2` | `1.65` |
| `SPLASH_POTION:HEALING` | `2.25` | `SPLASH_POTION:HEALING:2` | `2.55` | `LINGERING_POTION:HEALING` | `7.55` |
| `LINGERING_POTION:HEALING:2` | `7.85` | `POTION:HARMING` | `1.7` | `POTION:HARMING:2` | `2.0` |
| `SPLASH_POTION:HARMING` | `2.6` | `SPLASH_POTION:HARMING:2` | `2.9` | `LINGERING_POTION:HARMING` | `7.9` |
| `LINGERING_POTION:HARMING:2` | `8.2` | `POTION:LEAPING` | `2.35` | `POTION:LEAPING:2` | `2.7` |
| `SPLASH_POTION:LEAPING` | `3.25` | `SPLASH_POTION:LEAPING:2` | `3.6` | `LINGERING_POTION:LEAPING` | `8.55` |
| `LINGERING_POTION:LEAPING:2` | `8.85` | `POTION:FIRE_RESISTANCE` | `1.35` | `SPLASH_POTION:FIRE_RESISTANCE` | `2.25` |
| `LINGERING_POTION:FIRE_RESISTANCE` | `7.5` | `POTION:LUCK` | `8.85` | `SPLASH_POTION:LUCK` | `9.75` |
| `LINGERING_POTION:LUCK` | `15.0` | `POTION:SLOW_FALLING` | `2.85` | `SPLASH_POTION:SLOW_FALLING` | `3.75` |
| `LINGERING_POTION:SLOW_FALLING` | `9.05` | `POTION:WATER_BREATHING` | `1.4` | `SPLASH_POTION:WATER_BREATHING` | `2.3` |
| `LINGERING_POTION:WATER_BREATHING` | `7.6` | `POTION:INVISIBILITY` | `1.75` | `SPLASH_POTION:INVISIBILITY` | `2.65` |
| `LINGERING_POTION:INVISIBILITY` | `7.95` | `POTION:NIGHT_VISION` | `1.45` | `SPLASH_POTION:NIGHT_VISION` | `2.35` |
| `LINGERING_POTION:NIGHT_VISION` | `7.6` | `POTION:POISON` | `0.85` | `POTION:POISON:2` | `1.15` |
| `SPLASH_POTION:POISON` | `1.75` | `SPLASH_POTION:POISON:2` | `2.05` | `LINGERING_POTION:POISON` | `7.0` |
| `LINGERING_POTION:POISON:2` | `7.3` | `POTION:REGENERATION` | `5.2` | `POTION:REGENERATION:2` | `5.5` |
| `SPLASH_POTION:REGENERATION` | `6.1` | `SPLASH_POTION:REGENERATION:2` | `6.45` | `LINGERING_POTION:REGENERATION` | `11.4` |
| `LINGERING_POTION:REGENERATION:2` | `11.7` | `POTION:WEAKNESS` | `0.48` | `SPLASH_POTION:WEAKNESS` | `1.35` |
| `LINGERING_POTION:WEAKNESS` | `6.65` | `POTION:TURTLE_MASTER` | `8.0` | `SPLASH_POTION:TURTLE_MASTER` | `8.9` |
| `LINGERING_POTION:TURTLE_MASTER` | `14.2` | `POTION:INFESTED` | `0.5` | `SPLASH_POTION:INFESTED` | `1.4` |
| `LINGERING_POTION:INFESTED` | `6.7` | `POTION:OOZING` | `6.5` | `SPLASH_POTION:OOZING` | `7.4` |
| `LINGERING_POTION:OOZING` | `12.7` | `POTION:WEAVING` | `1.5` | `SPLASH_POTION:WEAVING` | `2.4` |
| `LINGERING_POTION:WEAVING` | `7.7` | `POTION:WIND_CHARGED` | `3.85` | `SPLASH_POTION:WIND_CHARGED` | `4.75` |
| `LINGERING_POTION:WIND_CHARGED` | `10.0` | `POTION:TURTLE_MASTER:2` | `8.3` | `SPLASH_POTION:TURTLE_MASTER:2` | `9.2` |
| `LINGERING_POTION:TURTLE_MASTER:2` | `14.5` |  |  |  |  |

### `PRICES.BLOCKS`

#### Values (978 entries)

| Key | Value | Key | Value | Key | Value |
| :--- | ---: | :--- | ---: | :--- | ---: |
| `STONE` | `0.18` | `GRANITE` | `0.24` | `POLISHED_GRANITE` | `0.24` |
| `DIORITE` | `0.24` | `POLISHED_DIORITE` | `0.24` | `ANDESITE` | `0.2` |
| `POLISHED_ANDESITE` | `0.2` | `DEEPSLATE` | `0.22` | `COBBLED_DEEPSLATE` | `0.22` |
| `POLISHED_DEEPSLATE` | `0.22` | `CALCITE` | `0.95` | `TUFF` | `0.42` |
| `DRIPSTONE_BLOCK` | `4.8` | `DIRT` | `0.12` | `COARSE_DIRT` | `0.12` |
| `PODZOL` | `1.4` | `ROOTED_DIRT` | `0.5` | `MUD` | `0.3` |
| `CRIMSON_NYLIUM` | `1.7` | `WARPED_NYLIUM` | `1.7` | `COBBLESTONE` | `0.18` |
| `OAK_PLANKS` | `0.27` | `SPRUCE_PLANKS` | `0.26` | `BIRCH_PLANKS` | `0.27` |
| `JUNGLE_PLANKS` | `0.28` | `ACACIA_PLANKS` | `0.29` | `CHERRY_PLANKS` | `0.75` |
| `DARK_OAK_PLANKS` | `0.28` | `MANGROVE_PLANKS` | `0.75` | `BAMBOO_PLANKS` | `0.4` |
| `CRIMSON_PLANKS` | `0.35` | `WARPED_PLANKS` | `0.35` | `BAMBOO_MOSAIC` | `0.4` |
| `SAND` | `0.35` | `SUSPICIOUS_SAND` | `7.6` | `SUSPICIOUS_GRAVEL` | `7.6` |
| `RED_SAND` | `0.45` | `GRAVEL` | `0.45` | `HEAVY_CORE` | `6500.0` |
| `AMETHYST_BLOCK` | `7.5` | `BUDDING_AMETHYST` | `145.0` | `EXPOSED_COPPER` | `16.2` |
| `WEATHERED_COPPER` | `16.2` | `OXIDIZED_COPPER` | `16.2` | `CHISELED_COPPER` | `1.6` |
| `EXPOSED_CHISELED_COPPER` | `1.6` | `WEATHERED_CHISELED_COPPER` | `1.6` | `OXIDIZED_CHISELED_COPPER` | `1.6` |
| `CUT_COPPER` | `1.65` | `EXPOSED_CUT_COPPER` | `1.65` | `WEATHERED_CUT_COPPER` | `1.65` |
| `OXIDIZED_CUT_COPPER` | `1.65` | `CUT_COPPER_STAIRS` | `1.65` | `EXPOSED_CUT_COPPER_STAIRS` | `1.65` |
| `WEATHERED_CUT_COPPER_STAIRS` | `1.65` | `OXIDIZED_CUT_COPPER_STAIRS` | `1.65` | `CUT_COPPER_SLAB` | `0.8` |
| `EXPOSED_CUT_COPPER_SLAB` | `0.8` | `WEATHERED_CUT_COPPER_SLAB` | `0.8` | `OXIDIZED_CUT_COPPER_SLAB` | `0.8` |
| `WAXED_COPPER_BLOCK` | `11.0` | `WAXED_EXPOSED_COPPER` | `20.5` | `WAXED_WEATHERED_COPPER` | `20.5` |
| `WAXED_OXIDIZED_COPPER` | `20.5` | `WAXED_CHISELED_COPPER` | `2.7` | `WAXED_EXPOSED_CHISELED_COPPER` | `5.1` |
| `WAXED_WEATHERED_CHISELED_COPPER` | `5.1` | `WAXED_OXIDIZED_CHISELED_COPPER` | `5.1` | `WAXED_CUT_COPPER` | `2.75` |
| `WAXED_EXPOSED_CUT_COPPER` | `5.1` | `WAXED_WEATHERED_CUT_COPPER` | `5.1` | `WAXED_OXIDIZED_CUT_COPPER` | `5.1` |
| `WAXED_CUT_COPPER_STAIRS` | `2.75` | `WAXED_EXPOSED_CUT_COPPER_STAIRS` | `5.1` | `WAXED_WEATHERED_CUT_COPPER_STAIRS` | `5.1` |
| `WAXED_OXIDIZED_CUT_COPPER_STAIRS` | `5.1` | `WAXED_CUT_COPPER_SLAB` | `1.35` | `WAXED_EXPOSED_CUT_COPPER_SLAB` | `2.55` |
| `WAXED_WEATHERED_CUT_COPPER_SLAB` | `2.55` | `WAXED_OXIDIZED_CUT_COPPER_SLAB` | `2.55` | `CHERRY_LOG` | `3.15` |
| `MANGROVE_LOG` | `3.15` | `MANGROVE_ROOTS` | `0.85` | `MUDDY_MANGROVE_ROOTS` | `1.15` |
| `STRIPPED_CHERRY_LOG` | `3.15` | `STRIPPED_MANGROVE_LOG` | `3.15` | `STRIPPED_CHERRY_WOOD` | `4.2` |
| `STRIPPED_MANGROVE_WOOD` | `4.2` | `STRIPPED_BAMBOO_BLOCK` | `0.8` | `BAMBOO_BLOCK` | `0.8` |
| `CHERRY_WOOD` | `4.2` | `MANGROVE_WOOD` | `4.2` | `SPONGE` | `20.0` |
| `GLASS` | `0.35` | `TINTED_GLASS` | `3.9` | `SANDSTONE` | `1.4` |
| `CHISELED_SANDSTONE` | `1.4` | `CUT_SANDSTONE` | `1.4` | `COBWEB` | `7.2` |
| `SHORT_GRASS` | `0.25` | `WHITE_WOOL` | `3.15` | `ORANGE_WOOL` | `3.3` |
| `MAGENTA_WOOL` | `3.3` | `LIGHT_BLUE_WOOL` | `3.35` | `YELLOW_WOOL` | `3.35` |
| `LIME_WOOL` | `3.3` | `PINK_WOOL` | `3.2` | `GRAY_WOOL` | `3.35` |
| `LIGHT_GRAY_WOOL` | `3.25` | `CYAN_WOOL` | `3.4` | `PURPLE_WOOL` | `3.35` |
| `BLUE_WOOL` | `3.5` | `BROWN_WOOL` | `3.45` | `GREEN_WOOL` | `3.4` |
| `RED_WOOL` | `3.25` | `BLACK_WOOL` | `3.5` | `MOSS_CARPET` | `0.6` |
| `MOSS_BLOCK` | `0.95` | `OAK_SLAB` | `0.13` | `SPRUCE_SLAB` | `0.13` |
| `BIRCH_SLAB` | `0.13` | `JUNGLE_SLAB` | `0.14` | `ACACIA_SLAB` | `0.14` |
| `CHERRY_SLAB` | `0.37` | `DARK_OAK_SLAB` | `0.14` | `MANGROVE_SLAB` | `0.37` |
| `BAMBOO_SLAB` | `0.2` | `BAMBOO_MOSAIC_SLAB` | `0.2` | `CRIMSON_SLAB` | `0.17` |
| `WARPED_SLAB` | `0.17` | `STONE_SLAB` | `0.09` | `SMOOTH_STONE_SLAB` | `0.09` |
| `SANDSTONE_SLAB` | `0.7` | `CUT_SANDSTONE_SLAB` | `0.7` | `PETRIFIED_OAK_SLAB` | `29.0` |
| `COBBLESTONE_SLAB` | `0.09` | `BRICK_SLAB` | `1.8` | `STONE_BRICK_SLAB` | `0.09` |
| `MUD_BRICK_SLAB` | `0.55` | `NETHER_BRICK_SLAB` | `0.16` | `QUARTZ_SLAB` | `3.5` |
| `RED_SANDSTONE_SLAB` | `0.9` | `CUT_RED_SANDSTONE_SLAB` | `0.9` | `PURPUR_SLAB` | `0.7` |
| `PRISMARINE_SLAB` | `2.25` | `PRISMARINE_BRICK_SLAB` | `5.05` | `DARK_PRISMARINE_SLAB` | `4.65` |
| `SMOOTH_QUARTZ` | `7.0` | `SMOOTH_RED_SANDSTONE` | `1.8` | `SMOOTH_SANDSTONE` | `1.4` |
| `SMOOTH_STONE` | `0.18` | `BRICKS` | `3.6` | `BRICK` | `0.9` |
| `CHISELED_BOOKSHELF` | `1.95` | `MOSSY_COBBLESTONE` | `0.8` | `OBSIDIAN` | `9.4` |
| `TORCH` | `0.14` | `END_ROD` | `1.8` | `PURPUR_BLOCK` | `1.4` |
| `PURPUR_PILLAR` | `1.4` | `PURPUR_STAIRS` | `1.4` | `CHEST` | `2.05` |
| `CRAFTING_TABLE` | `1.0` | `FURNACE` | `1.4` | `LADDER` | `0.3` |
| `COBBLESTONE_STAIRS` | `0.18` | `SNOW` | `0.3` | `ICE` | `0.9` |
| `SNOW_BLOCK` | `0.6` | `SNOWBALL` | `0.15` | `CLAY` | `3.6` |
| `CLAY_BALL` | `0.9` | `JUKEBOX` | `60.4` | `OAK_FENCE` | `0.44` |
| `SPRUCE_FENCE` | `0.43` | `BIRCH_FENCE` | `0.44` | `JUNGLE_FENCE` | `0.46` |
| `ACACIA_FENCE` | `0.47` | `CHERRY_FENCE` | `1.05` | `DARK_OAK_FENCE` | `0.46` |
| `MANGROVE_FENCE` | `1.05` | `BAMBOO_FENCE` | `0.6` | `CRIMSON_FENCE` | `0.55` |
| `WARPED_FENCE` | `0.55` | `CARVED_PUMPKIN` | `1.55` | `JACK_O_LANTERN` | `1.65` |
| `NETHERRACK` | `0.08` | `SOUL_SAND` | `1.35` | `SOUL_SOIL` | `1.15` |
| `BASALT` | `0.35` | `POLISHED_BASALT` | `0.35` | `SMOOTH_BASALT` | `0.35` |
| `SOUL_TORCH` | `0.42` | `INFESTED_STONE` | `1.6` | `INFESTED_COBBLESTONE` | `1.6` |
| `INFESTED_STONE_BRICKS` | `1.7` | `INFESTED_MOSSY_STONE_BRICKS` | `1.8` | `INFESTED_CRACKED_STONE_BRICKS` | `1.7` |
| `INFESTED_CHISELED_STONE_BRICKS` | `1.8` | `INFESTED_DEEPSLATE` | `1.7` | `STONE_BRICKS` | `0.18` |
| `MOSSY_STONE_BRICKS` | `0.8` | `CRACKED_STONE_BRICKS` | `0.18` | `CHISELED_STONE_BRICKS` | `0.18` |
| `PACKED_MUD` | `1.15` | `MUD_BRICKS` | `1.15` | `DEEPSLATE_BRICKS` | `0.22` |
| `CRACKED_DEEPSLATE_BRICKS` | `0.22` | `DEEPSLATE_TILES` | `0.22` | `CRACKED_DEEPSLATE_TILES` | `0.22` |
| `CHISELED_DEEPSLATE` | `0.22` | `IRON_BARS` | `1.65` | `CHAIN` | `5.5` |
| `GLASS_PANE` | `0.13` | `VINE` | `0.65` | `GLOW_LICHEN` | `0.9` |
| `LEAF_LITTER` | `0.14` | `BRICK_STAIRS` | `3.6` | `STONE_BRICK_STAIRS` | `0.18` |
| `MUD_BRICK_STAIRS` | `1.15` | `MYCELIUM` | `3.8` | `NETHER_BRICKS` | `0.32` |
| `CRACKED_NETHER_BRICKS` | `0.32` | `CHISELED_NETHER_BRICKS` | `0.32` | `NETHER_BRICK_FENCE` | `0.24` |
| `NETHER_BRICK_STAIRS` | `0.32` | `SCULK` | `1.1` | `SCULK_VEIN` | `0.85` |
| `SCULK_CATALYST` | `32.0` | `SCULK_SHRIEKER` | `74.0` | `ENCHANTING_TABLE` | `155.0` |
| `END_STONE` | `0.85` | `END_STONE_BRICKS` | `0.85` | `DRAGON_EGG` | `45000.0` |
| `SANDSTONE_STAIRS` | `1.4` | `ENDER_CHEST` | `81.8` | `OAK_STAIRS` | `0.4` |
| `SPRUCE_STAIRS` | `0.39` | `BIRCH_STAIRS` | `0.4` | `JUNGLE_STAIRS` | `0.42` |
| `ACACIA_STAIRS` | `0.43` | `CHERRY_STAIRS` | `1.1` | `DARK_OAK_STAIRS` | `0.42` |
| `MANGROVE_STAIRS` | `1.1` | `BAMBOO_STAIRS` | `0.6` | `BAMBOO_MOSAIC_STAIRS` | `0.6` |
| `CRIMSON_STAIRS` | `0.5` | `WARPED_STAIRS` | `0.5` | `BEACON` | `2320.0` |
| `ANVIL` | `139.0` | `CHIPPED_ANVIL` | `104.0` | `DAMAGED_ANVIL` | `69.5` |
| `CHISELED_QUARTZ_BLOCK` | `7.0` | `QUARTZ_BLOCK` | `7.0` | `QUARTZ_BRICKS` | `7.0` |
| `QUARTZ_PILLAR` | `7.0` | `QUARTZ_STAIRS` | `7.0` | `WHITE_TERRACOTTA` | `3.6` |
| `ORANGE_TERRACOTTA` | `3.6` | `MAGENTA_TERRACOTTA` | `3.6` | `LIGHT_BLUE_TERRACOTTA` | `3.6` |
| `YELLOW_TERRACOTTA` | `3.6` | `LIME_TERRACOTTA` | `3.6` | `PINK_TERRACOTTA` | `3.6` |
| `GRAY_TERRACOTTA` | `3.6` | `LIGHT_GRAY_TERRACOTTA` | `3.6` | `CYAN_TERRACOTTA` | `3.6` |
| `PURPLE_TERRACOTTA` | `3.6` | `BLUE_TERRACOTTA` | `3.6` | `BROWN_TERRACOTTA` | `3.6` |
| `GREEN_TERRACOTTA` | `3.6` | `RED_TERRACOTTA` | `3.6` | `WHITE_CARPET` | `2.1` |
| `ORANGE_CARPET` | `2.2` | `MAGENTA_CARPET` | `2.2` | `LIGHT_BLUE_CARPET` | `2.2` |
| `YELLOW_CARPET` | `2.2` | `LIME_CARPET` | `2.2` | `PINK_CARPET` | `2.1` |
| `GRAY_CARPET` | `2.2` | `LIGHT_GRAY_CARPET` | `2.15` | `CYAN_CARPET` | `2.25` |
| `PURPLE_CARPET` | `2.2` | `BLUE_CARPET` | `2.3` | `BROWN_CARPET` | `2.3` |
| `GREEN_CARPET` | `2.25` | `RED_CARPET` | `2.15` | `BLACK_CARPET` | `2.3` |
| `TERRACOTTA` | `3.6` | `PACKED_ICE` | `8.1` | `WHITE_STAINED_GLASS` | `0.35` |
| `ORANGE_STAINED_GLASS` | `0.37` | `MAGENTA_STAINED_GLASS` | `0.36` | `LIGHT_BLUE_STAINED_GLASS` | `0.37` |
| `YELLOW_STAINED_GLASS` | `0.37` | `LIME_STAINED_GLASS` | `0.36` | `PINK_STAINED_GLASS` | `0.36` |
| `GRAY_STAINED_GLASS` | `0.37` | `LIGHT_GRAY_STAINED_GLASS` | `0.36` | `CYAN_STAINED_GLASS` | `0.38` |
| `PURPLE_STAINED_GLASS` | `0.37` | `BLUE_STAINED_GLASS` | `0.39` | `BROWN_STAINED_GLASS` | `0.38` |
| `GREEN_STAINED_GLASS` | `0.38` | `RED_STAINED_GLASS` | `0.36` | `BLACK_STAINED_GLASS` | `0.39` |
| `WHITE_STAINED_GLASS_PANE` | `0.13` | `ORANGE_STAINED_GLASS_PANE` | `0.13` | `MAGENTA_STAINED_GLASS_PANE` | `0.13` |
| `LIGHT_BLUE_STAINED_GLASS_PANE` | `0.13` | `YELLOW_STAINED_GLASS_PANE` | `0.13` | `LIME_STAINED_GLASS_PANE` | `0.13` |
| `PINK_STAINED_GLASS_PANE` | `0.13` | `GRAY_STAINED_GLASS_PANE` | `0.13` | `LIGHT_GRAY_STAINED_GLASS_PANE` | `0.13` |
| `CYAN_STAINED_GLASS_PANE` | `0.14` | `PURPLE_STAINED_GLASS_PANE` | `0.13` | `BLUE_STAINED_GLASS_PANE` | `0.14` |
| `BROWN_STAINED_GLASS_PANE` | `0.14` | `GREEN_STAINED_GLASS_PANE` | `0.14` | `RED_STAINED_GLASS_PANE` | `0.13` |
| `BLACK_STAINED_GLASS_PANE` | `0.14` | `PRISMARINE` | `4.5` | `PRISMARINE_BRICKS` | `10.1` |
| `DARK_PRISMARINE` | `9.35` | `PRISMARINE_STAIRS` | `4.5` | `PRISMARINE_BRICK_STAIRS` | `10.1` |
| `DARK_PRISMARINE_STAIRS` | `9.35` | `RED_SANDSTONE` | `1.8` | `CHISELED_RED_SANDSTONE` | `1.8` |
| `CUT_RED_SANDSTONE` | `1.8` | `RED_SANDSTONE_STAIRS` | `1.8` | `MAGMA_BLOCK` | `2.4` |
| `RED_NETHER_BRICKS` | `2.4` | `SHULKER_BOX` | `72.8` | `WHITE_SHULKER_BOX` | `72.8` |
| `ORANGE_SHULKER_BOX` | `72.9` | `MAGENTA_SHULKER_BOX` | `72.9` | `LIGHT_BLUE_SHULKER_BOX` | `73.0` |
| `YELLOW_SHULKER_BOX` | `73.0` | `LIME_SHULKER_BOX` | `72.9` | `PINK_SHULKER_BOX` | `72.8` |
| `GRAY_SHULKER_BOX` | `73.0` | `LIGHT_GRAY_SHULKER_BOX` | `72.9` | `CYAN_SHULKER_BOX` | `73.0` |
| `PURPLE_SHULKER_BOX` | `73.0` | `BLUE_SHULKER_BOX` | `73.1` | `BROWN_SHULKER_BOX` | `73.1` |
| `GREEN_SHULKER_BOX` | `73.0` | `RED_SHULKER_BOX` | `72.9` | `BLACK_SHULKER_BOX` | `73.1` |
| `WHITE_GLAZED_TERRACOTTA` | `3.6` | `ORANGE_GLAZED_TERRACOTTA` | `3.6` | `MAGENTA_GLAZED_TERRACOTTA` | `3.6` |
| `LIGHT_BLUE_GLAZED_TERRACOTTA` | `3.6` | `YELLOW_GLAZED_TERRACOTTA` | `3.6` | `LIME_GLAZED_TERRACOTTA` | `3.6` |
| `PINK_GLAZED_TERRACOTTA` | `3.6` | `GRAY_GLAZED_TERRACOTTA` | `3.6` | `LIGHT_GRAY_GLAZED_TERRACOTTA` | `3.6` |
| `CYAN_GLAZED_TERRACOTTA` | `3.6` | `PURPLE_GLAZED_TERRACOTTA` | `3.6` | `BLUE_GLAZED_TERRACOTTA` | `3.6` |
| `BROWN_GLAZED_TERRACOTTA` | `3.6` | `GREEN_GLAZED_TERRACOTTA` | `3.6` | `RED_GLAZED_TERRACOTTA` | `3.6` |
| `BLACK_GLAZED_TERRACOTTA` | `3.6` | `WHITE_CONCRETE` | `0.4` | `ORANGE_CONCRETE` | `0.42` |
| `MAGENTA_CONCRETE` | `0.41` | `LIGHT_BLUE_CONCRETE` | `0.42` | `YELLOW_CONCRETE` | `0.42` |
| `LIME_CONCRETE` | `0.41` | `PINK_CONCRETE` | `0.41` | `GRAY_CONCRETE` | `0.42` |
| `LIGHT_GRAY_CONCRETE` | `0.41` | `CYAN_CONCRETE` | `0.43` | `PURPLE_CONCRETE` | `0.42` |
| `BLUE_CONCRETE` | `0.44` | `BROWN_CONCRETE` | `0.43` | `GREEN_CONCRETE` | `0.43` |
| `RED_CONCRETE` | `0.41` | `BLACK_CONCRETE` | `0.44` | `WHITE_CONCRETE_POWDER` | `0.4` |
| `ORANGE_CONCRETE_POWDER` | `0.42` | `MAGENTA_CONCRETE_POWDER` | `0.41` | `LIGHT_BLUE_CONCRETE_POWDER` | `0.42` |
| `YELLOW_CONCRETE_POWDER` | `0.42` | `LIME_CONCRETE_POWDER` | `0.41` | `PINK_CONCRETE_POWDER` | `0.41` |
| `GRAY_CONCRETE_POWDER` | `0.42` | `LIGHT_GRAY_CONCRETE_POWDER` | `0.41` | `CYAN_CONCRETE_POWDER` | `0.43` |
| `PURPLE_CONCRETE_POWDER` | `0.42` | `BLUE_CONCRETE_POWDER` | `0.44` | `BROWN_CONCRETE_POWDER` | `0.43` |
| `GREEN_CONCRETE_POWDER` | `0.43` | `RED_CONCRETE_POWDER` | `0.41` | `BLACK_CONCRETE_POWDER` | `0.44` |
| `TURTLE_EGG` | `28.0` | `SNIFFER_EGG` | `380.0` | `DEAD_TUBE_CORAL_BLOCK` | `2.15` |
| `DEAD_BRAIN_CORAL_BLOCK` | `2.15` | `DEAD_BUBBLE_CORAL_BLOCK` | `2.15` | `DEAD_FIRE_CORAL_BLOCK` | `2.15` |
| `DEAD_HORN_CORAL_BLOCK` | `2.15` | `TUBE_CORAL_BLOCK` | `5.3` | `BRAIN_CORAL_BLOCK` | `5.3` |
| `BUBBLE_CORAL_BLOCK` | `5.3` | `FIRE_CORAL_BLOCK` | `5.3` | `HORN_CORAL_BLOCK` | `5.3` |
| `BLUE_ICE` | `72.9` | `CONDUIT` | `431.0` | `POLISHED_GRANITE_STAIRS` | `0.24` |
| `SMOOTH_RED_SANDSTONE_STAIRS` | `1.8` | `MOSSY_STONE_BRICK_STAIRS` | `0.8` | `POLISHED_DIORITE_STAIRS` | `0.24` |
| `MOSSY_COBBLESTONE_STAIRS` | `0.8` | `END_STONE_BRICK_STAIRS` | `0.85` | `STONE_STAIRS` | `0.18` |
| `SMOOTH_SANDSTONE_STAIRS` | `1.4` | `SMOOTH_QUARTZ_STAIRS` | `7.0` | `GRANITE_STAIRS` | `0.24` |
| `ANDESITE_STAIRS` | `0.2` | `RED_NETHER_BRICK_STAIRS` | `2.4` | `POLISHED_ANDESITE_STAIRS` | `0.2` |
| `DIORITE_STAIRS` | `0.24` | `COBBLED_DEEPSLATE_STAIRS` | `0.22` | `POLISHED_DEEPSLATE_STAIRS` | `0.22` |
| `DEEPSLATE_BRICK_STAIRS` | `0.22` | `DEEPSLATE_TILE_STAIRS` | `0.22` | `POLISHED_GRANITE_SLAB` | `0.12` |
| `SMOOTH_RED_SANDSTONE_SLAB` | `0.9` | `MOSSY_STONE_BRICK_SLAB` | `0.4` | `POLISHED_DIORITE_SLAB` | `0.12` |
| `MOSSY_COBBLESTONE_SLAB` | `0.4` | `END_STONE_BRICK_SLAB` | `0.42` | `SMOOTH_SANDSTONE_SLAB` | `0.7` |
| `SMOOTH_QUARTZ_SLAB` | `3.5` | `GRANITE_SLAB` | `0.12` | `ANDESITE_SLAB` | `0.1` |
| `RED_NETHER_BRICK_SLAB` | `1.2` | `POLISHED_ANDESITE_SLAB` | `0.1` | `DIORITE_SLAB` | `0.12` |
| `COBBLED_DEEPSLATE_SLAB` | `0.11` | `POLISHED_DEEPSLATE_SLAB` | `0.11` | `DEEPSLATE_BRICK_SLAB` | `0.11` |
| `DEEPSLATE_TILE_SLAB` | `0.11` | `SCAFFOLDING` | `0.22` | `REDSTONE_TORCH` | `0.7` |
| `REPEATER` | `2.5` | `COMPARATOR` | `4.35` | `PISTON` | `6.55` |
| `STICKY_PISTON` | `8.55` | `HONEY_BLOCK` | `17.0` | `OBSERVER` | `3.95` |
| `HOPPER` | `24.5` | `DISPENSER` | `2.85` | `DROPPER` | `1.8` |
| `LECTERN` | `5.15` | `TARGET` | `10.2` | `LEVER` | `0.31` |
| `LIGHTNING_ROD` | `2.25` | `DAYLIGHT_DETECTOR` | `6.65` | `SCULK_SENSOR` | `42.0` |
| `CALIBRATED_SCULK_SENSOR` | `47.6` | `TRIPWIRE_HOOK` | `2.4` | `TRAPPED_CHEST` | `4.45` |
| `TNT` | `14.9` | `REDSTONE_LAMP` | `6.0` | `NOTE_BLOCK` | `2.65` |
| `STONE_BUTTON` | `0.18` | `POLISHED_BLACKSTONE_BUTTON` | `0.45` | `OAK_BUTTON` | `0.27` |
| `SPRUCE_BUTTON` | `0.26` | `BIRCH_BUTTON` | `0.27` | `JUNGLE_BUTTON` | `0.28` |
| `ACACIA_BUTTON` | `0.29` | `CHERRY_BUTTON` | `0.75` | `DARK_OAK_BUTTON` | `0.28` |
| `MANGROVE_BUTTON` | `0.75` | `BAMBOO_BUTTON` | `0.4` | `CRIMSON_BUTTON` | `0.35` |
| `WARPED_BUTTON` | `0.35` | `STONE_PRESSURE_PLATE` | `0.36` | `POLISHED_BLACKSTONE_PRESSURE_PLATE` | `0.9` |
| `LIGHT_WEIGHTED_PRESSURE_PLATE` | `13.5` | `HEAVY_WEIGHTED_PRESSURE_PLATE` | `9.0` | `OAK_PRESSURE_PLATE` | `0.5` |
| `SPRUCE_PRESSURE_PLATE` | `0.5` | `BIRCH_PRESSURE_PLATE` | `0.5` | `JUNGLE_PRESSURE_PLATE` | `0.55` |
| `ACACIA_PRESSURE_PLATE` | `0.55` | `CHERRY_PRESSURE_PLATE` | `1.5` | `DARK_OAK_PRESSURE_PLATE` | `0.55` |
| `MANGROVE_PRESSURE_PLATE` | `1.5` | `BAMBOO_PRESSURE_PLATE` | `0.8` | `CRIMSON_PRESSURE_PLATE` | `0.7` |
| `WARPED_PRESSURE_PLATE` | `0.7` | `IRON_DOOR` | `9.0` | `OAK_DOOR` | `0.5` |
| `SPRUCE_DOOR` | `0.5` | `BIRCH_DOOR` | `0.5` | `JUNGLE_DOOR` | `0.55` |
| `ACACIA_DOOR` | `0.55` | `CHERRY_DOOR` | `1.5` | `DARK_OAK_DOOR` | `0.55` |
| `MANGROVE_DOOR` | `1.5` | `BAMBOO_DOOR` | `0.8` | `CRIMSON_DOOR` | `0.7` |
| `WARPED_DOOR` | `0.7` | `COPPER_DOOR` | `1.5` | `EXPOSED_COPPER_DOOR` | `1.5` |
| `WEATHERED_COPPER_DOOR` | `1.5` | `OXIDIZED_COPPER_DOOR` | `1.5` | `WAXED_COPPER_DOOR` | `5.8` |
| `WAXED_EXPOSED_COPPER_DOOR` | `5.8` | `WAXED_WEATHERED_COPPER_DOOR` | `5.8` | `WAXED_OXIDIZED_COPPER_DOOR` | `5.8` |
| `IRON_TRAPDOOR` | `18.0` | `OAK_TRAPDOOR` | `0.8` | `SPRUCE_TRAPDOOR` | `0.75` |
| `BIRCH_TRAPDOOR` | `0.8` | `JUNGLE_TRAPDOOR` | `0.8` | `ACACIA_TRAPDOOR` | `0.85` |
| `CHERRY_TRAPDOOR` | `2.25` | `DARK_OAK_TRAPDOOR` | `0.8` | `MANGROVE_TRAPDOOR` | `2.25` |
| `BAMBOO_TRAPDOOR` | `1.2` | `CRIMSON_TRAPDOOR` | `1.05` | `WARPED_TRAPDOOR` | `1.05` |
| `COPPER_TRAPDOOR` | `3.0` | `EXPOSED_COPPER_TRAPDOOR` | `3.0` | `WEATHERED_COPPER_TRAPDOOR` | `3.0` |
| `OXIDIZED_COPPER_TRAPDOOR` | `3.0` | `WAXED_COPPER_TRAPDOOR` | `7.3` | `WAXED_EXPOSED_COPPER_TRAPDOOR` | `7.3` |
| `WAXED_WEATHERED_COPPER_TRAPDOOR` | `7.3` | `WAXED_OXIDIZED_COPPER_TRAPDOOR` | `7.3` | `OAK_FENCE_GATE` | `1.05` |
| `SPRUCE_FENCE_GATE` | `1.0` | `BIRCH_FENCE_GATE` | `1.05` | `JUNGLE_FENCE_GATE` | `1.05` |
| `ACACIA_FENCE_GATE` | `1.1` | `CHERRY_FENCE_GATE` | `2.0` | `DARK_OAK_FENCE_GATE` | `1.05` |
| `MANGROVE_FENCE_GATE` | `2.0` | `BAMBOO_FENCE_GATE` | `1.3` | `CRIMSON_FENCE_GATE` | `1.2` |
| `WARPED_FENCE_GATE` | `1.2` | `POWERED_RAIL` | `6.85` | `DETECTOR_RAIL` | `4.65` |
| `RAIL` | `1.65` | `ACTIVATOR_RAIL` | `4.65` | `MINECART` | `22.5` |
| `CHEST_MINECART` | `24.5` | `TNT_MINECART` | `37.4` | `HOPPER_MINECART` | `47.0` |
| `CARROT_ON_A_STICK` | `2.35` | `WARPED_FUNGUS_ON_A_STICK` | `3.05` | `OAK_BOAT` | `1.35` |
| `OAK_CHEST_BOAT` | `3.4` | `SPRUCE_BOAT` | `1.3` | `SPRUCE_CHEST_BOAT` | `3.35` |
| `BIRCH_BOAT` | `1.35` | `BIRCH_CHEST_BOAT` | `3.4` | `JUNGLE_BOAT` | `1.4` |
| `JUNGLE_CHEST_BOAT` | `3.45` | `ACACIA_BOAT` | `1.45` | `ACACIA_CHEST_BOAT` | `3.5` |
| `CHERRY_BOAT` | `3.75` | `CHERRY_CHEST_BOAT` | `5.8` | `DARK_OAK_BOAT` | `1.4` |
| `DARK_OAK_CHEST_BOAT` | `3.45` | `MANGROVE_BOAT` | `3.75` | `MANGROVE_CHEST_BOAT` | `5.8` |
| `BAMBOO_RAFT` | `2.0` | `BAMBOO_CHEST_RAFT` | `4.05` | `TURTLE_SCUTE` | `26.0` |
| `ARMADILLO_SCUTE` | `14.5` | `WOLF_ARMOR` | `87.0` | `APPLE` | `3.9` |
| `STICK` | `0.13` | `MUSHROOM_STEM` | `1.9` | `BREAD` | `2.6` |
| `FLINT` | `0.45` | `PAINTING` | `4.15` | `GOLDEN_APPLE` | `57.9` |
| `ENCHANTED_GOLDEN_APPLE` | `3900.0` | `OAK_SIGN` | `0.55` | `SPRUCE_SIGN` | `0.55` |
| `BIRCH_SIGN` | `0.55` | `JUNGLE_SIGN` | `0.6` | `ACACIA_SIGN` | `0.6` |
| `CHERRY_SIGN` | `1.5` | `DARK_OAK_SIGN` | `0.6` | `MANGROVE_SIGN` | `1.5` |
| `BAMBOO_SIGN` | `0.8` | `CRIMSON_SIGN` | `0.7` | `WARPED_SIGN` | `0.7` |
| `OAK_HANGING_SIGN` | `2.9` | `SPRUCE_HANGING_SIGN` | `2.85` | `BIRCH_HANGING_SIGN` | `2.9` |
| `JUNGLE_HANGING_SIGN` | `2.95` | `ACACIA_HANGING_SIGN` | `3.0` | `CHERRY_HANGING_SIGN` | `4.95` |
| `DARK_OAK_HANGING_SIGN` | `2.95` | `MANGROVE_HANGING_SIGN` | `4.95` | `BAMBOO_HANGING_SIGN` | `2.6` |
| `CRIMSON_HANGING_SIGN` | `3.25` | `WARPED_HANGING_SIGN` | `3.25` | `DRIED_KELP_BLOCK` | `2.6` |
| `PAPER` | `0.5` | `EGG` | `0.95` | `SUGAR` | `0.5` |
| `CAKE` | `4.55` | `WHITE_BED` | `10.2` | `ORANGE_BED` | `10.3` |
| `MAGENTA_BED` | `10.3` | `LIGHT_BLUE_BED` | `10.4` | `YELLOW_BED` | `10.4` |
| `LIME_BED` | `10.3` | `PINK_BED` | `10.2` | `GRAY_BED` | `10.4` |
| `LIGHT_GRAY_BED` | `10.3` | `CYAN_BED` | `10.4` | `PURPLE_BED` | `10.4` |
| `BLUE_BED` | `10.5` | `BROWN_BED` | `10.5` | `GREEN_BED` | `10.4` |
| `RED_BED` | `10.3` | `BLACK_BED` | `10.5` | `COOKIE` | `0.31` |
| `CRAFTER` | `26.4` | `FILLED_MAP` | `0.6` | `DRIED_KELP` | `0.29` |
| `GLASS_BOTTLE` | `0.35` | `FERMENTED_SPIDER_EYE` | `2.45` | `BLAZE_POWDER` | `2.9` |
| `BREWING_STAND` | `6.35` | `CAULDRON` | `31.5` | `ENDER_EYE` | `6.65` |
| `GLISTERING_MELON_SLICE` | `6.2` | `EXPERIENCE_BOTTLE` | `11.5` | `FIRE_CHARGE` | `2.0` |
| `WIND_CHARGE` | `6.0` | `BREEZE_ROD` | `24.0` | `MACE` | `6500.0` |
| `ITEM_FRAME` | `3.6` | `FLOWER_POT` | `2.7` | `MAP` | `11.7` |
| `GOLDEN_CARROT` | `6.7` | `SKELETON_SKULL` | `88.0` | `WITHER_SKELETON_SKULL` | `780.0` |
| `ZOMBIE_HEAD` | `88.0` | `CREEPER_HEAD` | `94.0` | `DRAGON_HEAD` | `1420.0` |
| `PIGLIN_HEAD` | `122.0` | `NETHER_STAR` | `2300.0` | `PUMPKIN_PIE` | `3.0` |
| `FIREWORK_STAR` | `2.7` | `NETHER_BRICK` | `0.08` | `RABBIT_STEW` | `3.2` |
| `RABBIT_FOOT` | `13.5` | `WHITE_BANNER` | `19.0` | `ORANGE_BANNER` | `19.9` |
| `MAGENTA_BANNER` | `19.9` | `LIGHT_BLUE_BANNER` | `20.2` | `YELLOW_BANNER` | `20.2` |
| `LIME_BANNER` | `19.9` | `PINK_BANNER` | `19.3` | `GRAY_BANNER` | `20.2` |
| `LIGHT_GRAY_BANNER` | `19.6` | `CYAN_BANNER` | `20.5` | `PURPLE_BANNER` | `20.2` |
| `BLUE_BANNER` | `21.1` | `BROWN_BANNER` | `20.8` | `GREEN_BANNER` | `20.5` |
| `RED_BANNER` | `19.6` | `BLACK_BANNER` | `21.1` | `END_CRYSTAL` | `23.2` |
| `POPPED_CHORUS_FRUIT` | `1.4` | `BEETROOT_SOUP` | `5.9` | `SPECTRAL_ARROW` | `1.9` |
| `SHIELD` | `6.05` | `MUSIC_DISC_13` | `52.0` | `MUSIC_DISC_CAT` | `52.0` |
| `MUSIC_DISC_BLOCKS` | `64.0` | `MUSIC_DISC_CHIRP` | `64.0` | `MUSIC_DISC_CREATOR` | `620.0` |
| `MUSIC_DISC_CREATOR_MUSIC_BOX` | `340.0` | `MUSIC_DISC_FAR` | `64.0` | `MUSIC_DISC_MALL` | `64.0` |
| `MUSIC_DISC_MELLOHI` | `64.0` | `MUSIC_DISC_STAL` | `64.0` | `MUSIC_DISC_STRAD` | `64.0` |
| `MUSIC_DISC_WARD` | `64.0` | `MUSIC_DISC_11` | `78.0` | `MUSIC_DISC_WAIT` | `64.0` |
| `MUSIC_DISC_OTHERSIDE` | `365.0` | `MUSIC_DISC_RELIC` | `325.0` | `MUSIC_DISC_5` | `423.0` |
| `MUSIC_DISC_PIGSTEP` | `485.0` | `MUSIC_DISC_PRECIPICE` | `340.0` | `DISC_FRAGMENT_5` | `47.0` |
| `SUSPICIOUS_STEW` | `2.35` | `LOOM` | `2.1` | `FLOWER_BANNER_PATTERN` | `0.8` |
| `CREEPER_BANNER_PATTERN` | `94.5` | `SKULL_BANNER_PATTERN` | `780.0` | `MOJANG_BANNER_PATTERN` | `3900.0` |
| `GLOBE_BANNER_PATTERN` | `105.0` | `PIGLIN_BANNER_PATTERN` | `165.0` | `FLOW_BANNER_PATTERN` | `235.0` |
| `GUSTER_BANNER_PATTERN` | `235.0` | `COMPOSTER` | `0.9` | `BARREL` | `1.8` |
| `SMOKER` | `5.65` | `BLAST_FURNACE` | `24.4` | `CARTOGRAPHY_TABLE` | `2.0` |
| `FLETCHING_TABLE` | `1.9` | `GRINDSTONE` | `0.85` | `SMITHING_TABLE` | `10.0` |
| `STONECUTTER` | `5.0` | `BELL` | `128.0` | `LANTERN` | `4.1` |
| `SOUL_LANTERN` | `4.4` | `CAMPFIRE` | `4.0` | `SOUL_CAMPFIRE` | `4.7` |
| `HONEYCOMB` | `4.3` | `BEE_NEST` | `36.0` | `BEEHIVE` | `14.4` |
| `HONEY_BOTTLE` | `4.6` | `LODESTONE` | `5.9` | `CRYING_OBSIDIAN` | `15.5` |
| `BLACKSTONE` | `0.45` | `CHISELED_RESIN_BRICKS` | `3.1` | `RESIN_BRICK_WALL` | `3.15` |
| `BLACKSTONE_SLAB` | `0.22` | `BLACKSTONE_STAIRS` | `0.45` | `GILDED_BLACKSTONE` | `15.0` |
| `POLISHED_BLACKSTONE` | `0.45` | `POLISHED_BLACKSTONE_SLAB` | `0.22` | `POLISHED_BLACKSTONE_STAIRS` | `0.45` |
| `CHISELED_POLISHED_BLACKSTONE` | `0.44` | `POLISHED_BLACKSTONE_BRICKS` | `0.45` | `POLISHED_BLACKSTONE_BRICK_SLAB` | `0.22` |
| `POLISHED_BLACKSTONE_BRICK_STAIRS` | `0.45` | `CRACKED_POLISHED_BLACKSTONE_BRICKS` | `0.45` | `RESPAWN_ANCHOR` | `104.0` |
| `CANDLE` | `5.05` | `WHITE_CANDLE` | `5.1` | `ORANGE_CANDLE` | `5.2` |
| `MAGENTA_CANDLE` | `5.2` | `LIGHT_BLUE_CANDLE` | `5.25` | `YELLOW_CANDLE` | `5.25` |
| `LIME_CANDLE` | `5.2` | `PINK_CANDLE` | `5.1` | `GRAY_CANDLE` | `5.25` |
| `LIGHT_GRAY_CANDLE` | `5.15` | `CYAN_CANDLE` | `5.3` | `PURPLE_CANDLE` | `5.25` |
| `BLUE_CANDLE` | `5.4` | `BROWN_CANDLE` | `5.35` | `GREEN_CANDLE` | `5.3` |
| `RED_CANDLE` | `5.15` | `BLACK_CANDLE` | `5.4` | `POINTED_DRIPSTONE` | `1.2` |
| `ANGLER_POTTERY_SHERD` | `43.0` | `ARCHER_POTTERY_SHERD` | `43.0` | `ARMS_UP_POTTERY_SHERD` | `43.0` |
| `BLADE_POTTERY_SHERD` | `43.0` | `BREWER_POTTERY_SHERD` | `43.0` | `BURN_POTTERY_SHERD` | `43.0` |
| `DANGER_POTTERY_SHERD` | `43.0` | `EXPLORER_POTTERY_SHERD` | `43.0` | `FLOW_POTTERY_SHERD` | `58.0` |
| `FRIEND_POTTERY_SHERD` | `43.0` | `GUSTER_POTTERY_SHERD` | `58.0` | `HEART_POTTERY_SHERD` | `43.0` |
| `HEARTBREAK_POTTERY_SHERD` | `43.0` | `HOWL_POTTERY_SHERD` | `43.0` | `MINER_POTTERY_SHERD` | `43.0` |
| `MOURNER_POTTERY_SHERD` | `43.0` | `PLENTY_POTTERY_SHERD` | `43.0` | `PRIZE_POTTERY_SHERD` | `43.0` |
| `SCRAPE_POTTERY_SHERD` | `58.0` | `SHEAF_POTTERY_SHERD` | `43.0` | `SHELTER_POTTERY_SHERD` | `43.0` |
| `SKULL_POTTERY_SHERD` | `43.0` | `TRIAL_KEY` | `72.0` | `OMINOUS_TRIAL_KEY` | `215.0` |
| `ACACIA_SHELF` | `1.15` | `ANDESITE_WALL` | `0.2` | `BAMBOO_SHELF` | `0.8` |
| `BIRCH_SHELF` | `1.05` | `BLACKSTONE_WALL` | `0.45` | `BLACK_BUNDLE` | `3.7` |
| `BLACK_TERRACOTTA` | `3.6` | `BLUE_BUNDLE` | `3.7` | `BLUE_EGG` | `0.95` |
| `BORDURE_INDENTED_BANNER_PATTERN` | `1.15` | `BOWL` | `0.19` | `BRICK_WALL` | `3.6` |
| `BROWN_BUNDLE` | `3.65` | `BROWN_EGG` | `0.95` | `BROWN_MUSHROOM_BLOCK` | `1.6` |
| `BUNDLE` | `3.35` | `CHERRY_SHELF` | `3.15` | `CHISELED_CINNABAR` | `0.9` |
| `CHISELED_SULFUR` | `0.9` | `CINNABAR` | `0.95` | `CINNABAR_BRICKS` | `0.95` |
| `CINNABAR_BRICK_SLAB` | `0.47` | `CINNABAR_BRICK_STAIRS` | `0.95` | `CINNABAR_BRICK_WALL` | `0.95` |
| `CINNABAR_SLAB` | `0.47` | `CINNABAR_STAIRS` | `0.95` | `CINNABAR_WALL` | `0.95` |
| `COBBLED_DEEPSLATE_WALL` | `0.22` | `COBBLESTONE_WALL` | `0.18` | `COPPER_BARS` | `0.28` |
| `COPPER_BULB` | `6.65` | `COPPER_CHAIN` | `0.9` | `COPPER_CHEST` | `8.05` |
| `COPPER_GOLEM_STATUE` | `17.0` | `COPPER_GRATE` | `1.65` | `COPPER_LANTERN` | `0.8` |
| `COPPER_TORCH` | `0.16` | `CREAKING_HEART` | `10.2` | `CRIMSON_SHELF` | `1.4` |
| `CYAN_BUNDLE` | `3.6` | `DARK_OAK_SHELF` | `1.1` | `DECORATED_POT` | `3.6` |
| `DEEPSLATE_BRICK_WALL` | `0.22` | `DEEPSLATE_TILE_WALL` | `0.22` | `DIORITE_WALL` | `0.24` |
| `DIRT_PATH` | `0.12` | `DRAGON_BREATH` | `38.0` | `DRIED_GHAST` | `114.0` |
| `END_STONE_BRICK_WALL` | `0.85` | `EXPOSED_COPPER_BARS` | `0.28` | `EXPOSED_COPPER_BULB` | `6.65` |
| `EXPOSED_COPPER_CHAIN` | `0.9` | `EXPOSED_COPPER_CHEST` | `8.05` | `EXPOSED_COPPER_GOLEM_STATUE` | `17.0` |
| `EXPOSED_COPPER_GRATE` | `1.65` | `EXPOSED_COPPER_LANTERN` | `0.8` | `EXPOSED_LIGHTNING_ROD` | `2.25` |
| `FARMLAND` | `0.12` | `FIELD_MASONED_BANNER_PATTERN` | `4.1` | `FURNACE_MINECART` | `23.9` |
| `GLOW_ITEM_FRAME` | `6.7` | `GRANITE_WALL` | `0.24` | `GRAY_BUNDLE` | `3.55` |
| `GREEN_BUNDLE` | `3.6` | `IRON_CHAIN` | `5.5` | `JUNGLE_SHELF` | `1.1` |
| `LIGHT_BLUE_BUNDLE` | `3.55` | `LIGHT_GRAY_BUNDLE` | `3.45` | `LIME_BUNDLE` | `3.5` |
| `MAGENTA_BUNDLE` | `3.5` | `MANGROVE_SHELF` | `3.15` | `MOSSY_COBBLESTONE_WALL` | `0.8` |
| `MOSSY_STONE_BRICK_WALL` | `0.8` | `MUD_BRICK_WALL` | `1.15` | `MUSHROOM_STEW` | `2.1` |
| `MUSIC_DISC_BOUNCE` | `155.0` | `MUSIC_DISC_LAVA_CHICKEN` | `155.0` | `MUSIC_DISC_TEARS` | `155.0` |
| `NETHER_BRICK_WALL` | `0.32` | `OAK_SHELF` | `1.05` | `OMINOUS_BOTTLE` | `45.0` |
| `ORANGE_BUNDLE` | `3.5` | `OXIDIZED_COPPER_BARS` | `0.28` | `OXIDIZED_COPPER_BULB` | `6.65` |
| `OXIDIZED_COPPER_CHAIN` | `0.9` | `OXIDIZED_COPPER_CHEST` | `8.05` | `OXIDIZED_COPPER_GOLEM_STATUE` | `17.0` |
| `OXIDIZED_COPPER_GRATE` | `1.65` | `OXIDIZED_COPPER_LANTERN` | `0.8` | `OXIDIZED_LIGHTNING_ROD` | `2.25` |
| `PALE_OAK_BOAT` | `1.95` | `PALE_OAK_BUTTON` | `0.39` | `PALE_OAK_CHEST_BOAT` | `4.0` |
| `PALE_OAK_DOOR` | `0.75` | `PALE_OAK_FENCE` | `0.6` | `PALE_OAK_FENCE_GATE` | `1.3` |
| `PALE_OAK_HANGING_SIGN` | `3.4` | `PALE_OAK_PLANKS` | `0.39` | `PALE_OAK_PRESSURE_PLATE` | `0.75` |
| `PALE_OAK_SHELF` | `1.55` | `PALE_OAK_SIGN` | `0.8` | `PALE_OAK_SLAB` | `0.19` |
| `PALE_OAK_STAIRS` | `0.55` | `PALE_OAK_TRAPDOOR` | `1.15` | `PINK_BUNDLE` | `3.4` |
| `PLAYER_HEAD` | `26.0` | `POLISHED_BLACKSTONE_BRICK_WALL` | `0.45` | `POLISHED_BLACKSTONE_WALL` | `0.45` |
| `POLISHED_CINNABAR` | `0.95` | `POLISHED_CINNABAR_SLAB` | `0.47` | `POLISHED_CINNABAR_STAIRS` | `0.95` |
| `POLISHED_CINNABAR_WALL` | `0.95` | `POLISHED_DEEPSLATE_WALL` | `0.22` | `POLISHED_SULFUR` | `0.95` |
| `POLISHED_SULFUR_SLAB` | `0.47` | `POLISHED_SULFUR_STAIRS` | `0.95` | `POLISHED_SULFUR_WALL` | `0.95` |
| `POLISHED_TUFF_WALL` | `0.07` | `POTENT_SULFUR` | `8.55` | `PRISMARINE_WALL` | `4.5` |
| `PURPLE_BUNDLE` | `3.55` | `RED_BUNDLE` | `3.45` | `RED_MUSHROOM_BLOCK` | `1.7` |
| `RED_NETHER_BRICK_WALL` | `2.4` | `RED_SANDSTONE_WALL` | `1.8` | `RESIN_BRICKS` | `3.15` |
| `RESIN_BRICK_SLAB` | `1.55` | `RESIN_BRICK_STAIRS` | `3.15` | `SANDSTONE_WALL` | `1.4` |
| `SNORT_POTTERY_SHERD` | `43.0` | `SPRUCE_SHELF` | `1.05` | `STONE_BRICK_WALL` | `0.18` |
| `SULFUR` | `0.95` | `SULFUR_BRICKS` | `0.95` | `SULFUR_BRICK_SLAB` | `0.47` |
| `SULFUR_BRICK_STAIRS` | `0.95` | `SULFUR_BRICK_WALL` | `0.95` | `SULFUR_SLAB` | `0.47` |
| `SULFUR_SPIKE` | `2.9` | `SULFUR_STAIRS` | `0.95` | `SULFUR_WALL` | `0.95` |
| `TUFF_BRICK_WALL` | `0.07` | `TUFF_WALL` | `0.42` | `WARPED_SHELF` | `1.4` |
| `WAXED_COPPER_BARS` | `4.55` | `WAXED_COPPER_BULB` | `9.85` | `WAXED_COPPER_CHAIN` | `5.2` |
| `WAXED_COPPER_CHEST` | `12.3` | `WAXED_COPPER_GOLEM_STATUE` | `21.3` | `WAXED_COPPER_GRATE` | `2.75` |
| `WAXED_COPPER_LANTERN` | `5.1` | `WAXED_EXPOSED_COPPER_BARS` | `4.55` | `WAXED_EXPOSED_COPPER_BULB` | `10.9` |
| `WAXED_EXPOSED_COPPER_CHAIN` | `5.2` | `WAXED_EXPOSED_COPPER_CHEST` | `12.3` | `WAXED_EXPOSED_COPPER_GOLEM_STATUE` | `21.3` |
| `WAXED_EXPOSED_COPPER_GRATE` | `5.1` | `WAXED_EXPOSED_COPPER_LANTERN` | `5.1` | `WAXED_EXPOSED_LIGHTNING_ROD` | `6.55` |
| `WAXED_LIGHTNING_ROD` | `6.55` | `WAXED_OXIDIZED_COPPER_BARS` | `4.55` | `WAXED_OXIDIZED_COPPER_BULB` | `10.9` |
| `WAXED_OXIDIZED_COPPER_CHAIN` | `5.2` | `WAXED_OXIDIZED_COPPER_CHEST` | `12.3` | `WAXED_OXIDIZED_COPPER_GOLEM_STATUE` | `21.3` |
| `WAXED_OXIDIZED_COPPER_GRATE` | `5.1` | `WAXED_OXIDIZED_COPPER_LANTERN` | `5.1` | `WAXED_OXIDIZED_LIGHTNING_ROD` | `6.55` |
| `WAXED_WEATHERED_COPPER_BARS` | `4.55` | `WAXED_WEATHERED_COPPER_BULB` | `10.9` | `WAXED_WEATHERED_COPPER_CHAIN` | `5.2` |
| `WAXED_WEATHERED_COPPER_CHEST` | `12.3` | `WAXED_WEATHERED_COPPER_GOLEM_STATUE` | `21.3` | `WAXED_WEATHERED_COPPER_GRATE` | `5.1` |
| `WAXED_WEATHERED_COPPER_LANTERN` | `5.1` | `WAXED_WEATHERED_LIGHTNING_ROD` | `6.55` | `WEATHERED_COPPER_BARS` | `0.28` |
| `WEATHERED_COPPER_BULB` | `6.65` | `WEATHERED_COPPER_CHAIN` | `0.9` | `WEATHERED_COPPER_CHEST` | `8.05` |
| `WEATHERED_COPPER_GOLEM_STATUE` | `17.0` | `WEATHERED_COPPER_GRATE` | `1.65` | `WEATHERED_COPPER_LANTERN` | `0.8` |
| `WEATHERED_LIGHTNING_ROD` | `2.25` | `WHITE_BUNDLE` | `3.4` | `YELLOW_BUNDLE` | `3.55` |

<details>
<summary>Default <code>PRICES</code> block as shipped</summary>

```yaml
# What one item sells for. An item made from others is worth at most what its ingredients cost,
# even at the highest sell multiplier, because Quick Buy sells everything listed here. Raising a
# crafted item above its ingredients lets players buy, craft and sell for free money.
PRICES:
  # Configuration section for Crops.
  CROPS:
    # The decimal value for Wheat. Available options: Any decimal number
    WHEAT: 2.1
    # The decimal value for Hay Block. Available options: Any decimal number
    HAY_BLOCK: 18.9
    # The decimal value for Beetroot. Available options: Any decimal number
    BEETROOT: 2.3
    # The decimal value for Carrot. Available options: Any decimal number
    CARROT: 1.7
    # The decimal value for Potato. Available options: Any decimal number
    POTATO: 1.65
    # The decimal value for Poisonous Potato. Available options: Any decimal number
    POISONOUS_POTATO: 1.1
    # The decimal value for Melon. Available options: Any decimal number
    MELON: 4.95
    # The decimal value for Melon Slice. Available options: Any decimal number
    MELON_SLICE: 0.55
    # The decimal value for Pumpkin. Available options: Any decimal number
    PUMPKIN: 3.8
    # The decimal value for Bamboo. Available options: Any decimal number
    BAMBOO: 0.22
    # The decimal value for Cocoa Beans. Available options: Any decimal number
    COCOA_BEANS: 1.9
    # The decimal value for Cactus. Available options: Any decimal number
    CACTUS: 1.45
    # The decimal value for Sweet Berries. Available options: Any decimal number
    SWEET_BERRIES: 1.2
    # The decimal value for Sugar Cane. Available options: Any decimal number
    SUGAR_CANE: 1.3
    # The decimal value for Red Mushroom. Available options: Any decimal number
    RED_MUSHROOM: 2.4
    # The decimal value for Brown Mushroom. Available options: Any decimal number
    BROWN_MUSHROOM: 2.3
    # The decimal value for Kelp. Available options: Any decimal number
    KELP: 0.7
    # The decimal value for Sea Pickle. Available options: Any decimal number
    SEA_PICKLE: 2.9
    # The decimal value for Glow Berries. Available options: Any decimal number
    GLOW_BERRIES: 1.8
    # The decimal value for Wheat Seeds. Available options: Any decimal number
    WHEAT_SEEDS: 0.3
    # The decimal value for Pumpkin Seeds. Available options: Any decimal number
    PUMPKIN_SEEDS: 0.95
# ... section continues, see the file on disk for the full block
```

</details>

---

## Section: `UNSELLABLE-ITEMS`

A list of 2 values:

```yaml
UNSELLABLE-ITEMS:
  - SPAWNER
  - VAULT
```

<details>
<summary>Default <code>UNSELLABLE-ITEMS</code> block as shipped</summary>

```yaml
# Configuration section for Unsellable Items.
```

</details>

---

Defaults above match the file shipped in the jar.
