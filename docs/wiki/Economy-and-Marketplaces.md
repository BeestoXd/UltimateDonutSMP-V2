# Economy & Marketplaces

Two currencies: **money** (sell / shop / AH / orders) and **shards** (shard shop only).
Balances live in the database, not a YAML file.

| File | Use it for |
| :--- | :--- |
| [worth.yml](Config-worth.yml) | What items sell for |
| [shop.yml](Config-shop.yml) | Quick Buy + shard shop |
| [auction-house.yml](Config-auction-house.yml) | `/ah` rules |
| [orders.yml](Config-orders.yml) | Buy-order board |
| [filter.yml](Config-filter.yml) | Browse categories (not chat) |
| [config.yml](Config-config.yml) | Starting money, shard zones |

---

## The two currencies

### Money and Vault

Money balances live in the plugin's own database. During startup the plugin registers
`VaultEconomyHook` as a Vault `Economy` provider at `ServicePriority.Highest`, so once Vault is
installed every other plugin that asks Vault for a balance is reading and writing this plugin's money.
The provider reports two fractional digits, formats amounts through the plugin's own currency
formatter, and declares no bank support.

Only money is published through Vault. Shards are internal: no Vault service exposes them, so an
external plugin cannot read or change a shard balance. If you need shard values elsewhere, use the
PlaceholderAPI expansions described in [Placeholders & Integrations](Placeholders-and-Integrations).

| Command | Purpose |
| :--- | :--- |
| `/balance [player]` (`/bal`, `/money`) | Check a money balance |
| `/pay <player> <amount>` | Transfer money to another player. Without a name it lists the players you can pay |
| `/addmoney <player> <amount>` | Add money (`ultimatedonutsmp2.admin.addmoney`) |
| `/removemoney <player> <amount>` | Remove money (`ultimatedonutsmp2.admin.removemoney`) |
| `/setmoney <player> <amount>` | Set a balance outright (`ultimatedonutsmp2.admin.setmoney`) |
| `/logs` | Browse a player's logged shop, auction and admin activity (`ultimatedonutsmp2.admin.logs`) |
| `/leaderboard [type]` (`/baltop`, `/top`) | Open the leaderboard menus, including balance |

New accounts start on `SETTINGS.STARTING-BALANCE` in `config.yml`.

`SETTINGS.PAYMENT-TAX-PERCENT` is a tax on `/pay` that the sender pays on top. With 2, `/pay Steve 100`
costs $102 and Steve gets $100. The confirm screen shows the tax. New servers
start with 2, and a server from before the setting existed with 0. The money is gone, nobody receives it.

### Shards

Shards are configured under `SHARDS` in `config.yml` and have four sources:

- **Shard zones.** Each entry under `SHARDS.CUBOIDS.REGIONS.<region>` binds a cuboid (or a radius
  around a point) that pays `AMOUNT` shards every `INTERVAL` seconds while a player stands in it. The
  bundled `spawn` region ships with `ENABLED: false`, so nothing pays out until you configure one. Each
  region has its own AFK handling (`AFK-TIME`, `TELEPORT-ON-AFK`), a movement requirement
  (`MIN-MOVEMENT-BLOCKS` within `RECENT-MOVEMENT-WINDOW`) and a `SKIPPED-WORLDS` list. The
  `SHARDS.INTERVAL-MINUTES`/`AMOUNT`/`COUNTDOWN-MESSAGE` keys above the regions are only a fallback for installs with no
  region defined at all.
- **Shards Everywhere.** `SHARDS.SERVER-WIDE` pays shards anywhere on the server. On a new server that is
  1 shard every 10 minutes for everybody online, also while they are AFK. `SKIP-AFK-PLAYERS`,
  `RECENT-MOVEMENT-WINDOW` and `SKIPPED-WORLDS` narrow it down. To make it a rank perk, set
  `REQUIRED-PERMISSION` to `ultimatedonutsmp2.shards.everywhere`.
- **Player kills.** `SETTINGS.KILL-SHARD-REWARD` pays on a kill. It is 0 on a new server, which also
  means that nothing is said about shards after a kill. With a reward,
  `SETTINGS.KILL-SHARD-COOLDOWN-SECONDS` blocks repeat rewards against the same victim so two
  players cannot trade kills for shards.
- **Crates.** A crate reward with a `SHARDS` grant type pays directly into the balance. See
  [Crates & Spawners](Crates-and-Spawners).

`SHARDS.BOOSTER-INCOME-MULTIPLIER` multiplies zone and Everywhere payouts while a booster is running, and
`BOOSTER-APPLIES-TO-KILLS` decides whether kill rewards are boosted too.

| Command | Purpose |
| :--- | :--- |
| `/shards [player]` | Check a shard balance |
| `/shards everywhere <status\|debug> [player]` | Inspect Shards Everywhere eligibility (`ultimatedonutsmp2.admin.shards`) |
| `/shardpay <player> <amount>` | Transfer shards to another player |
| `/addshards`, `/removeshards`, `/setshards` | Administrative shard adjustments (`ultimatedonutsmp2.admin.shards`) |

Admin messages for `/addshards`, `/removeshards`, and `/setshards` are configured under `MESSAGES.BALANCE.ADMIN` in the language files (`ADD-SHARDS-SUCCESS`, `ADD-SHARDS-RECEIVED`, `REMOVE-SHARDS-SUCCESS`, `REMOVE-SHARDS-RECEIVED`, `SET-SHARDS-SUCCESS`, `SET-SHARDS-RECEIVED`, and `TARGET-NOT-ENOUGH-SHARDS`).

`/shardpay` is disabled by default through `COMMAND-TOGGLES.SHARDPAY: false` in `config.yml`; enable it if
you want players trading shards between themselves.

---

## Shops

### Bedrock and Geyser

Everything on this page works on Bedrock. Pinning an item in `/shop`, orders, searches and prices are Bedrock
forms when Floodgate is on the server. Without it they are chests and questions in chat. See
[Bedrock players](Bedrock-Players).

### `/shop` — Quick Buy

`/shop` opens the DonutSMP-style Quick Buy grid, configured under `QUICK-BUY` in `shop.yml`. Players
pin items into the grid themselves rather than browsing a fixed catalogue: an empty slot opens the
Choose Item screen, which by default lists every material the server version has
(`QUICK-BUY.CHOOSE-ITEM.MODE: VANILLA`, capped by `MAX-ITEMS` and narrowed by `BLACKLIST`). That
blacklist is Quick Buy only, so an entry there does not disappear from `/orders`. Setting `MODE` to
`CUSTOM` restricts the picker to items priced in `worth.yml`.

Bedrock clients freeze on that screen, because Geyser has to turn one dialog button per material
into a single form. Floodgate players get a paged list with a search box instead, 20 items a page,
under `QUICK-BUY.BEDROCK` in `shop.yml`. Submitting that search stays on the form. If Floodgate is
not installed the same slot opens the chest catalogue (45 items a page). Picking a sword, a tool,
armor, or a book there opens another chest: each enchant is one click, the level goes up, and the
click past the max clears it. Skip pins the plain item. Confirm goes on to the amount. Floodgate
players get Choose Enchantments on the form, and tapping an enchant there cycles the level the same
way. Search is a form as well. Without Floodgate, Search from that chest and on the Quick Buy grid
asks in chat instead of opening a sign or a Java dialog.

Most quick buy prices are still not typed into `shop.yml`. `QUICK-BUY.PRICING` decides where each
one comes from.

A material under `QUICK-BUY.PRICING.FIXED-ITEMS` sells at that price per item, even when the auction
house has none. Enchantment worth from `worth.yml` is added on top, so a plain stick stays at the
price you wrote and a sharpness sword costs more than the plain sword. With `USE-AUCTION-HOUSE` on,
a matching listing cheaper than that total sets the unit price instead. A more expensive listing is
ignored. Quick Buy still does not purchase the listing. The seller keeps it.

#### How to add enchants to fixed items

A normal `FIXED-ITEMS` key is one Bukkit material (`STICK`, `DIAMOND_SWORD`, or a quoted namespaced
id such as `"minecraft:stick"`). Enchant levels on a sword or tool are not their own keys. The
material price is the plain item, and `worth.yml` adds the enchant on top.

`ENCHANTED_BOOK` is the exception. One price covers every enchant and every level, including a book
with two enchants. `worth.yml` is not added.

```yaml
QUICK-BUY:
  PRICING:
    FIXED-ITEMS:
      ENCHANTED_BOOK: 23332
```

Sharpness, Protection, or both on one book cost 23332 each. A line that names one enchant and level
overrides just that book, written the same way `worth.yml` does (`ENCHANTED_BOOK:SHARPNESS:3: 5000`).
Anything that line does not match stays on the plain `ENCHANTED_BOOK` price.
`minecraft:enchanted_book:sharpness:3` is the same specific entry. A cheaper auction listing still
replaces the price. If the number is below what that player would earn selling the book, Quick Buy
charges the sell payout instead.

When a player pins an enchantable item in `/shop`, the Choose Item flow can open **Choose
Enchantments** (the same picker layout as buying an item with enchants). Which enchant levels appear
there comes from [enchantments.yml](Config-enchantments.yml). The pin stores the material, stack
size, and the enchant map the player confirmed.

Quick Buy then prices that pin like this:

| Piece | Where it is set | What it does |
| :--- | :--- | :--- |
| Base unit price | `FIXED-ITEMS.<MATERIAL>` in [shop.yml](Config-shop.yml) | Always charged for that material when the key exists and the value is greater than zero. |
| Per-enchant surcharge | [worth.yml](Config-worth.yml) under `PRICES.BOOK` | Each enchant on a sword or tool adds the worth of `ENCHANTED_BOOK:<ENCHANT>:<LEVEL>` (for example `ENCHANTED_BOOK:SHARPNESS:5`). Plain items add nothing here. An enchanted book with its own `FIXED-ITEMS` key does not get this surcharge. |
| Auction House cap | `QUICK-BUY.PRICING.USE-AUCTION-HOUSE` | With `true`, a listing of the **same material with at least the pinned enchant levels** that is cheaper than `base + surcharges` sets the unit price instead. A more expensive listing is ignored. Quick Buy still does not buy the listing. |

**Unit price** for a sword or tool = base (from `FIXED-ITEMS`) + sum of enchant surcharges (from `worth.yml`).
A plain `ENCHANTED_BOOK` price is the whole unit price for every enchanted book. An
`ENCHANTED_BOOK:<ENCHANT>:<LEVEL>` key overrides just that book. The slot lore and purchase total
multiply that unit price by the pinned amount.

Example: `DIAMOND_SWORD: 100.0` under `FIXED-ITEMS`, and `ENCHANTED_BOOK:SHARPNESS:5` is `443.0` in
`worth.yml`. A pin of one sword with Sharpness V costs **543** per purchase click. A plain sword with
no enchants stays at **100**.

To change how much enchants cost on a fixed sword or tool, edit the matching `ENCHANTED_BOOK:…` lines in
`worth.yml`. To charge one price for every enchanted book, set `ENCHANTED_BOOK` under `FIXED-ITEMS` in
`shop.yml`. `/shop reload` picks up changes in `shop.yml`, `/worth reload` the ones in `worth.yml`.

Paste this under `QUICK-BUY.PRICING` in `shop.yml` (uncomment and adjust numbers):

```yaml
    FIXED-ITEMS:
      STICK: 1.0
      DIAMOND_SWORD: 100.0
      ENCHANTED_BOOK: 23332
```

Enchanted books use **stored** enchantments for matching, pricing, and delivery — the same rules as
the Auction House when a listing must match required enchants.

Everything left off that list follows this order, unless `QUICK-BUY.PRICING.UNLISTED` is
`AUCTION-ONLY`. The default is `WORTH`.

1. With `USE-AUCTION-HOUSE: true`, the lowest active Auction House listing that matches the pinned
   item and is priced at or above `worth.yml` sets the price of one item. Quick Buy does not
   purchase that listing. The seller keeps it.
2. If no listing matches, the `worth.yml` price is used, multiplied by `WORTH-MULTIPLIER`, and never
   sold below worth. The quote is also raised to at least what that player would earn selling one of
   the item right now (base worth times their sell-category multiplier), so buying and reselling
   cannot print money.
3. If the item has no `worth.yml` entry either and `AUTO-BALANCE-MISSING` is on, a price is derived
   automatically and multiplied by `AUTO-BALANCE-MULTIPLIER`.

`AUCTION-ONLY` skips steps 2 and 3. An item missing from `FIXED-ITEMS` stays out of stock until a
matching listing exists, and a listing below worth is still ignored.

Each of those is a price for one item. The slot multiplies it by the amount the player pinned, and
that total is what the lore shows and what the click withdraws. A pin of 64 costs 64 times a pin of
1 of the same item. If a slot has no price from any of those, it shows as out of stock instead
of selling at zero.

`SHOP-GUI` holds the shared item lore (`SHOP-GUI.ITEM.LORE`, with `{shop_price}` and `{auction_line}`
placeholders), the favourites toggle, and `SHOP-GUI.WEB-SERVER`, which controls the embedded sell
analytics HTTP server. `/shop reload` reloads `shop.yml`, `menus.yml` and `sounds.yml` and requires
`ultimatedonutsmp2.admin.shop`.

`/shop legacy` opens the shop with fixed prices, sorted by category: End, Nether, Gear, Food and the shard
shop. Its pages and prices are under `CATEGORIES` and the sections named there in `shop.yml`. With
`QUICK-BUY.ENABLED: false`, `/shop` itself opens this menu.

### `/shardshop` — the premium shop

`/shardshop` is a separate menu with its own layout under `SHARD-STORE` in `shop.yml`, and everything
in it is paid for in shards (`CURRENCY: SHARD`). Each entry sets its own `SLOT`, `UNIT-PRICE`,
`MATERIAL`, `ENCHANTMENTS`, `DISPLAY-NAME` and `LORE`, and quantity limits through `MIN-QUANTITY`,
`MAX-QUANTITY`, `DEFAULT-QUANTITY` and `HIDE-QUANTITY-BUTTONS`. An entry can hand out an ordinary item
(`HAND-OVER-ITEM`), run a console command (`COMMAND`), or grant a timed amethyst tool through
`AMETHYST-TOOL` and `AMETHYST-DURATION` — the bundled shard sword, pickaxe, axes and potion use the last
of those, which is why their lore mentions a self-destruct timer.

A player who picks an item without having enough shards for it gets a page with the packs of shards that your
store sells, and so does a click on the amethyst shard at the bottom. The packs are in `SHARDS-SCREEN` of
[dialog.yml](Config-dialog.yml), and the button below them leads to the address in `SOCIAL.STORE` of the
language files. Without that address, on Spigot, for Bedrock players and with `SCREENS.SHARDS: false` there is
no such page, and the item opens its checkout as usual. An update leaves `SCREENS.SHARDS` off.

#### Adding spawners to the Shard Shop

A button in `/shardshop` is only a menu icon. Putting `MATERIAL: SPAWNER` on it hands the player a
vanilla spawner block, which this plugin does not track, stack or fill with drops. A managed spawner
has to be created by the spawner system. The shop does that when `COMMAND` is exactly this shape:

```text
spawner give {player} <type> {amount}
```

`{username}` works in place of `{player}`. A leading `/` is accepted. `<type>` is the key under
`TYPES` in [spawners.yml](Config-spawners.yml), in any case. `{amount}` is the quantity the player
just bought, so it has to stay as the placeholder.

These have to be true at the same time, or the purchase refunds the shards and the console logs
`failed to deliver shop reward`:

| Piece | Where | What to set |
| :--- | :--- | :--- |
| Spawner system on | [spawners.yml](Config-spawners.yml) `SETTINGS.ENABLED` | `true` (the default). `FEATURES.SPAWNERS` in `config.yml` is on when that key is absent. |
| A real type | `TYPES` in `spawners.yml` | The section key, not `ENTITY_TYPE`. `PIGLIN` is the key; its entity is `ZOMBIFIED_PIGLIN`. |
| A shop entry | Directly under `SHARD-STORE` in [shop.yml](Config-shop.yml) | Its own key, for example `PIG-SPAWNER-ITEM`. An entry with no `MATERIAL` is ignored. `ENABLED: false` hides one. |
| The command | `COMMAND` | The five-word line above. Anything else is dispatched as a normal console command. |
| No vanilla item | `HAND-OVER-ITEM: false` | A matching command already gives the managed spawner and skips the icon. `HAND-OVER-ITEM: true` with any other command also gives a plain spawner block. |
| A shard price | `UNIT-PRICE` | Cost of one spawner. The menu `CURRENCY: SHARD` already applies, so the entry can omit `CURRENCY`. |
| A free slot | `SLOT` | Shipped items occupy `0`–`4` and `9`–`22`, or `0`–`20` in a `shop.yml` from before January 2027. Balance is `49`, Ranks is `50`, and those two are drawn on top of an item you put there. Open slots in the 54-slot chest are `5`–`8`, `23`–`48` and `51`–`53`. |
| How many per click | `MIN-QUANTITY`, `MAX-QUANTITY`, `DEFAULT-QUANTITY` | `{amount}` follows this. `HIDE-QUANTITY-BUTTONS: false` shows the amount buttons. |
| Button text | `DISPLAY-NAME`, `LORE` | Menu text only. The item in the inventory uses `DISPLAY_NAME` from `spawners.yml`. Write the shard price into the lore; the menu does not add it. |

The item the player receives is a spawner named from that type (`&ePig Spawner` and the rest) with
the line `Place to create or stack this spawner.` Placing it creates or stacks a managed spawner.

Quick Buy will not sell these. `QUICK-BUY.CHOOSE-ITEM.BLACKLIST` includes `SPAWNER`, and that menu
prices vanilla items from the Auction House and `worth.yml`.

Shipped types, in menu order:

| `TYPES` key | `DISPLAY_NAME` |
| :--- | :--- |
| `PIG` | `&ePig Spawner` |
| `COW` | `&eCow Spawner` |
| `ZOMBIE` | `&eZombie Spawner` |
| `SPIDER` | `&eSpider Spawner` |
| `SKELETON` | `&eSkeleton Spawner` |
| `CREEPER` | `&eCreeper Spawner` |
| `PIGLIN` | `&ePiglin Spawner` |
| `BLAZE` | `&eBlaze Spawner` |
| `IRON_GOLEM` | `&eIron Golem Spawner` |

Paste the block below inside `SHARD-STORE`, at the same indent as `WEAPON-BOW`. The prices are
examples; change `UNIT-PRICE` and the matching lore line, then save.

```yaml
  PIG-SPAWNER-ITEM:
    MATERIAL: SPAWNER
    DISPLAY-NAME: "&ePig Spawner"
    SLOT: 27
    UNIT-PRICE: 300
    LORE:
      - "<shard> &#B34BFF&l300"
    COMMAND: "spawner give {player} pig {amount}"
    HAND-OVER-ITEM: false
    MIN-QUANTITY: 1
    MAX-QUANTITY: 64
    DEFAULT-QUANTITY: 1
    HIDE-QUANTITY-BUTTONS: false

  COW-SPAWNER-ITEM:
    MATERIAL: SPAWNER
    DISPLAY-NAME: "&eCow Spawner"
    SLOT: 28
    UNIT-PRICE: 380
    LORE:
      - "<shard> &#B34BFF&l380"
    COMMAND: "spawner give {player} cow {amount}"
    HAND-OVER-ITEM: false
    MIN-QUANTITY: 1
    MAX-QUANTITY: 64
    DEFAULT-QUANTITY: 1
    HIDE-QUANTITY-BUTTONS: false

  ZOMBIE-SPAWNER-ITEM:
    MATERIAL: SPAWNER
    DISPLAY-NAME: "&eZombie Spawner"
    SLOT: 29
    UNIT-PRICE: 440
    LORE:
      - "<shard> &#B34BFF&l440"
    COMMAND: "spawner give {player} zombie {amount}"
    HAND-OVER-ITEM: false
    MIN-QUANTITY: 1
    MAX-QUANTITY: 64
    DEFAULT-QUANTITY: 1
    HIDE-QUANTITY-BUTTONS: false

  SPIDER-SPAWNER-ITEM:
    MATERIAL: SPAWNER
    DISPLAY-NAME: "&eSpider Spawner"
    SLOT: 30
    UNIT-PRICE: 520
    LORE:
      - "<shard> &#B34BFF&l520"
    COMMAND: "spawner give {player} spider {amount}"
    HAND-OVER-ITEM: false
    MIN-QUANTITY: 1
    MAX-QUANTITY: 64
    DEFAULT-QUANTITY: 1
    HIDE-QUANTITY-BUTTONS: false

  SKELETON-SPAWNER-ITEM:
    MATERIAL: SPAWNER
    DISPLAY-NAME: "&eSkeleton Spawner"
    SLOT: 31
    UNIT-PRICE: 560
    LORE:
      - "<shard> &#B34BFF&l560"
    COMMAND: "spawner give {player} skeleton {amount}"
    HAND-OVER-ITEM: false
    MIN-QUANTITY: 1
    MAX-QUANTITY: 64
    DEFAULT-QUANTITY: 1
    HIDE-QUANTITY-BUTTONS: false

  CREEPER-SPAWNER-ITEM:
    MATERIAL: SPAWNER
    DISPLAY-NAME: "&eCreeper Spawner"
    SLOT: 32
    UNIT-PRICE: 900
    LORE:
      - "<shard> &#B34BFF&l900"
    COMMAND: "spawner give {player} creeper {amount}"
    HAND-OVER-ITEM: false
    MIN-QUANTITY: 1
    MAX-QUANTITY: 64
    DEFAULT-QUANTITY: 1
    HIDE-QUANTITY-BUTTONS: false

  PIGLIN-SPAWNER-ITEM:
    MATERIAL: SPAWNER
    DISPLAY-NAME: "&ePiglin Spawner"
    SLOT: 33
    UNIT-PRICE: 820
    LORE:
      - "<shard> &#B34BFF&l820"
    COMMAND: "spawner give {player} piglin {amount}"
    HAND-OVER-ITEM: false
    MIN-QUANTITY: 1
    MAX-QUANTITY: 64
    DEFAULT-QUANTITY: 1
    HIDE-QUANTITY-BUTTONS: false

  BLAZE-SPAWNER-ITEM:
    MATERIAL: SPAWNER
    DISPLAY-NAME: "&eBlaze Spawner"
    SLOT: 34
    UNIT-PRICE: 1250
    LORE:
      - "<shard> &#B34BFF&l1,250"
    COMMAND: "spawner give {player} blaze {amount}"
    HAND-OVER-ITEM: false
    MIN-QUANTITY: 1
    MAX-QUANTITY: 64
    DEFAULT-QUANTITY: 1
    HIDE-QUANTITY-BUTTONS: false

  IRON-GOLEM-SPAWNER-ITEM:
    MATERIAL: SPAWNER
    DISPLAY-NAME: "&eIron Golem Spawner"
    SLOT: 35
    UNIT-PRICE: 2200
    LORE:
      - "<shard> &#B34BFF&l2,200"
    COMMAND: "spawner give {player} iron_golem {amount}"
    HAND-OVER-ITEM: false
    MIN-QUANTITY: 1
    MAX-QUANTITY: 64
    DEFAULT-QUANTITY: 1
    HIDE-QUANTITY-BUTTONS: false
```

A type you added yourself uses the same entry. Create the `TYPES` section in `spawners.yml`, run
`/spawner reload`, then point `COMMAND` at that key, for example
`spawner give {player} my_type {amount}`.

`/shop reload` (`ultimatedonutsmp2.admin.shop`) reloads `shop.yml`. `/spawner reload`
(`ultimatedonutsmp2.admin.spawner`) reloads `spawners.yml`. Entries you add under `SHARD-STORE` stay
on disk across plugin updates: config merging leaves that section alone.

---

## Selling and prices

Sell prices come from [worth.yml](Config-worth.yml), never from `shop.yml`. Prices are grouped by
category under `PRICES.<CATEGORY>.<MATERIAL>`. An item without a price, or one listed in
`UNSELLABLE-ITEMS`, can't be sold.

| Command | Purpose |
| :--- | :--- |
| `/sell` | Open the sell container. Defaults to `confirm` mode (`SELL-CHEST-MENU.MODE` in `menus.yml`), where the button sells what is in it and closing hands everything back (or sells it with `SELL-CHEST-MENU.SELL-ON-CLOSE: true`). Set `MODE: auto` to hide the button and sell items as soon as they are dropped into any of the 54 slots |
| `/sellhand [amount]` | Sell the item in the main hand |
| `/sellall` | Sell every sellable item in the inventory |
| `/sellmulti [category]`, `/sellmultiplier [category]` | Open the sell multiplier menu |
| `/sellprogress [category]` | Open the multiplier progress menu |
| `/sellhistory` | Review recent sales |
| `/worth [hand]` (`/prices`) | Open the price browser, or price the held item |
| `/topsell [gui\|items\|volume\|sellers\|export]` (`/sellstats`) | Admin sell analytics (`ultimatedonutsmp2.admin.sellstats`) |
| `/meta` (`/farmingmeta`) | Show the current farming meta item |

Selling is not a flat rate. Each sale accumulates progress in that item's sell category, and the
category's current multiplier is applied to the payout, which is what `/sellprogress` and
`/sellmulti` display. The same multiplier path is used when a spawner's stored loot is sold, so a
player cannot dodge progression by farming through a spawner. To disable multipliers server-wide
and pin every payout to base worth (`1.0x`), set `SELL-PROGRESS-MENU.ENABLED: false` in `menus.yml`. While
disabled, payouts never scale, sales pause progress recording, and `/sellmulti` informs players the
system is off.

`CONTAINER` in `worth.yml` decides how shulker boxes and other containers are priced:
`INCLUDE-CONTAINER-BASE-PRICE` adds the container itself on top of its contents, and
`ALLOW-NESTED-CONTAINERS` with `MAX-CONTAINER-DEPTH` limits how far the plugin looks inside. What nobody
buys stays in the box, and the box stays with it. `RETURN-EMPTY-CONTAINER` hands the box back as well
when everything in it is sold. It is on for new servers, and a server that was updated sells the emptied
box like before. All of this goes for bundles too.

`/sell` and `/sellhand` ask before they sell what is in a shulker box. Players turn the question off with
**Ask Before Selling Shulkers** in `/settings`. A server that was updated has it switched off. To use it
there, set `PREFERENCES-MENU.BUTTONS.SHULKER_SALE_PROMPTS.ENABLED` and `DEFAULT` to `true` in
[menus.yml](Config-menus.yml), and add a button with the action `ultimatedonutsmp2:toggle_shulkersaleprompts`
to the settings in [dialog.yml](Config-dialog.yml) if you use dialogs.

The `BROWSER` section controls the `/worth` menu — its title, size, page length, default sort and the
`CATEGORY-SORT` order. `CONTROLS` places the buttons in its bottom row, where `FILTER` goes through the
categories of [filter.yml](Config-filter.yml), and `SHORT-ENTRIES` shows only the price below an item. `DISPLAY.FORMAT` and `PRICE-TAG` in `config.yml` control the worth line the
plugin draws on items.

### Farming meta rotation

`META` in `worth.yml` makes one item at a time worth more than its listed price. The item is taken in
turn from `META.ITEMS`, its price is multiplied by `META.MULTIPLIER`, and the rotation advances every
`META.INTERVAL_DAYS` plus `META.INTERVAL_HOURS`. `META.ENABLED` ships as `false`, so updating the
plugin never moves prices on its own. The boost applies wherever a price is shown or paid — `/worth`,
the item worth line, the sell menus and spawner loot sales — and the countdown is persisted to
`farming-meta-data.yml` so a restart does not reset it. `META.ANNOUNCE_ON_ROTATE` broadcasts each
change.

---

## The Auction House

`/auctionhouse` (`/ah`) is the player-to-player marketplace: a seller sets a fixed price and the first
buyer takes the item. The browser uses native Dialog API screens, so Java clients older than 1.21.6
cannot open it — see [Dialog API & older clients](Dialog-API-and-Older-Clients). It is configured in
[auction-house.yml](Config-auction-house.yml) and is the
price source Quick Buy reads from, so its health directly affects what `/shop` costs.

| Command | Purpose |
| :--- | :--- |
| `/ah` | Open the browser |
| `/ah search <item>` | Open the browser filtered to that item |
| `/ah sell <price>` | List the held item |
| `/ah my` | View your own listings |
| `/ah claims` | Collect sale proceeds and expired items |
| `/ah cancel` | Cancel a listing |
| `/ah limit` | Show your current listing limit |
| `/ah fastbuy`, `/ah fastsell` | Skip the confirmation steps (`ultimatedonutsmp2.auctionhouse.fastbuy` / `.fastsell`) |
| `/ah reload` | Reload auction settings (`ultimatedonutsmp2.admin.auctionhouse`) |

`/ah neth boot prot 4` is that search without the word `search`. Each word has to show up inside the item name, so `neth` matches netherite and `boot` matches boots. An enchant abbreviation followed by a number, such as `prot 4` or `prot iv`, keeps items with that enchant at that level or higher. `/ah search` uses the same rules.

My Listings has a sell hopper for listing without `/ah sell`. Java players type the price on a sign after the item is in the hopper. Bedrock players get a form with a price field (`30k`, `1.5M`, or a plain number), and closing it puts the item back. Without Floodgate on the server they type the price in chat, where `cancel` puts the item back. A sign editor on Bedrock closes by itself, and after that no menu will open until they rejoin, so the price never goes through that sign.

Search on the auction browser, My Listings, and the transactions list is a dialog for Java when the server can show one, and a sign otherwise. Bedrock players get a form with a search field, or type the item name in chat when the server has no Floodgate. In chat, `cancel` returns them to the menu they already had open.

The search button names the search that is on. A right-click removes it on Java. Menus on Bedrock have no right-click, so a search for nothing removes it there, or `clear` in chat.

A shulker box can be looked into before buying: right-click the listing on Java, or click the box in the confirm menu on either edition.

The `ultimatedonutsmp2.auctionhouse.*` nodes gate individual actions and default to `true`; the
`donutauction.*` family mirrors them as legacy aliases.

**Listing limits are permission-tiered.** `SETTINGS.MAX_ACTIVE_LISTINGS_DEFAULT` is the baseline, 18 on a
new server, and
`SETTINGS.MAX_ACTIVE_LISTINGS_BY_PERMISSION` maps explicit permission nodes to totals. On top of that,
any node of the form `ultimatedonutsmp2.auctionhouse.limit.<N>` grants `N` listings without needing a
config entry, so `ultimatedonutsmp2.auctionhouse.limit.25` is enough to give a rank 25 slots. Each
value is a total rather than a bonus, the highest value the player holds wins, and a negative value in
the config means unlimited. A wildcard permission does not grant a limit — the node has to be set on
the player or their group, otherwise `*` would silently hand everybody the largest tier.

A listing can be sold before anybody sees it, to an order that pays more than its price. See
[Orders that fill themselves](#orders-that-fill-themselves).

The rest of the file covers `SETTINGS.LISTING_DURATION_HOURS` and `EXPIRE_CHECK_SECONDS`; `PRICING`
with `MIN_PRICE`, `MAX_PRICE`, an upfront `LISTING_FEE` and the tax on each sale;
`RESTRICTIONS.BLOCKED_MATERIALS` and `RESTRICTIONS.BLOCKED_IF_HAS_LORE_CONTAINS` for keeping items off
the market; `CLAIMS`; `SORTING` with the default and allowed sort orders; and the `GUI` layouts.
`EXPIRING_SOON` and `OLDEST` can be added to `SORTING.ALLOWED`, new servers start without them.

`GUI.BROWSE.SHORT_ENTRIES` in `auction-house.yml` and `GUI.MAIN.SHORT_ENTRIES` in `orders.yml` keep the two
lists short: the item with its normal name, which every player sees in their own language, and the price.
With `false` there is the seller, the time left and the rest, which is what a server that is updated keeps.

**The tax** is `PRICING.TAX_PERCENT` of the price. `PRICING.TAX_PAID_BY` says who pays it. With `BUYER`, a
listing for $100 costs $102 and the seller gets $100, and the browser shows the price with the tax. With
`SELLER`, the buyer pays $100 and the seller gets $98. New servers use `BUYER`, older ones stay on `SELLER`.

### Bots

`BOTS` in `auction-house.yml` generates synthetic listings so a new or quiet server still has
something to buy. When `BOTS.ENABLED` is on, a background task posts listings under the names in
`BOT_NAMES`, drawn from the `BOTS.ITEMS` table where each entry defines a material, an amount range, a
price range and optional enchantments. `MIN_CHECK_INTERVAL_SECONDS`, `MAX_CHECK_INTERVAL_SECONDS` and
`CHANCE` control how often that happens, `MAX_ACTIVE_BOT_LISTINGS` caps how many exist at once, and
`MIN_DURATION_HOURS`/`MAX_DURATION_HOURS` set how long they last. It ships disabled, and it is worth
leaving disabled once real players are listing: Quick Buy prices follow the lowest active listing, so
bot listings set the price players pay.

---

## The Orders board

`/orders` is the mirror image of the Auction House. Instead of sellers advertising items, buyers post
what they want and how much they will pay per item, and anyone can deliver against a posted order.
It is configured in [orders.yml](Config-orders.yml).

| Command | Purpose |
| :--- | :--- |
| `/orders` | Open the board |
| `/orders my` | Manage your own orders |
| `/orders collect` | Collect items delivered to your orders |
| `/orders reload` | Reload order settings (`ultimatedonutsmp2.admin.orders`) |

`/orders collect` opens a chest. Drop page puts the item claims on the page you are looking at on the block you are standing on. Drop all does that for every pending claim in the menu, including claims on later pages. The items stay on that block; they are not thrown out in the direction you are looking. Money refunds in that batch still go to your balance. On Bedrock, Drop Item Claims drops the whole queue the same way.

Your Orders, then Edit Order, has a Drop button beside Collect. It drops every item still waiting on that one order onto the same block. Collect still puts them in your inventory. On Bedrock the order form has Drop This Order next to Collect This Order.

`SETTINGS` covers `ORDER_DURATION_HOURS`, `MAX_ACTIVE_ORDERS_DEFAULT`,
`MAX_ACTIVE_ORDERS_BY_PERMISSION` and `MAX_QUANTITY_PER_ORDER`. `PRICING` bounds what a buyer may
offer with `MIN_PRICE_EACH`, `MAX_PRICE_EACH` and `MAX_TOTAL_BUDGET`, plus an optional
`ORDER_CREATION_FEE`. `TAX_PERCENT` is paid on top by the buyer when the order is created, and the part
for items nobody delivered comes back with the rest of the money. `DELIVERY.MODE` chooses between `DEPOSIT_GUI`, where the supplier drops items
into a deposit window, and `DIRECT`; `MAX_DELIVER_PER_CLICK` and `MAX_DELIVER_PER_TRANSACTION` cap a
single delivery. The owner of an order gets a message when somebody delivers.
`MATCHING.BLOCKED_MATERIALS` keeps materials off the board entirely. The Choose Item
blacklist in `shop.yml` does not; put an order block in `orders.yml` if that is what you want.

### Orders that fill themselves

With `AUTO_MATCH` in `orders.yml`, items find an order without anybody having to look it up.

| Setting | What it does |
| :--- | :--- |
| `AUTO_MATCH.SELL` | `/sell`, `/sellall`, `/sellhand` and the Sell Axe give an item to the order that pays most for it, if that is more than the server pays. The amount on the sell button already counts it |
| `AUTO_MATCH.AUCTION_LISTING` | An item for the auction house is sold at once if orders pay more than the price asked for. The seller gets what the orders pay |
| `AUTO_MATCH.NEW_ORDER` | A new order, or one whose item, amount or price changes, buys matching auction listings that cost its price or less, the cheapest first. What it saves goes back to the owner |

An item has to be exactly what the order asks for, so a renamed item or one with other enchantments is left
alone. Nobody sells to their own order. `/sell` only hands over items the server buys as well, so nothing
leaves for one coin that would have stayed in the inventory before. A listing is always sold as a whole: a
stack of 64 does not go to an order that wants 10. Items sold to an order count neither for the sell
multiplier nor for `/sellhistory`, because the money comes from a player. The owner collects them in Your
Orders like any other delivery.

New servers have all three switched on. A server that is updated gets them switched off.

**Category buttons come from `filter.yml`.** The item catalogue behind the browse and order-creation
menus is built from the categories in [filter.yml](Config-filter.yml) — `Blocks`, `Tools`, `Food`,
`Combat`, `Potions`, `Books`, `Ingredients` and `Utilities` — which is the same list the rest of the
plugin uses for item categorisation. `CATEGORY_FILTERS` in `orders.yml` is only consulted if
`filter.yml` produces nothing usable. If you want to change what the category buttons show, edit
`filter.yml`. An item in no category can still be ordered: it is in the whole list and in the search.

Bedrock players with Floodgate and `BEDROCK.ENABLED` get native forms for browsing, creating, and editing orders. Amounts and prices take the same shorthand as everywhere else (`1k`, `1.5M`). When something is wrong, the form comes back with the reason and with what was typed. Java players get the chest menus. Bedrock players without Floodgate get those chests too. On that chest, quantity, price, and the item search are a sign for Java. Bedrock gets a form with a text field, or a question in chat when the server has no Floodgate. `64` and `30k` fill in the draft. Closing the form, or `cancel` in chat, leaves the draft where it was. A sign editor on Bedrock closes by itself, and after that no menu will open until they rejoin, so those prompts never use the sign. `SEARCH_SIGN`, `AMOUNT_SIGN`, and `PRICE_SIGN` are only the Java sign text.

`NETWORK.ENABLED` with `NETWORK.REDIS_CHANNEL` publishes order events to other servers, which requires
Redis to be enabled in [database.yml](Config-database.yml). `BOTS` works the same way as the auction
bots, posting synthetic buy orders from `BOT_NAMES` and `BOTS.ITEMS`; it also ships disabled.

### The enchantment picker

[enchantments.yml](Config-enchantments.yml) defines a paged GUI that lets a player specify which
enchantments an item must have. It has **no command of its own**. It opens from the Orders flow: when a
player selects an enchantable material for a new order, the picker appears so they can say which
enchantments and levels they want delivered, and then the normal order menu follows. The file's `gui`
section sets the title, row count and the slots for the item, cancel, confirm and page buttons, and
each per-material section maps an enchantment and level to a slot and page.

---

## Configuration files

| File | What it drives |
| :--- | :--- |
| [config.yml](Config-config.yml) | `SETTINGS` economy defaults, `SHARDS`, `PRICE-TAG`, `MONEY-NAMETAGS`, feature toggles |
| [shop.yml](Config-shop.yml) | `QUICK-BUY`, `SHARD-STORE`, `SHOP-GUI`, the listing and transaction menus |
| [worth.yml](Config-worth.yml) | Sell prices, the `/worth` browser, container pricing, farming meta |
| [auction-house.yml](Config-auction-house.yml) | Listing limits, pricing and tax, restrictions, sorting, bots |
| [orders.yml](Config-orders.yml) | Order limits, pricing, delivery mode, Bedrock forms, Redis sync, bots |
| [filter.yml](Config-filter.yml) | The item categories the Orders catalogue is built from |
| [enchantments.yml](Config-enchantments.yml) | The enchantment picker opened from Orders |
| [menus.yml](Config-menus.yml) | Shared menu titles and lore for economy menus |
| [sounds.yml](Config-sounds.yml) | Shop, auction and order sound effects |
| [database.yml](Config-database.yml) | Where balances, listings, orders and sell history are stored |

For the full command and permission inventory see [Commands & Permissions](Commands-and-Permissions).
