# `shop.yml`

The server shop, in two halves. `SHOP-GUI` and `QUICK-BUY` are the DonutSMP-style quick buy
flow, which fills orders straight from the Auction House rather than from an infinite admin
stock. `SHARD-STORE` is the separate premium shop bought with Shards.

Shard shop entries can do more than give an item: `COMMAND` runs a console command,
`AMETHYST-TOOL` together with `AMETHYST-DURATION` grants one of the timed tools from
`amethyst-tools.yml`, and the quantity keys control how many a player may buy in one go.
Sell prices are not set here — they come from `worth.yml`.

A managed spawner is a `SHARD-STORE` entry whose `COMMAND` is
`spawner give {player} <type> {amount}`. The full list of shipped types and a paste-ready
block are in [Adding spawners to the Shard Shop](Economy-and-Marketplaces#adding-spawners-to-the-shard-shop).

Comment at the top of the shipped file:

```text
UltimateDonutSMP2 Shop Configuration
/shop is modern DonutSMP Quick Buy with full Auction House integration.
```

| | |
| :--- | :--- |
| **On disk** | `plugins/UltimateDonutSmp2/shop.yml` |
| **Commands** | `/shop`, `/shardshop`, `/sell` |
| **Player-facing text** | `CONFIG.SHOP` in `languages/<locale>.yml`. A text you change in this file wins over it |
| **Reload** | `/ultimatedonutsmp2 reload` |

## Sections in this file

| Section | Type | Contents |
| :--- | :--- | :--- |
| [`SHARD-STORE`](#section-shard-store) | section | 25 keys |
| [`CATEGORIES`](#section-categories) | section | Main category hub for `/shop` (when Quick Buy is off) and `/shop legacy` |
| [`RETURN-BUTTON`](#section-return-button) | section | Shared Back button for category pages |
| [`Category Pages`](#section-category-pages) | sections | `END-PAGE`, `NETHER-PAGE`, `GEAR-PAGE`, `FOOD-PAGE`, `SHARD-SHOP-PAGE`, and custom `<NAME>-PAGE` sections |
| [`SHOP-GUI`](#section-shop-gui) | section | 5 keys |
| [`QUICK-BUY`](#section-quick-buy) | section | 10 keys |
| [`YOUR-ITEMS`](#section-your-items) | section | 11 keys |
| [`INSERT-ITEM`](#section-insert-item) | section | 4 keys |
| [`CONFIRM-LISTING`](#section-confirm-listing) | section | 5 keys |
| [`TRANSACTIONS`](#section-transactions) | section | 4 keys |

---

## Section: `SHARD-STORE`

Shard Shop Menu (`/shardshop`). Items, slots, prices and texts are those of donutsmp.net in January 2027.
A server that already has a `shop.yml` keeps the shop that is in it.

`<shard>` in a lore is the purple shard picture. Bedrock players and everybody on Spigot see the `SYMBOL` of
`CURRENCY.SHARDS` in [config.yml](Config-config.yml) instead. A line with `<shard>` and a number is the price:
it stays out of the lore of the item that the player gets.

With `VANILLA-NAME` an item has the name that Minecraft gives it, in the language of the player. `NAME-COLOR`
colors that name, which would be aqua on an enchanted item. Spigot can't do that.

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SHARD-STORE.TITLE` | `string` | Any text | `Shard Shop` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `SHARD-STORE.SIZE` | `integer` | Any integer | `54` | Chest size. Must be a multiple of 9 between 9 and 54. |
| `SHARD-STORE.CURRENCY` | `string` | Any text | `SHARD` | `MONEY` or `SHARD`. |

### `SHARD-STORE.BUTTONS`

#### `SHARD-STORE.BUTTONS.BALANCE`

Opens the page that sells shards, SHARDS-SCREEN in dialog.yml

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SHARD-STORE.BUTTONS.BALANCE.SLOT` | `integer` | Any integer | `49` | Inventory slot, `0` is the top-left cell. |
| `SHARD-STORE.BUTTONS.BALANCE.MATERIAL` | `string` | Any text | `AMETHYST_SHARD` | Bukkit `Material` name for the icon. |
| `SHARD-STORE.BUTTONS.BALANCE.NAME` | `string` | Any text | `&fShard Shop` | Display name shown to players. |
| `SHARD-STORE.BUTTONS.BALANCE.LORE` | `list` | A list of values | _list of 3 items_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>SHARD-STORE.BUTTONS.BALANCE.LORE</code> (3 items)</summary>

```yaml
LORE:
  - '&7You have <shard> &#B34BFF&l{shards}'
  - ''
  - '&7&oVisit our website to purchase shards'
```

</details>

#### `SHARD-STORE.BUTTONS.RANKS`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SHARD-STORE.BUTTONS.RANKS.SLOT` | `integer` | Any integer | `50` | Inventory slot, `0` is the top-left cell. |
| `SHARD-STORE.BUTTONS.RANKS.MATERIAL` | `string` | Any text | `PLAYER_HEAD` | Bukkit `Material` name for the icon. |
| `SHARD-STORE.BUTTONS.RANKS.HEAD-TEXTURE` | `string` | Any text | `''` | Leave HEAD-TEXTURE empty so the icon stays the default Steve head. |
| `SHARD-STORE.BUTTONS.RANKS.NAME` | `string` | Any text | `&fRanks` | Display name shown to players. |
| `SHARD-STORE.BUTTONS.RANKS.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>SHARD-STORE.BUTTONS.RANKS.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&7&oClick to view'
```

</details>

### Entry schema (19 entries)

Each entry under `SHARD-STORE` is keyed by a name you choose, and every entry accepts the same options:

### Shipped entries

| Entry key | `DISPLAY-NAME` | `MATERIAL` | `SLOT` |
| :--- | :--- | :--- | :--- |
| `SWORD-AUTOATTACK` | `&#B34BFFShard Sword` | `NETHERITE_SWORD` | `0` |
| `PICKAXE-SILK` | `&#B34BFFShard Pickaxe` | `NETHERITE_PICKAXE` | `1` |
| `AXE-TREECHOP` | `&#B34BFFShard Axe` | `NETHERITE_AXE` | `2` |
| `AXE-SELL` | `&#B34BFFShard Sell Axe` | `NETHERITE_AXE` | `3` |
| `POTION-HASTE` | `&#B34BFFShard Potion of Haste` | `POTION` | `4` |
| `ARMOR-HELMET` | `&fNetherite Helmet` | `NETHERITE_HELMET` | `9` |
| `ARMOR-CHESTPLATE` | `&fNetherite Chestplate` | `NETHERITE_CHESTPLATE` | `10` |
| `ARMOR-LEGGINGS` | `&fNetherite Leggings` | `NETHERITE_LEGGINGS` | `11` |
| `ARMOR-BOOTS` | `&fNetherite Boots` | `NETHERITE_BOOTS` | `12` |
| `WEAPON-SWORD` | `&fNetherite Sword` | `NETHERITE_SWORD` | `13` |
| `TOOL-PICKAXE-SILK` | `&fNetherite Pickaxe` | `NETHERITE_PICKAXE` | `14` |
| `TOOL-PICKAXE-FORTUNE` | `&fNetherite Pickaxe` | `NETHERITE_PICKAXE` | `15` |
| `TOOL-SHOVEL` | `&fNetherite Shovel` | `NETHERITE_SHOVEL` | `16` |
| `TOOL-AXE` | `&fNetherite Axe` | `NETHERITE_AXE` | `17` |
| `WEAPON-MACE` | `&fMace` | `MACE` | `18` |
| `WEAPON-SPEAR` | `&fNetherite Spear` | `NETHERITE_SPEAR` | `19` |
| `TOOL-HOE` | `&fNetherite Hoe` | `NETHERITE_HOE` | `20` |
| `WEAPON-CROSSBOW` | `&fCrossbow` | `CROSSBOW` | `21` |
| `WEAPON-BOW` | `&fBow` | `BOW` | `22` |

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CURRENCY` | `string` | Any text | Required | `MONEY` or `SHARD`. |
| `DEFAULT-QUANTITY` | `integer` | Any integer | Required | Default quantity. |
| `DISPLAY-NAME` | `string` | Any text | Required | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `HIDE-QUANTITY-BUTTONS` | `boolean` | `true`, `false` | Required | On/off for hide quantity buttons. |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `MAX-QUANTITY` | `integer` | Any integer | Required | Max quantity. |
| `MIN-QUANTITY` | `integer` | Any integer | Required | Min quantity. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `UNIT-PRICE` | `integer` | Any integer | Required | Price for one item. |
| `ENCHANTMENTS` | `list` | A list of values | Optional (18/19) | The enchantments list. |
| `NAME-COLOR` | `string` | Any text | Optional (14/19) | Name color. |
| `VANILLA-NAME` | `boolean` | `true`, `false` | Optional (14/19) | On/off for vanilla name. |
| `HIDE-ENCHANTS` | `boolean` | `true`, `false` | Optional (6/19) | On/off for hide enchants. |
| `AMETHYST-DURATION` | `integer` | Any integer | Optional (5/19) | Amethyst duration. |
| `AMETHYST-TOOL` | `string` | Any text | Optional (5/19) | Amethyst tool. |
| `HAND-OVER-ITEM` | `boolean` | `true`, `false` | Optional (5/19) | On/off for hand over item. |
| `KEEP-DISPLAY` | `boolean` | `true`, `false` | Optional (5/19) | On/off for keep display. |
| `COMMAND` | `string` | Any text | Optional (4/19) | Console command, without a leading slash. Empty means none. |
| `GLINT` | `boolean` | `true`, `false` | Optional (1/19) | On/off for glint. |
| `HIDE-EFFECTS` | `boolean` | `true`, `false` | Optional (1/19) | Leaves out the lines that Minecraft writes about the effects, because LORE has its own |
| `POTION-COLOR` | `string` | Any text | Optional (1/19) | Potion color. |
| `POTION-EFFECTS` | `list` | A list of values | Optional (1/19) | The potion effects list. |

<details>
<summary>Default <code>SHARD-STORE</code> block as shipped</summary>

```yaml
# Shard Shop Menu (/shardshop). Items, slots, prices and texts are those of donutsmp.net in January 2027.
#
# <shard> in a lore is the purple shard picture. Bedrock players and everybody on Spigot see the SYMBOL of
# CURRENCY.SHARDS in config.yml instead. A line with <shard> and a number is the price: it stays out of the
# lore of the item that the player gets.
#
# With VANILLA-NAME an item has the name that Minecraft gives it, in the language of the player. NAME-COLOR
# colors it, because the name of an enchanted item would be aqua. Spigot can't do that.
SHARD-STORE:
  TITLE: "Shard Shop"
  SIZE: 54
  CURRENCY: SHARD

  BUTTONS:
    # Opens the page that sells shards, SHARDS-SCREEN in dialog.yml
    BALANCE:
      SLOT: 49
      MATERIAL: AMETHYST_SHARD
      NAME: "&fShard Shop"
      LORE:
        - "&7You have <shard> &#B34BFF&l{shards}"
        - ""
        - "&7&oVisit our website to purchase shards"
    RANKS:
      SLOT: 50
      MATERIAL: PLAYER_HEAD
      # Leave HEAD-TEXTURE empty so the icon stays the default Steve head.
      HEAD-TEXTURE: ""
      NAME: "&fRanks"
      LORE:
        - "&7&oClick to view"

  SWORD-AUTOATTACK:
    CURRENCY: SHARD
    MATERIAL: "NETHERITE_SWORD"
    HIDE-ENCHANTS: true
    ENCHANTMENTS:
      - "SHARPNESS:5"
      - "SWEEPING_EDGE:3"
      - "FIRE_ASPECT:2"
      - "KNOCKBACK:2"
      - "LOOTING:3"
      - "UNBREAKING:3"
      - "MENDING:1"
    DISPLAY-NAME: "&#B34BFFShard Sword"
    SLOT: 0
    UNIT-PRICE: 1500
    LORE:
# ... section continues, see the file on disk for the full block
```

</details>

---

## Section: `CATEGORIES`

Category hub opened by `/shop` when `QUICK-BUY.ENABLED` is `false`, and always reachable via `/shop legacy`. Existing `shop.yml` files that predate this section automatically receive `CATEGORIES` and the five default category pages on startup.

### Hub options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CATEGORIES.HUB-TITLE` | `string` | Any text | `&8Shop` | Main shop chest title (`CATEGORIES.TITLE` also works as a fallback). |
| `CATEGORIES.HUB-SIZE` | `integer` | `9`, `18`, `27`, `36`, `45`, `54` | `27` | Chest size of the main shop hub (`CATEGORIES.SIZE` also works). |
| `CATEGORIES.FILLER-MATERIAL` | `string` | Bukkit `Material` or `AIR` | `GRAY_STAINED_GLASS_PANE` | Background filler pane for the hub (also inherited by category pages that omit their own `FILLER-MATERIAL`). |
| `CATEGORIES.LAYOUT` | `list` | Up to 6 nine-character row strings | `[]` | Optional letter-grid layout. `I` or `.` marks category slots, `X` draws `FILLER-MATERIAL`, space or `-` stays empty, and control letters (`V`=Favorites, `F`=First, `P`=Previous, `C`=Page Info, `N`=Next, `L`=Last) place controls. |
| `CATEGORIES.ORDER` | `list` | List of category keys | `[END, NETHER, GEAR, FOOD, SHARD]` | Display order for category entries. Categories omitted from `ORDER` still load after the listed ones. |
| `CATEGORIES.PAGES` | `integer` | Positive integer | `1` | Optional explicit hub page count when placing categories across multiple hub pages. |
| `CATEGORIES.FIRST-PAGE-SLOT`, `PREVIOUS-PAGE-SLOT`, `PAGE-INFO-SLOT`, `NEXT-PAGE-SLOT`, `LAST-PAGE-SLOT` | `integer` | Slot index or `-1` | Bottom row | Hub pagination button slots (only shown when the hub has more than one page). |

### Category entry schema

Each entry under `CATEGORIES.<KEY>` represents one icon in the shop hub:

| Key | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `ENABLED` | `boolean` | `true`, `false` | `true` | Shows or hides the category. |
| `OPENS-PAGE` | `string` | Top-level page section name | `<KEY>-MENU` | Category page section to open when clicked (for example `END-PAGE` or `BLOCKS-PAGE`). |
| `MATERIAL` | `string` | Bukkit `Material` | `STONE` | Icon material. |
| `DISPLAY-NAME` | `string` | Any text | Entry key | Display name with `&` and `&#RRGGBB` color codes. |
| `LORE` | `list` | List of strings | `[]` | Tooltip lines. |
| `SLOT` | `integer` | `0` to `HUB-SIZE - 1` | `0` | Slot inside the hub page. |
| `PAGE` | `integer` | `1` or higher | `1` | Optional 1-based hub page number for multi-page shop hubs. |
| `COMMAND` / `COMMANDS` | `string` or `list` | Command string(s) | _none_ | Runs command(s) when clicked instead of opening a page. Plain commands and `[player] ...` run as the clicking player, `[console] ...` runs from console, and `{player}` / `%player%` / `{username}` expand to the player's name. |

---

## Section: `RETURN-BUTTON`

Shared Back button placed on every category page (can also be overridden per page under `<PAGE>.RETURN-BUTTON`):

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `RETURN-BUTTON.MATERIAL` | `string` | Bukkit `Material` | `RED_STAINED_GLASS_PANE` | Icon material. |
| `RETURN-BUTTON.DISPLAY-NAME` | `string` | Any text | `&cBack` | Display name. |
| `RETURN-BUTTON.LORE` | `list` | List of strings | `['&7Return to the shop']` | Tooltip lines. |

---

## Section: Category Pages

Shipped pages are `END-PAGE`, `NETHER-PAGE`, `GEAR-PAGE`, `FOOD-PAGE`, and `SHARD-SHOP-PAGE`. You can add any number of extra `<NAME>-PAGE` sections in `shop.yml` or create them in-game with `/shop addpage <name> [size] [slot] [hubPage]`.

### Page options (configurable separately per category)

| Option | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `TITLE` | `string` | Any text | `&8Shop` | Chest title for this category. |
| `SIZE` | `integer` | `9`, `18`, `27`, `36`, `45`, `54` | `27` | Chest size for this category independently of other categories and the hub. |
| `CURRENCY` | `string` | `MONEY`, `SHARD` | `MONEY` | Default currency for items on this page. |
| `FILLER-MATERIAL` | `string` | Bukkit `Material` or `AIR` | Inherited from `CATEGORIES` | Background glass pane for this category alone. |
| `LAYOUT` | `list` | Up to 6 nine-character row strings | `[]` | Optional letter-grid layout for this category (`I`/`.` item slots, `X` filler, `B` back, `F`/`P`/`C`/`N`/`L` paging controls). |
| `PAGES` | `integer` | Positive integer | Auto | Optional explicit number of pages inside this category. |
| `ITEMS-PER-PAGE` | `integer` | Positive integer | Content slot count | Maximum items per page when auto-paginating. |
| `RETURN-BUTTON-SLOT` | `integer` | Slot index or `-1` | `SIZE - 9` | Back button slot (`-1` hides it). |
| `FIRST-PAGE-SLOT`, `PREVIOUS-PAGE-SLOT`, `PAGE-INFO-SLOT`, `NEXT-PAGE-SLOT`, `LAST-PAGE-SLOT` | `integer` | Slot index or `-1` | Bottom row | Pagination control slots (`-1` hides a control). |
| `RETURN-BUTTON` | `section` | `MATERIAL`, `DISPLAY-NAME`, `LORE` | Top-level `RETURN-BUTTON` | Optional per-category Back button override. |

### Item options under `<PAGE>.ITEMS.<ITEM_KEY>`

| Key | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `MATERIAL` | `string` | Bukkit `Material` | Required | Item material. |
| `DISPLAY-NAME` | `string` | Any text | Entry key | Display name shown in the shop. |
| `LORE` | `list` | List of strings | `[]` | Item lore lines. |
| `SLOT` | `integer` | `0` to `SIZE - 1` | `0` | Slot on its page. |
| `PAGE` | `integer` | `1` or higher | `1` | Optional 1-based page number inside this category (preserves exact `SLOT` placement per page). |
| `UNIT-PRICE` | `number` | `0` or higher | `0` | Cost per single item. |
| `CURRENCY` | `string` | `MONEY`, `SHARD` | Page `CURRENCY` | Overrides currency for this item. |
| `COMMAND` / `COMMANDS` | `string` or `list` | Command string(s) | _none_ | Command(s) executed on purchase. Plain commands and `[console] ...` run from console; `[player] ...` runs as the buyer. Placeholders: `{player}`, `%player%`, `{username}`, `%username%`, `{amount}`, `%amount%`, `{quantity}`, `%quantity%`. |
| `HAND-OVER-ITEM` | `boolean` | `true`, `false` | `true` | Set to `false` for command-only items so the physical icon is not given. |
| `KEEP-DISPLAY` | `boolean` | `true`, `false` | `false` | Keeps the configured display name and lore on the delivered item. |
| `ENCHANTMENTS` | `list` | `ENCHANT:LEVEL` entries | `[]` | Enchantments applied to the item. |
| `POTION-EFFECTS` / `POTION-COLOR` | `list` / `string` | Effect specs / hex color | _none_ | Custom potion or tipped arrow effects. |
| `ITEM-DATA` | `string` | Serialized item data | _none_ | Full NBT/custom item payload saved automatically by `/shop additem`. |
| `MIN-QUANTITY`, `MAX-QUANTITY`, `DEFAULT-QUANTITY`, `HIDE-QUANTITY-BUTTONS` | `integer` / `boolean` | Numbers / toggle | Global checkout defaults | Per-item checkout quantity limits. |

### Admin shop commands (`ultimatedonutsmp2.admin.shop`)

- `/shop additem <category> <price> [slot|auto] [page] [MONEY|SHARD]` (alias `/shop addhand`): saves the exact item in your main hand (name, lore, enchantments, and full item data) to a category page in `shop.yml`.
- `/shop addpage <name> [size] [slot|auto] [hubPage]` (alias `/shop addcategory`): creates a new shop category in `CATEGORIES` (using your held item as the icon, or a chest if empty) along with its `<NAME>-PAGE` section.
- `/shop setsize <hub|category> <9|18|27|36|45|54>`: changes the GUI size of the main shop hub or a single category page.
- `/shop addcommand <category> <itemKey> <command...>`: attaches a console or `[player]` command to an existing shop item.
- `/shop reload`: reloads `shop.yml`, `menus.yml`, and `sounds.yml`.

---

## Section: `SHOP-GUI`

Configuration section for Shop Web Analytics Server

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SHOP-GUI.SHOW-AUCTION-PRICE` | `boolean` | `true`, `false` | `false` | Show the cheapest Auction House price on legacy shop items. When `false` (or for command-only items such as spawners and crate keys), `{auction_line}` and `{auction_action}` are omitted from `SHOP-GUI.ITEM.LORE`. |
| `SHOP-GUI.USE-LEGACY-SHARD-SHOP` | `boolean` | `true`, `false` | `false` | When `true`, `/shardshop` opens the legacy shop's Shard Shop category page (`CATEGORIES.SHARD.OPENS-PAGE`, default `SHARD-SHOP-PAGE`) instead of `SHARD-STORE`. |

### `SHOP-GUI.ITEM`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SHOP-GUI.ITEM.LORE` | `list` | A list of values | _list of 3 items_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>SHOP-GUI.ITEM.LORE</code> (3 items)</summary>

```yaml
LORE:
  - '&7Price: {shop_price}'
  - ''
  - '&eBuy this item'
```

</details>

### `SHOP-GUI.FAVORITES`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SHOP-GUI.FAVORITES.ENABLED` | `boolean` | `true`, `false` | `false` | Turns the `FAVORITES` section on or off. |

### `SHOP-GUI.WEB-SERVER`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SHOP-GUI.WEB-SERVER.ENABLED` | `boolean` | `true`, `false` | `false` | Set to true to enable the embedded Shop Analytics web server |
| `SHOP-GUI.WEB-SERVER.PORT` | `integer` | Any integer | `8080` | Port for the embedded web server (e.g. 8080 or 25580) |
| `SHOP-GUI.WEB-SERVER.PUBLIC-URL` | `string` | Any text | `''` | Optional custom domain or public URL (e.g. "https://stats.ultimatedonutsmp2mc.net" or "http://192.168.1.15:8080/stats") If left empty (""), it automatically resolves to http://localhost:&lt;PORT&gt;/stats |

<details>
<summary>Default <code>SHOP-GUI</code> block as shipped</summary>

```yaml
# Configuration section for Shop Web Analytics Server
SHOP-GUI:
  SHOW-AUCTION-PRICE: false
  USE-LEGACY-SHARD-SHOP: false
  # Configuration section for Item.
  ITEM:
    # Configuration section for Lore.
    LORE:
    - '&7Price: {shop_price}'
    - ''
    - '&eBuy this item'
  FAVORITES:
    ENABLED: false
  WEB-SERVER:
    # Set to true to enable the embedded Shop Analytics web server
    ENABLED: false
    # Port for the embedded web server (e.g. 8080 or 25580)
    PORT: 8080
    # Optional custom domain or public URL (e.g. "https://stats.ultimatedonutsmp2mc.net" or "http://192.168.1.15:8080/stats")
    # If left empty (""), it automatically resolves to http://localhost:<PORT>/stats
    PUBLIC-URL: ""
```

</details>

---

## Section: `QUICK-BUY`

Quick Buy configuration (/shop overhaul)

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `QUICK-BUY.ENABLED` | `boolean` | `true`, `false` | `true` | /shop opens Quick Buy. false opens the category menu instead, and /shop legacy always does |
| `QUICK-BUY.ACTIONBAR-TEXT` | `string` | Any text | `&fYours: {amount} {item} for &a$ &f{price}` | Action bar message displayed above the hotbar when purchasing an item. Set to `''` or `'none'` to disable. Placeholders: {amount}, {item}, {price}, {price_formatted} |
| `QUICK-BUY.PURCHASE-MESSAGE` | `string` | Any text | `&aPurchased &f{amount}x {item}&a for &f${price}&a!` | Chat message sent when purchasing an item from Quick Buy. Set to `''` or `'none'` to disable. Placeholders: {amount}, {item}, {price}, {price_formatted} |
| `QUICK-BUY.PURCHASE-SOUND` | `string` | Any text | `minecraft:entity.experience_orb.pickup\|1.0\|1.0` | Optional override for the purchase sound. Leave blank to use sounds.yml QUICK_BUY.PURCHASED. |
| `QUICK-BUY.TITLE` | `string` | Any text | `&8Quick Buy` | Main GUI title and inventory size |
| `QUICK-BUY.SIZE` | `integer` | Any integer | `54` | Chest size. Must be a multiple of 9 between 9 and 54. |
| `QUICK-BUY.FILLER-MATERIAL` | `string` | Bukkit `Material` | `LIGHT_GRAY_STAINED_GLASS_PANE` | Material rendered on `X` slots when `QUICK-BUY.LAYOUT` is configured. |
| `QUICK-BUY.LAYOUT` | `list` | Up to 6 nine-character row strings | `[]` | Optional letter-grid layout. `I` or `.` marks quick-buy slots, `X` marks filler, and control letters (`F`, `R`, `A`, `S`, `M`, `E`, or each button's `SYMBOL`) place buttons. |

### `QUICK-BUY.PRICING`

Dynamic pricing settings for Quick Buy and market price estimation

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `QUICK-BUY.PRICING.USE-AUCTION-HOUSE` | `boolean` | `true`, `false` | `true` | Whether to follow the lowest active Auction House price when available |
| `QUICK-BUY.PRICING.WORTH-MULTIPLIER` | `decimal` | Any decimal number | `1.0` | Multiplier applied when using baseline price from worth.yml (default: 1.0) |
| `QUICK-BUY.PRICING.AUTO-BALANCE-MISSING` | `boolean` | `true`, `false` | `true` | Automatically calculate a fair balanced price for items missing from worth.yml |
| `QUICK-BUY.PRICING.AUTO-BALANCE-MULTIPLIER` | `decimal` | Any decimal number | `1.0` | Multiplier applied to automatically balanced prices (default: 1.0) |
| `QUICK-BUY.PRICING.UNLISTED` | `string` | `WORTH`, `AUCTION-ONLY` | `WORTH` | WORTH (default) still prices items that are not listed under FIXED-ITEMS from worth.yml. AUCTION-ONLY leaves those items out of stock until a matching auction listing exists. |
| `QUICK-BUY.PRICING.FIXED-ITEMS` | `map` | Bukkit material, or `ENCHANTED_BOOK:<ENCHANT>:<LEVEL>`, to a price per item | _commented out_ | A material under FIXED-ITEMS sells at that price per item even when the auction house is empty. A cheaper auction listing still wins. A more expensive listing is ignored. Enchantment worth from worth.yml is added on top of a sword or tool. `ENCHANTED_BOOK: 23332` covers every enchanted book at that price. A line such as `ENCHANTED_BOOK:SHARPNESS:3` overrides just that book. |

For how players pick enchants on those pins and how `worth.yml` surcharges stack on the base price,
see [How to add enchants to fixed items](Economy-and-Marketplaces#how-to-add-enchants-to-fixed-items)
in the economy guide.

### `QUICK-BUY.CHOOSE-ITEM`

Item selection dialog configuration (Choose Item screen)

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `QUICK-BUY.CHOOSE-ITEM.MODE` | `string` | Any text | `VANILLA` | Mode for obtaining selectable items: VANILLA: all items/blocks/armor/swords directly from vanilla Minecraft matching the server version (default) CUSTOM: items configured in worth.yml |
| `QUICK-BUY.CHOOSE-ITEM.MAX-ITEMS` | `integer` | Any integer | `2000` | Maximum number of items to display in the selection list (default: 2000) |
| `QUICK-BUY.CHOOSE-ITEM.BLACKLIST` | `list` | A list of values | _list of 30 items_ | Extra materials hidden from Quick Buy's Choose Item screen. Does not affect /orders. Wildcards such as *_SPAWN_EGG are allowed. Command-block variants, infested blocks, and spawn eggs are always hidden even if omitted here. |

<details>
<summary>Default contents of <code>QUICK-BUY.CHOOSE-ITEM.BLACKLIST</code> (30 items)</summary>

```yaml
BLACKLIST:
  - 'BEDROCK'
  - 'BARRIER'
  - 'COMMAND_BLOCK'
  - 'CHAIN_COMMAND_BLOCK'
  - 'REPEATING_COMMAND_BLOCK'
  - 'COMMAND_BLOCK_MINECART'
  - 'STRUCTURE_BLOCK'
  - 'STRUCTURE_VOID'
  - 'JIGSAW'
  - 'LIGHT'
  - 'DEBUG_STICK'
  - 'KNOWLEDGE_BOOK'
  - 'TEST_BLOCK'
  - 'TEST_INSTANCE_BLOCK'
  - 'END_PORTAL_FRAME'
  - 'SPAWNER'
  - 'TRIAL_SPAWNER'
  - 'VAULT'
  - 'SPAWNER_EGG'
  - 'REINFORCED_DEEPSLATE'
  - 'BUDDING_AMETHYST'
  - 'FARMLAND'
  - 'DIRT_PATH'
  - 'CHORUS_PLANT'
  - 'PETRIFIED_OAK_SLAB'
  - 'FROGSPAWN'
  - 'SUSPICIOUS_SAND'
  - 'SUSPICIOUS_GRAVEL'
  - '*_SPAWN_EGG'
  - 'INFESTED_*'
```

</details>

### `QUICK-BUY.EMPTY-SLOT`

Configuration for empty grid slots (slots 0-44)

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `QUICK-BUY.EMPTY-SLOT.MATERIAL` | `string` | Any text | `GRAY_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `QUICK-BUY.EMPTY-SLOT.NAME` | `string` | Any text | `&fFree Slot` | Display name shown to players. |
| `QUICK-BUY.EMPTY-SLOT.LORE` | `list` | A list of values | _list of 2 items_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>QUICK-BUY.EMPTY-SLOT.LORE</code> (2 items)</summary>

```yaml
LORE:
  - '&o&7Pick what you'
  - '&o&7buy most often'
```

</details>

### `QUICK-BUY.ITEM`

Item display and pricing lore formats for pinned quick buy items

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `QUICK-BUY.ITEM.PRICE-FORMAT` | `string` | Any text | `&a$ &f{price}` | Lore for the pinned item. `{price}` is the cost of the whole pin, unit price times the amount. |
| `QUICK-BUY.ITEM.OUT-OF-STOCK` | `string` | Any text | `&cSold out` | Out of stock. |
| `QUICK-BUY.ITEM.EDIT-REMOVE-LORE` | `string` | Any text | `&o&7Take it off` | Edit remove lore. |
| `QUICK-BUY.ITEM.EDIT-RESTORE-LORE` | `string` | Any text | `&o&7Put it back` | Edit restore lore. |

### `QUICK-BUY.BUTTONS`

Bottom navigation buttons in Quick Buy GUI

#### Entry schema (6 entries)

Each entry under `QUICK-BUY.BUTTONS` is keyed by a name you choose, and every entry accepts the same options:

#### Shipped entries

| Entry key | `NAME` | `MATERIAL` | `SLOT` |
| :--- | :--- | :--- | :--- |
| `FILTER` | `&fFilter` | `HOPPER` | `47` |
| `REFRESH` | `&fQuick Buy` | `ENDER_CHEST` | `48` |
| `AUCTION` | `&fAuction` | `ANVIL` | `49` |
| `SEARCH` | `&fSearch` | `OAK_SIGN` | `50` |
| `YOUR-ITEMS` | `&fMy Listings` | `CHEST` | `51` |
| `EDIT` | `&fEdit` | `STICK` | `53` |

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `NAME` | `string` | Any text | Required | Display name shown to players. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `LORE` | `string` | Any text | Optional (5/6) | Tooltip lines under the item name. |
| `ACTIVE-QUERY-LORE` | `list` | A list of values | Optional (1/6) | The active query lore list. |
| `LORE-EDITING` | `string` | Any text | Optional (1/6) | Lore editing. |
| `LORE-NORMAL` | `string` | Any text | Optional (1/6) | Lore normal. |
| `OPTIONS` | `section` | — | Optional (1/6) | The names of the options below the lore |
| `SYMBOL` | `string` | Single character | Optional | Custom letter used for this button when `QUICK-BUY.LAYOUT` is configured. |
| `COMMAND` | `string` | Command string | Optional | Runs a command instead of the built-in action when clicked. Supports `[player]` (default), `[console]`, `{player}`, and `%player%`. |

##### `QUICK-BUY.BUTTONS.<entry>.OPTIONS`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CHEAPEST` | `string` | Any text | Required | Cheapest. |
| `DEFAULT` | `string` | Any text | Required | Default. |
| `MOST_EXPENSIVE` | `string` | Any text | Required | Most expensive. |
| `NAME` | `string` | Any text | Required | Display name shown to players. |

<details>
<summary>Default <code>QUICK-BUY</code> block as shipped</summary>

```yaml
# Quick Buy configuration (/shop overhaul)
QUICK-BUY:
  # /shop opens Quick Buy. false opens the category menu instead, and /shop legacy always does
  ENABLED: true

  # Action bar message displayed above the hotbar when purchasing an item. Set to '' or 'none' to disable.
  # Placeholders: {amount}, {item}, {price}, {price_formatted}
  ACTIONBAR-TEXT: "&fYours: {amount} {item} for &a$ &f{price}"

  # Chat message sent when purchasing an item from Quick Buy. Set to '' or 'none' to disable.
  # Placeholders: {amount}, {item}, {price}, {price_formatted}
  PURCHASE-MESSAGE: "&aPurchased &f{amount}x {item}&a for &f${price}&a!"

  # Optional override for the purchase sound. Leave blank to use sounds.yml QUICK_BUY.PURCHASED.
  PURCHASE-SOUND: "minecraft:entity.experience_orb.pickup|1.0|1.0"

  # Dynamic pricing settings for Quick Buy and market price estimation
  PRICING:
    # Whether to follow the lowest active Auction House price when available
    USE-AUCTION-HOUSE: true
    # Multiplier applied when using baseline price from worth.yml (default: 1.0)
    WORTH-MULTIPLIER: 1.0
    # Automatically calculate a fair balanced price for items missing from worth.yml
    AUTO-BALANCE-MISSING: true
    # Multiplier applied to automatically balanced prices (default: 1.0)
    AUTO-BALANCE-MULTIPLIER: 1.0
    # WORTH (default) still prices items that are not listed under FIXED-ITEMS from worth.yml.
    # AUCTION-ONLY leaves those items out of stock until a matching auction listing exists.
    # A material under FIXED-ITEMS sells at that price per item even when the auction house is empty.
    # A cheaper auction listing still wins. A more expensive listing is ignored.
    # Enchantment worth from worth.yml is added on top, so a sharpness sword costs more than the plain sword.
    # ENCHANTED_BOOK is the exception. That one price covers every enchant and level, including a book
    # with more than one enchant. Worth.yml is not added.
    # A line such as ENCHANTED_BOOK:SHARPNESS:3 overrides just that book.
    # Names are Bukkit materials. Quote a namespaced id, for example "minecraft:stick".
    UNLISTED: WORTH
    # FIXED-ITEMS:
    #   STICK: 1.0
    #   DIAMOND: 50.0
    #   ENCHANTED_BOOK: 23332
    #   ENCHANTED_BOOK:SHARPNESS:3: 5000

  # Main GUI title and inventory size
  TITLE: '&8Quick Buy'
  SIZE: 54

  # Item selection dialog configuration (Choose Item screen)
  CHOOSE-ITEM:
    # Mode for obtaining selectable items:
    # VANILLA: all items/blocks/armor/swords directly from vanilla Minecraft matching the server version (default)
    # CUSTOM: items configured in worth.yml
    MODE: VANILLA
    # Maximum number of items to display in the selection list (default: 2000)
    MAX-ITEMS: 2000
    # Extra materials hidden from Quick Buy's Choose Item screen. Does not affect /orders.
    # Wildcards such as *_SPAWN_EGG are allowed.
    # Command-block variants, infested blocks, and spawn eggs are always hidden even if omitted here.
    BLACKLIST:
      - BEDROCK
      - BARRIER
      - COMMAND_BLOCK
      - CHAIN_COMMAND_BLOCK
      - REPEATING_COMMAND_BLOCK
      - COMMAND_BLOCK_MINECART
      - STRUCTURE_BLOCK
      - STRUCTURE_VOID
      - JIGSAW
      - LIGHT
# ... section continues, see the file on disk for the full block
```

</details>

---

## Section: `YOUR-ITEMS`

Auction -> My Listings menu configuration Page 1 (free rank): 18 List slots + 27 Donut+ locks. Page 2: 45 Donut++ locks (all five content rows), Previous page on the left. Visual slots follow rank, not listing limit.

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `YOUR-ITEMS.TITLE` | `string` | Any text | `Auction -&gt; My Listings` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `YOUR-ITEMS.SIZE` | `integer` | Any integer | `54` | Chest size. Must be a multiple of 9 between 9 and 54. |
| `YOUR-ITEMS.UNLOCKED-SLOTS` | `integer` | Any integer | `18` | Unlocked slots. |
| `YOUR-ITEMS.DONUT-PLUS-SLOTS` | `integer` | Any integer | `45` | Donut plus slots. |
| `YOUR-ITEMS.PLUS-PAGE-SLOTS` | `integer` | Any integer | `45` | Plus page slots. |
| `YOUR-ITEMS.FILLER-MATERIAL` | `string` | Bukkit `Material` | `LIGHT_GRAY_STAINED_GLASS_PANE` | Material rendered on `X` slots when `YOUR-ITEMS.LAYOUT` is configured. |
| `YOUR-ITEMS.LAYOUT` | `list` | Up to 6 nine-character row strings | `[]` | Optional letter-grid layout. `I` or `.` marks listing slots, `X` marks filler, and control letters (`P`, `F`, `Q`, `A`, `S`, `T`, `N`, or each button's `SYMBOL`) place buttons. |

### `YOUR-ITEMS.SELL-NOW-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `YOUR-ITEMS.SELL-NOW-BUTTON.SLOT` | `integer` | Any integer | `0` | Inventory slot, `0` is the top-left cell. |
| `YOUR-ITEMS.SELL-NOW-BUTTON.MATERIAL` | `string` | Any text | `GRAY_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `YOUR-ITEMS.SELL-NOW-BUTTON.NAME` | `string` | Any text | `&fList` | Display name shown to players. |
| `YOUR-ITEMS.SELL-NOW-BUTTON.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>YOUR-ITEMS.SELL-NOW-BUTTON.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&o&7Put an item up for sale'
```

</details>

### `YOUR-ITEMS.EMPTY-SLOT`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `YOUR-ITEMS.EMPTY-SLOT.MATERIAL` | `string` | Any text | `GRAY_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `YOUR-ITEMS.EMPTY-SLOT.NAME` | `string` | Any text | `&fList` | Display name shown to players. |
| `YOUR-ITEMS.EMPTY-SLOT.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>YOUR-ITEMS.EMPTY-SLOT.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&o&7Put an item up for sale'
```

</details>

### `YOUR-ITEMS.LOCKED-SLOT`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `YOUR-ITEMS.LOCKED-SLOT.MATERIAL` | `string` | Any text | `RED_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `YOUR-ITEMS.LOCKED-SLOT.NAME` | `string` | Any text | `&cLocked` | Display name shown to players. |
| `YOUR-ITEMS.LOCKED-SLOT.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>YOUR-ITEMS.LOCKED-SLOT.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&fMore slots come with Donut&b+'
```

</details>

### `YOUR-ITEMS.LOCKED-PLUS-SLOT`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `YOUR-ITEMS.LOCKED-PLUS-SLOT.MATERIAL` | `string` | Any text | `RED_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `YOUR-ITEMS.LOCKED-PLUS-SLOT.NAME` | `string` | Any text | `&cLocked` | Display name shown to players. |
| `YOUR-ITEMS.LOCKED-PLUS-SLOT.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>YOUR-ITEMS.LOCKED-PLUS-SLOT.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&fEven more slots come with Donut&b++'
```

</details>

### `YOUR-ITEMS.ACTIVE-ITEM`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `YOUR-ITEMS.ACTIVE-ITEM.PRICE-FORMAT` | `string` | Any text | `&7Price: &a${price}` | Price format. |
| `YOUR-ITEMS.ACTIVE-ITEM.EXPIRES-FORMAT` | `string` | Any text | `&7Expires in: &e{time}` | Expires format. |
| `YOUR-ITEMS.ACTIVE-ITEM.CANCEL-LORE` | `string` | Any text | `&cTake it off the market` | Cancel lore. |

### `YOUR-ITEMS.BUTTONS`

#### Entry schema (7 entries)

Each entry under `YOUR-ITEMS.BUTTONS` is keyed by a name you choose, and every entry accepts the same options:

#### Shipped entries

| Entry key | `NAME` | `MATERIAL` | `SLOT` |
| :--- | :--- | :--- | :--- |
| `PREV` | `&fPrevious page` | `ARROW` | `45` |
| `FILTER` | `&fFilter` | `HOPPER` | `47` |
| `QUICK-BUY` | `&fQuick Buy` | `ENDER_CHEST` | `48` |
| `AUCTION` | `&fAuction` | `ANVIL` | `49` |
| `SEARCH` | `&fSearch` | `SPYGLASS` | `50` |
| `TRANSACTIONS` | `&fTransactions` | `WRITABLE_BOOK` | `51` |
| `NEXT` | `&fNext page` | `ARROW` | `53` |

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `NAME` | `string` | Any text | Required | Display name shown to players. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `ACTIVE-QUERY-LORE` | `list` | A list of values | Optional (1/7) | The active query lore list. |
| `OPTIONS` | `section` | — | Optional (1/7) | The names of the options below the lore |
| `SYMBOL` | `string` | Single character | Optional | Custom letter used for this button when `YOUR-ITEMS.LAYOUT` is configured. |
| `COMMAND` | `string` | Command string | Optional | Runs a command instead of the built-in action when clicked. Supports `[player]` (default), `[console]`, `{player}`, and `%player%`. |

##### `YOUR-ITEMS.BUTTONS.<entry>.OPTIONS`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `DEFAULT` | `string` | Any text | Required | Default. |
| `HIGHEST_PRICE` | `string` | Any text | Required | Highest price. |
| `LOWEST_PRICE` | `string` | Any text | Required | Lowest price. |
| `RECENTLY_LISTED` | `string` | Any text | Required | Recently listed. |

<details>
<summary>Default <code>YOUR-ITEMS</code> block as shipped</summary>

```yaml
# Auction -> My Listings menu configuration
# Page 1 (free rank): 18 List slots + 27 Donut+ locks. Page 2: 45 Donut++ locks
# (all five content rows), Previous page on the left. Visual slots follow rank, not listing limit.
YOUR-ITEMS:
  TITLE: 'Auction -> My Listings'
  SIZE: 54
  UNLOCKED-SLOTS: 18
  DONUT-PLUS-SLOTS: 45
  PLUS-PAGE-SLOTS: 45
  SELL-NOW-BUTTON:
    SLOT: 0
    MATERIAL: GRAY_STAINED_GLASS_PANE
    NAME: '&fList'
    LORE:
    - '&o&7Put an item up for sale'
  EMPTY-SLOT:
    MATERIAL: GRAY_STAINED_GLASS_PANE
    NAME: '&fList'
    LORE:
    - '&o&7Put an item up for sale'
  LOCKED-SLOT:
    MATERIAL: RED_STAINED_GLASS_PANE
    NAME: '&cLocked'
    LORE:
    - '&fMore slots come with Donut&b+'
  LOCKED-PLUS-SLOT:
    MATERIAL: RED_STAINED_GLASS_PANE
    NAME: '&cLocked'
    LORE:
    - '&fEven more slots come with Donut&b++'
  ACTIVE-ITEM:
    PRICE-FORMAT: '&7Price: &a${price}'
    EXPIRES-FORMAT: '&7Expires in: &e{time}'
    CANCEL-LORE: '&cTake it off the market'
  BUTTONS:
    PREV:
      SLOT: 45
      MATERIAL: ARROW
      NAME: '&fPrevious page'
      LORE:
      - '&o&7One page back'
    FILTER:
      SLOT: 47
      MATERIAL: HOPPER
      NAME: '&fFilter'
      LORE:
      - '&o&7Next option'
      # The names of the options below the lore
# ... section continues, see the file on disk for the full block
```

</details>

---

## Section: `INSERT-ITEM`

Put an item up for sale (5-slot hopper menu) configuration

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `INSERT-ITEM.TITLE` | `string` | Any text | `Put an item up for sale` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `INSERT-ITEM.ESTIMATED-PRICE-FORMAT` | `string` | Any text | `&a$ &f{price}` | Estimated price format. |

### `INSERT-ITEM.DECLINE-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `INSERT-ITEM.DECLINE-BUTTON.SLOT` | `integer` | Any integer | `0` | Inventory slot, `0` is the top-left cell. |
| `INSERT-ITEM.DECLINE-BUTTON.MATERIAL` | `string` | Any text | `RED_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `INSERT-ITEM.DECLINE-BUTTON.NAME` | `string` | Any text | `&cCancel` | Display name shown to players. |
| `INSERT-ITEM.DECLINE-BUTTON.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>INSERT-ITEM.DECLINE-BUTTON.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&7Click to cancel and return'
```

</details>

### `INSERT-ITEM.ACCEPT-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `INSERT-ITEM.ACCEPT-BUTTON.SLOT` | `integer` | Any integer | `4` | Inventory slot, `0` is the top-left cell. |
| `INSERT-ITEM.ACCEPT-BUTTON.MATERIAL` | `string` | Any text | `LIME_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `INSERT-ITEM.ACCEPT-BUTTON.NAME` | `string` | Any text | `&fConfirm` | Display name shown to players. |
| `INSERT-ITEM.ACCEPT-BUTTON.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>INSERT-ITEM.ACCEPT-BUTTON.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&o&7Yes, go ahead'
```

</details>

<details>
<summary>Default <code>INSERT-ITEM</code> block as shipped</summary>

```yaml
# Put an item up for sale (5-slot hopper menu) configuration
INSERT-ITEM:
  TITLE: 'Put an item up for sale'
  DECLINE-BUTTON:
    SLOT: 0
    MATERIAL: RED_STAINED_GLASS_PANE
    NAME: '&cCancel'
    LORE:
    - '&7Click to cancel and return'
  ACCEPT-BUTTON:
    SLOT: 4
    MATERIAL: LIME_STAINED_GLASS_PANE
    NAME: '&fConfirm'
    LORE:
    - '&o&7Yes, go ahead'
  ESTIMATED-PRICE-FORMAT: '&a$ &f{price}'
```

</details>

---

## Section: `CONFIRM-LISTING`

Confirm Listing (27-slot chest menu) configuration

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CONFIRM-LISTING.TITLE` | `string` | Any text | `Confirm Listing` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `CONFIRM-LISTING.SIZE` | `integer` | Any integer | `27` | Chest size. Must be a multiple of 9 between 9 and 54. |

### `CONFIRM-LISTING.DECLINE-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CONFIRM-LISTING.DECLINE-BUTTON.SLOT` | `integer` | Any integer | `11` | Inventory slot, `0` is the top-left cell. |
| `CONFIRM-LISTING.DECLINE-BUTTON.MATERIAL` | `string` | Any text | `RED_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `CONFIRM-LISTING.DECLINE-BUTTON.NAME` | `string` | Any text | `&cCancel` | Display name shown to players. |
| `CONFIRM-LISTING.DECLINE-BUTTON.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>CONFIRM-LISTING.DECLINE-BUTTON.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&o&7Click to cancel the sale'
```

</details>

### `CONFIRM-LISTING.ACCEPT-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CONFIRM-LISTING.ACCEPT-BUTTON.SLOT` | `integer` | Any integer | `15` | Inventory slot, `0` is the top-left cell. |
| `CONFIRM-LISTING.ACCEPT-BUTTON.MATERIAL` | `string` | Any text | `LIME_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `CONFIRM-LISTING.ACCEPT-BUTTON.NAME` | `string` | Any text | `&fConfirm` | Display name shown to players. |
| `CONFIRM-LISTING.ACCEPT-BUTTON.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>CONFIRM-LISTING.ACCEPT-BUTTON.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&o&7Click to sell'
```

</details>

### `CONFIRM-LISTING.PREVIEW-ITEM`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CONFIRM-LISTING.PREVIEW-ITEM.SLOT` | `integer` | Any integer | `13` | Inventory slot, `0` is the top-left cell. |
| `CONFIRM-LISTING.PREVIEW-ITEM.NOTICE-LINE-1` | `string` | Any text | `&fPlayers can buy this` | Notice line 1. |
| `CONFIRM-LISTING.PREVIEW-ITEM.NOTICE-LINE-2` | `string` | Any text | `&ffrom you for &#00FC00$ &#00FC00{price}` | Notice line 2. |
| `CONFIRM-LISTING.PREVIEW-ITEM.PAYOUT-LINE` | `string` | Any text | `&7You get &#00FC00$ &#00FC00{payout}` | Only shown when TAX_PERCENT in auction-house.yml is above 0 |

<details>
<summary>Default <code>CONFIRM-LISTING</code> block as shipped</summary>

```yaml
# Confirm Listing (27-slot chest menu) configuration
CONFIRM-LISTING:
  TITLE: 'Confirm Listing'
  SIZE: 27
  DECLINE-BUTTON:
    SLOT: 11
    MATERIAL: RED_STAINED_GLASS_PANE
    NAME: '&cCancel'
    LORE:
    - '&o&7Click to cancel the sale'
  ACCEPT-BUTTON:
    SLOT: 15
    MATERIAL: LIME_STAINED_GLASS_PANE
    NAME: '&fConfirm'
    LORE:
    - '&o&7Click to sell'
  PREVIEW-ITEM:
    SLOT: 13
    NOTICE-LINE-1: '&fPlayers can buy this'
    NOTICE-LINE-2: '&ffrom you for &#00FC00$ &#00FC00{price}'
    # Only shown when TAX_PERCENT in auction-house.yml is above 0
    PAYOUT-LINE: '&7You get &#00FC00$ &#00FC00{payout}'
```

</details>

---

## Section: `TRANSACTIONS`

Transactions log (54-slot chest menu) configuration

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `TRANSACTIONS.TITLE` | `string` | Any text | `Transactions (Page {page})` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `TRANSACTIONS.SIZE` | `integer` | Any integer | `54` | Chest size. Must be a multiple of 9 between 9 and 54. |

### `TRANSACTIONS.END-OF-LIST`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `TRANSACTIONS.END-OF-LIST.MATERIAL` | `string` | Any text | `PAPER` | Bukkit `Material` name for the icon. |
| `TRANSACTIONS.END-OF-LIST.NAME` | `string` | Any text | `&cYou've reached the end` | Display name shown to players. |
| `TRANSACTIONS.END-OF-LIST.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>TRANSACTIONS.END-OF-LIST.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&fTransactions only last 90d'
```

</details>

### `TRANSACTIONS.BUTTONS`

#### Entry schema (6 entries)

Each entry under `TRANSACTIONS.BUTTONS` is keyed by a name you choose, and every entry accepts the same options:

#### Shipped entries

| Entry key | `NAME` | `MATERIAL` | `SLOT` |
| :--- | :--- | :--- | :--- |
| `STATS` | `&fStats` | `BOOK` | `48` |
| `REFRESH` | `&fTransactions` | `WRITABLE_BOOK` | `49` |
| `SEARCH` | `&fSearch` | `OAK_SIGN` | `50` |
| `PREV-PAGE` | `&fPrevious Page` | `ARROW` | `45` |
| `NEXT-PAGE` | `&fNext Page` | `ARROW` | `53` |
| `BACK` | `&fBack` | `ARROW` | `-1` |

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `NAME` | `string` | Any text | Required | Display name shown to players. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `LORE` | `list` | A list of values | Optional (5/6) | Tooltip lines under the item name. |
| `ACTIVE-QUERY-LORE` | `list` | A list of values | Optional (1/6) | The active query lore list. |
| `LORE-MADE` | `string` | Any text | Optional (1/6) | Lore made. |
| `LORE-SPENT` | `string` | Any text | Optional (1/6) | Lore spent. |

<details>
<summary>Default <code>TRANSACTIONS</code> block as shipped</summary>

```yaml
# Transactions log (54-slot chest menu) configuration
TRANSACTIONS:
  TITLE: 'Transactions (Page {page})'
  SIZE: 54
  END-OF-LIST:
    MATERIAL: PAPER
    NAME: '&cYou''ve reached the end'
    LORE:
    - '&fTransactions only last 90d'
  BUTTONS:
    STATS:
      SLOT: 48
      MATERIAL: BOOK
      NAME: '&fStats'
      LORE-SPENT: '&fTotal Spent: &a${spent}'
      LORE-MADE: '&fTotal Made: &a${made}'
    REFRESH:
      SLOT: 49
      MATERIAL: WRITABLE_BOOK
      NAME: '&fTransactions'
      LORE:
      - '&o&7Load the list again'
    SEARCH:
      SLOT: 50
      MATERIAL: OAK_SIGN
      NAME: '&fSearch'
      LORE:
      - '&o&7Start a search'
      ACTIVE-QUERY-LORE:
      - '&7Current: &e{query}'
      - '&8Right-click to clear'
    PREV-PAGE:
      SLOT: 45
      MATERIAL: ARROW
      NAME: '&fPrevious Page'
      LORE:
      - '&7Page {page}'
    NEXT-PAGE:
      SLOT: 53
      MATERIAL: ARROW
      NAME: '&fNext Page'
      LORE:
      - '&7Page {page}'
    BACK:
      SLOT: -1
      MATERIAL: ARROW
      NAME: '&fBack'
      LORE:
# ... section continues, see the file on disk for the full block
```

</details>

---

Defaults above match the file shipped in the jar.
