# Crates & Spawners

Keys and crates, stacked spawners that store drops, timed Amethyst Tools.
The enchantment picker has **no command** — it opens from Orders.

[crates.yml](Config-crates.yml) · [spawners.yml](Config-spawners.yml) ·
[amethyst-tools.yml](Config-amethyst-tools.yml) · [enchantments.yml](Config-enchantments.yml) ·
[Commands](Commands-and-Permissions)

---

## Crates

Players open `/crates` to preview and open crates they have keys for, and `/keys` to see their
balances. Administrators use `/crate`. All three share `CrateCommand`. The feature toggle is
`FEATURES.CRATES` (legacy `COMMAND-TOGGLES.CRATE`).

| Command | Permission | What it does |
| :--- | :--- | :--- |
| `/crates` | `ultimatedonutsmp2.command.crates` | Open the crates menu |
| `/keys` | `ultimatedonutsmp2.command.keys` (falls back to `.command.crates`) | Open the keys menu |
| `/crate open <id>` | Command gate | Open a crate you hold keys for |
| `/crate keys [player]` | `.admin.crate` to view others | Show key balances |
| `/crate info` | Command gate | Show crate information |
| `/crate create <id>` | `ultimatedonutsmp2.admin.crate` | Create a crate |
| `/crate delete <id>` | `.admin.crate` | Delete a crate |
| `/crate type <id> <type>` | `.admin.crate` | Set the opening type (`gacha`, `choose_one` or `choose-one`) |
| `/crate key <player> <id> <amount>` | `.admin.crate` | Add keys |
| `/crate take <player> <id> <amount>` | `.admin.crate` | Remove keys |
| `/crate set <player> <id> <amount>` | `.admin.crate` | Set a key balance |
| `/crate keyall <id> <amount> [network]` | `ultimatedonutsmp2.admin.crate.keyall` | Give keys to everyone online on this server, or on every server of the network |
| `/crate add <id>` | `.admin.crate` | Open the GUI editor |
| `/crate add <id> <slot>` | `.admin.crate` | Add the held item as a reward |
| `/crate add <id> <slot> command <cmd…>` | `.admin.crate` | Add a console-command reward |
| `/crate add <id> <slot> money <amount>` | `.admin.crate` | Add a money reward |
| `/crate add <id> <slot> shards <amount>` | `.admin.crate` | Add a shard reward |
| `/crate edit <id> [slot]` | `.admin.crate` | Edit rewards (GUI if no slot) |
| `/crate remove <id> <slot>` | `.admin.crate` | Remove a reward |
| `/crate bind <id>` | `.admin.crate` | Bind the crate to the chest you are looking at |
| `/crate unbind [id]` | `.admin.crate` | Remove a chest binding |
| `/crate listbound` | `.admin.crate` | List every bound chest |
| `/crate reload` | `ultimatedonutsmp2.admin.crate.reload` | Reload `crates.yml` |

`listbound` exists in Java and is not listed in the `plugin.yml` usage string.

Rewards are **weighted**, not percentages. A reward's chance is its weight divided by the total
weight of that crate's pool, so adding a reward dilutes everything else unless you rebalance.

The scheduled Key-All broadcast is a separate task (`KeyAllManager`) configured under `KEY-GIVEAWAY` in
[config.yml](Config-config.yml). `/crate keyall` is the manual version of the same idea. The timed one runs on each server for itself. The
manual one does too, unless you add `network`: then every server in cross-server mode takes part, as long
as it has a crate with the same id.

### GUI shorthand for non-item rewards

In the crate editor, naming a placeholder item with one of these prefixes creates the matching
reward type when you place it in a slot:

| Item name starts with | Creates |
| :--- | :--- |
| `[CMD] <console command…>` | A `COMMAND` reward |
| `[MONEY] <amount>` | A `MONEY` reward |
| `[SHARDS] <amount>` | A `SHARDS` reward |

CLI and GUI writes both save `crates.yml` and reload crate data. The `CRATES` subtree is treated as
yours — config merging never rewrites crates you have defined.

---

## Spawners

Managed spawners accumulate drops on a timer and hand them over when collected. They do not keep
hundreds of entities loaded. Stacking is placing a matching spawner onto an existing one.

`/spawner` is gated by `ultimatedonutsmp2.command.spawner` (default true). Destructive and inspect
actions re-check `ultimatedonutsmp2.admin.spawner`.

| Subcommand | Who | Effect |
| :--- | :--- | :--- |
| `/spawner info` | Owner / team / public, or admin | Inspect the targeted spawner |
| `/spawner split <amount>` | Player holding a stacked item | Split the stack in hand |
| `/spawner` or `/spawner panel` | Admin | Open the admin panel |
| `/spawner give <player> <type> [amount]` | Admin | Give a managed spawner item |
| `/spawner remove` / `forcebreak` | Admin | Remove the targeted block |
| `/spawner reload` | Admin | Reload [spawners.yml](Config-spawners.yml) |

**What a spawner makes** is under `TYPES`: an amount and a chance for every drop, for one spawner and one
cycle of `GENERATION_INTERVAL_SECONDS`. Ten stacked spawners make ten times as much. New servers start with
a cycle of 60 seconds and the amounts of DonutSMP. The menu of a spawner shows how full it is.

**How much it holds** is `STORAGE_STACKS_PER_SPAWNER`: 45 stacks of 64 for one spawner, 450 for ten in one
block. A full spawner makes nothing until somebody takes the drops out. With 0, `STORAGE_CAP_PER_LOOT_KEY` is
the limit for each kind of drop instead, which is how servers from before that setting keep working.

**Who can use it** is saved with every spawner when it is placed: `ACCESS_MODE` is `OWNER_ONLY`,
`OWNER_AND_TEAM` or `PUBLIC`. `ALLOW_SPAWNER_STEAL: true` lets everybody open and take every spawner, so a
hidden base is the only protection. New servers start with `PUBLIC` and `true`. Set `ALLOW_SPAWNER_STEAL` to
`false` and pick another mode if you want spawners to be safe.

Selling one from `/shardshop` is a `SHARD-STORE` entry in [shop.yml](Config-shop.yml), with
`COMMAND` set to `spawner give {player} <type> {amount}` and `HAND-OVER-ITEM: false`. `<type>` is the
`TYPES` key (`pig`, `iron_golem`, and the rest). The shipped types, free slots, and a paste-ready
block are in [Adding spawners to the Shard Shop](Economy-and-Marketplaces#adding-spawners-to-the-shard-shop).

Breaking a managed spawner puts it in your inventory. Without crouching, that is one spawner.
Crouching takes a stack of up to 64, and anything past that stays on the block.
`SETTINGS.DROP_ON_BREAK_IF_INVENTORY_FULL` (default `true` in [spawners.yml](Config-spawners.yml))
drops only what does not fit.

`SETTINGS.REQUIRE_SILK_TOUCH` defaults to `true`. `ultimatedonutsmp2.spawner.bypass` (default
`false`) waives it; operators are not exempt. Creative breaks delete the spawner instead of
returning the item.

Placed spawners are stored in the database. When something else removes the block, such as another plugin
or an edit of the world, the plugin drops the record the next time it looks at that spawner. The offence `wipe` flag deliberately leaves them in
place when a player is banned. See [offenses.yml](Config-offenses.yml).

---

## Amethyst Tools

Timed premium tools sold from the Shard Shop, given with `/amethysttool` (Dialog API: pick
type, online or last-online player, then `1h`/`5d`/custom), or `/amethysttool give <player>
<type> [duration]`. Offline grants are queued in `amethyst-pending.yml` and delivered on join
with the same `{type}` `{time}` chat. `AmethystToolsTask` removes the item when `DURATION` runs out.

| Type | What it does |
| :--- | :--- |
| `DRILL` | Breaks a 3×3 face per strike. `DOWN: COLUMN` under `DRILL` in amethyst-tools.yml makes a downward strike a vertical line of `RADIUS * 2 + 1` blocks instead |
| `CHOPPER` | Fells a whole tree, up to `MAX-LOGS` |
| `SELL_AXE` | Sells a chest's contents at worth prices |
| `SHOVEL` | Area dig |
| `BUCKET` | Drains nearby water |
| `SHARD-BOOSTER` | Multiplies shard income for its duration |
| `HASTE-POTION` | Timed haste |

`/amethysttool reload` reloads [amethyst-tools.yml](Config-amethyst-tools.yml). A Shard Shop entry
in [shop.yml](Config-shop.yml) can set `AMETHYST-TOOL` and `AMETHYST-DURATION` instead of giving a
plain item.

---

## Enchantment picker

[enchantments.yml](Config-enchantments.yml) backs the picker that opens from **Orders** when a
listed item accepts enchantments. There is no standalone command. Each item type (`helmet`,
`sword`, `pickaxe`, …) is a page of `name;level` entries mapped to slots.
