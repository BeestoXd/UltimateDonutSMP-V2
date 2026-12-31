# FAQ

Reload is `/ultimatedonutsmp2 reload` (`/uds reload`, `/udsmp reload`).

Jump: [won't start](#the-plugin-disabled-itself-on-startup) ·
[old clients](#menus-are-broken-on-1215-or-older) ·
[ESC screen button](#a-button-for-the-menu-on-the-esc-screen) ·
[G key](#open-the-menu-with-the-g-key) ·
[Bedrock / Geyser](#shop-or-menus-do-not-work-on-bedrock-geyser) ·
[placeholders](#economy_money-shows-as-raw-text) ·
[Vault](#another-plugin-cannot-see-money-balances) ·
[data reset](#balances-homes-or-keys-reset-after-a-restart) ·
[portals](#portal-does-nothing--cuboid-binds-do-not-pay-shards) ·
[spawners](#managed-spawners-drop-as-pig-spawners) ·
[shard shop spawners](#adding-spawners-to-the-shard-shop) ·
[crystals](#end-crystals-place-at-vanilla-speed) ·
[messages.yml](#editing-messagesyml-does-nothing) ·
[v1 import](#migrating-from-ultimatedonutsmp-v1) ·
[setting names](#setting-names-changed-after-an-update) ·
[new defaults](#a-new-install-has-other-prices-and-texts)

---

## The plugin disabled itself on startup

ProtocolLib and PlaceholderAPI are hard dependencies. If either is missing, `onEnable()` logs an
error and disables the plugin. Install both jars and restart.

The other startup abort is an unsupported Minecraft version. The allowed range is `26.1.2` to
`26.4.1` on Paper, Purpur, Pufferfish, Spigot and Folia. Later 26.4.x hotfixes start as well.

---

## Menus are broken on 1.21.5 or older

That is expected. UltimateDonutSMP V2 uses Mojang's native **Dialog API**, added in Java Edition
**1.21.6**. The Minecraft client draws those screens. A 1.21.5 (or older) client — almost always
joining through ViaVersion or ViaBackwards — has no renderer for the packet, so `/ah`, `/menu`,
`/homes`, `/pay`, `/settings`, and similar look broken or do nothing useful.

This cannot be fixed in the plugin. Other plugins that use Dialog API have the same limit. There is
no switch per client. If you have to let these players in, set `ENABLED: false` in
[dialog.yml](Config-dialog.yml): then everybody gets chest menus instead, as on Spigot.

**Block Java clients below 1.21.6** on the proxy or ViaVersion. Do not allow 1.21.5-and-older
players onto a live network. Full write-up: [Dialog API & older clients](Dialog-API-and-Older-Clients).

---

## A button for the menu on the ESC screen

The plugin has one, and it is on by default. It opens the same menu as `/menu`. If you don't see it, go
through these:

1. **Restart the server once.** The server only reads the button while it starts, before any plugin
   loads. After the first start with the plugin it is still missing, and the console tells you to restart.
2. **Check the server software.** The button needs Paper, Purpur, Pufferfish or Folia. Spigot has no
   dialogs, so there is only `/menu`.
3. **Check your client.** It needs Java Edition 1.21.6 or newer.
4. **Check [dialog.yml](Config-dialog.yml).** `ENABLED` at the top and `PAUSE-SCREEN` → `ENABLED` both
   have to be `true`.

The text on the button is `EXTERNAL-TITLE` in `MAIN-SCREEN`, and the entries of the menu are `BUTTONS`
below it. After a change, run `/uds reload` and then restart once.

---

## Open the menu with the G key

Minecraft has a key for this, Quick Actions, and it is G unless the player changed it. On a new server it
opens the same menu as `/menu`. If your server had the plugin before this was added, turn it on in
[dialog.yml](Config-dialog.yml), run `/uds reload` and then restart once:

```yaml
QUICK-ACTIONS:
  ENABLED: true
```

It needs the same server software and client as the button on the ESC screen, and `ENABLED` at the top of
the file has to be `true` as well. A server can't choose the key. Each player can change it under Options →
Controls.

---

## I changed `menus.yml` and the menu looks the same

Look for these, in this order:

1. **The menu may be a dialog.** On Paper and Folia, the main menu, settings, homes, friends, `/pay`,
   `/tpa`, `/stats` and the leaderboards are dialogs. Their texts are in
   [dialog.yml](Config-dialog.yml). `menus.yml` has the chest versions, for Spigot and for servers
   that switched dialogs off.
2. **Reload.** Run `/uds reload` or restart, and read the console. A file with a mistake is not used:
   the console names the line. Until it is corrected, the plugin goes on with the last version that
   worked, and after a restart with the shipped one.
3. **The language file may have the text.** A text you didn't touch in `menus.yml` comes from `MENUS`
   in `languages/<locale>.yml`. A text you changed in `menus.yml` wins over it.
4. **Update the plugin.** Versions from before 25 December 2026
   - ignored changes to the help menu (`GUIDE-MENU`),
   - brought deleted buttons back at the next start,
   - did not use some titles in `orders.yml`, `spawners.yml`, `auction-house.yml` and `duels.yml`,
   - and undid edits when somebody ran a command like `/setspawn` or `/chat mute` before the reload.

---

## Shop or menus do not work on Bedrock (Geyser)

They should. Bedrock gets the chest menus as they are, and dialogs as forms. When that doesn't happen, it is
nearly always the setup:

1. Run `/ultimatedonutsmp2 setup` and read the `bedrock` line.
2. Behind a proxy, Floodgate has to be on the proxy **and** on this server, with the proxy's `key.pem` and
   `send-floodgate-data: true`.
3. Update Geyser. Versions from before mid-2025 can't show dialogs.

The whole setup, what is different on Bedrock, and a list of symptoms: [Bedrock players](Bedrock-Players).

---

## `%economy_money%` shows as raw text

PlaceholderAPI is required, not optional. If it is missing the whole plugin is already disabled, so
an unparsed token usually means the display plugin is not asking PlaceholderAPI, or the identifier
is misspelt.

These three prefixes are the **same** expansion:

```
%economy_money%
%uds_money%
%ultimatedonutsmp2_money%
```

`%uds_money%` and `%ultimatedonutsmp2_money%` are valid aliases, not typos. The same aliases exist
for every other economy parameter.

Online-only placeholders (`%economy_ping%`, coordinates, shard-cuboid HUD) return a fallback when
there is no player context. See [Placeholders & Integrations](Placeholders-and-Integrations).

---

## Another plugin cannot see money balances

Install Vault. UltimateDonutSMP V2 **registers** a Vault economy provider; it does not consume one.
Without Vault, other plugins have nothing to talk to. The internal `/balance` and `/pay` commands
still work.

Only money is published through Vault. Shards are internal. Two economy plugins fighting over the
Vault service will produce inconsistent balances — pick one provider.

---

## Balances, homes or keys reset after a restart

The default SQLite file is:

```
plugins/UltimateDonutSmp2/data/data.db
```

It is **not** `database.db` at the plugin root. Copying the wrong file looks exactly like a wipe.

If you switched `DATABASE.TYPE` to `MYSQL` or `MONGODB`, check the credentials in
[database.yml](Config-database.yml) and the console for connection errors. A failed connect on boot
means the plugin never loaded the previous data.

---

## `/portal` does nothing / cuboid binds do not pay shards

There is no `/portal` command. The command is `/portalmanager`. Cuboids are managed with `/cuboid`.

Bind a region to a feature with:

```
/cuboid bind <name> <spawn|shard|rtp-zone|rtp-queue> <true|false>
```

`system` is accepted as an alias for `bind`. Shard payouts also need a matching entry under
`SHARDS.CUBOIDS.REGIONS` in [config.yml](Config-config.yml) — the bundled `spawn` region ships
disabled. See [Cuboids & Portals](Cuboids-and-Portals).

---

## Managed spawners drop as pig spawners

`SETTINGS.REQUIRE_SILK_TOUCH` in [spawners.yml](Config-spawners.yml) defaults to `true`. Breaking a
managed spawner without Silk Touch (and without `ultimatedonutsmp2.spawner.bypass`) drops a vanilla
spawner. Operators are **not** exempt — that node defaults to `false` and must be granted
explicitly.

Creative mode is exempt from the Silk Touch check; a Creative break removes the spawner instead of
returning the item.

---

## Adding spawners to the Shard Shop

`/shardshop` does not sell spawners until you add them. Each one is an entry under `SHARD-STORE` in
[shop.yml](Config-shop.yml), and `COMMAND` has to be `spawner give {player} <type> {amount}` with
`HAND-OVER-ITEM: false`. `<type>` is the key under `TYPES` in [spawners.yml](Config-spawners.yml). The
shipped keys, free slots, and a paste-ready block for all nine types are in
[Adding spawners to the Shard Shop](Economy-and-Marketplaces#adding-spawners-to-the-shard-shop).

Reload with `/shop reload`. A new type in `spawners.yml` also needs `/spawner reload`.

---

## Vanished staff still appear

Vanish is packet-level and needs ProtocolLib, which is already a hard dependency. The usual cause
is granting a see-through node to the wrong group. Check
`ultimatedonutsmp2.staff.mode.vanish` versus whatever see-vanish / hide-bypass node your staff
group holds. Hide disguises use `ultimatedonutsmp2.hide.bypass` to see through other players.

---

## End crystals place at vanilla speed

Fast crystals are configured in **[config.yml](Config-config.yml)**, not in `duels.yml`:

```yaml
FAST-CRYSTALS:
  ENABLED: true
  DEFAULT-PLAYER-STATE: true
  SKIPPED-WORLDS:
    - duels
  PLACE:
    ENABLED-COOLDOWN-TICKS: 0
```

The bundled `SKIPPED-WORLDS` list includes `duels`. That is why crystals feel vanilla **inside
duel worlds** even though the feature is on. Remove `duels` from the list if you want the same
speed there. Players can also turn the feature off for themselves with the `fastcrystals` toggle
in `/settings`.

---

## Rank perks: homes, ender chests, RTP

The numbered families the code actually scans:

| Perk | Node |
| :--- | :--- |
| Extra homes | `ultimatedonutsmp2.homes.<N>` |
| Extra home GUI pages | `ultimatedonutsmp2.homes.page.<N>` |
| RTP cooldown override | `ultimatedonutsmp2.rtp.cooldown.<seconds>` |
| RTP queue priority | `ultimatedonutsmp2.rtp.priority.<N>` |
| Ender chest rows | `ultimatedonutsmp2.enderchest.rows.<N>` |
| Auction House listing cap | `ultimatedonutsmp2.auctionhouse.limit.<N>` |
| Active orders | nodes under `MAX_ACTIVE_ORDERS_BY_PERMISSION` in [orders.yml](Config-orders.yml) |
| Donut+ prefix | `ultimatedonutsmp2.donutplus` (also accepts `donutplus`) |

There is no `ultimatedonutsmp2.command.sethome.multiple.<amount>` node and no `/booster` command.
Shard boosters come from the Amethyst `SHARD-BOOSTER` tool.

Chat and tab prefixes come from LuckPerms via `%luckperms_prefix%` when LuckPerms is installed.

---

## Moving homes (and everything else) to a new host

Stop both servers. Copy `plugins/UltimateDonutSmp2/data/data.db` (SQLite) or point
[database.yml](Config-database.yml) at the same MySQL / MongoDB instance. There is no built-in
EssentialsX importer — homes live in the plugin database.

---

## Migrating from UltimateDonutSMP (v1)

Keep the old `plugins/UltimateDonutSmp` folder next to v2, then from console:

```
/uds import v1
/uds import v1 confirm
```

A custom path works too: `/uds import v1 C:/servers/plugins/UltimateDonutSmp confirm`. Preview prints what it found; `confirm` writes.

SQLite rows that v2 does not already have are inserted; existing v2 rows stay. Yaml keys that exist in both files are overwritten from v1, extra crate ids and shard regions are added, and `ultimatedonutsmp.` permission nodes become `ultimatedonutsmp2.`. `database.yml` is not touched. Overwritten yaml is copied first to `plugins/UltimateDonutSmp2/config-backups/uds-v1-import-<timestamp>/`. LuckPerms groups are not part of this.

---

## Setting names changed after an update

Many settings have a new name. `SETTINGS.SHARDS-PER-KILL`, for example, is now
`SETTINGS.KILL-SHARD-REWARD`. Your files are updated on the first start after the update. Values,
comments and the order of the file stay the same, and the untouched files are kept in
`config-backups/<time>-old-names/`. A file you paste from an older install is updated on the next
start or reload.

If a guide uses a name you cannot find, open the plugin jar as a zip and look in
`renamed-settings.yml`. It lists every old name next to the current one.

Permissions, commands, placeholders and the database did not change.

---

## A new install has other prices and texts

Most default texts and the default prices in [worth.yml](Config-worth.yml) and
[shop.yml](Config-shop.yml) were rewritten in the same update as the setting names. A server that
was already running keeps its own: an update only adds settings that are missing from a file.

Gameplay settings that were added or changed later follow the same rule. This is what a new server
starts with, and what a server from before keeps:

| Setting | New server | Server from before |
| :--- | :--- | :--- |
| Tax on `/pay` (`SETTINGS.PAYMENT-TAX-PERCENT` in [config.yml](Config-config.yml)) | 2, the sender pays it | 0 |
| Tax on auctions (`PRICING` in [auction-house.yml](Config-auction-house.yml)) | 2%, the buyer pays it | your value, the seller pays it |
| Tax on orders (`PRICING.TAX_PERCENT` in [orders.yml](Config-orders.yml)) | 2 | 0 |
| Active listings and orders | 18 each | your values |
| `/rtp` | teleports into the overworld at once | opens the menu, as before |
| Waiting time of `/tpa` and `/tpahere` | none | your value |
| Shards | 1 every 10 minutes for everybody online, none for kills | your values |
| Spawners ([spawners.yml](Config-spawners.yml)) | once a minute, anybody can open and take them, 45 stacks per spawner | your values |

To get the new defaults, stop the server, rename the file (for example `worth.yml` to
`worth-old.yml`) and start again. The file is created with the new defaults, and you can copy your
own changes back from the old one. Texts also live in `languages/`, so rename the file of your
language there too.

---

## "Move to keep earning shards (0/5)"

That is `SHARDS.CUBOIDS.REGIONS.<region>.MIN-MOVEMENT-BLOCKS` in [config.yml](Config-config.yml).
Set it to `0` to allow standing still:

```yaml
SHARDS:
  CUBOIDS:
    REGIONS:
      spawn:
        MIN-MOVEMENT-BLOCKS: 0
```

Then `/uds reload`.

---

## Death messages only reach some players

[death-messages.yml](Config-death-messages.yml) has **no** `SETTINGS.RADIUS` block. Audience is a
per-player setting: `deathmessages` in `/settings` can be off, friends-only, or everyone the
server still chooses to show. The file itself only holds the wording.

There is no global radius switch in that YAML. If you need everyone to see deaths, leave the
wording file alone and check the player setting default in [menus.yml](Config-menus.yml).

---

## `/setspawn` versus beds

`/setspawn` (and `/ultimatedonutsmp2 setup setspawn`) stores the spawn hub. `/spawn`, spawn-bound
portals, and deaths all use it, unless `SETTINGS.USE-BED-SPAWN` is `true` — then a bed or charged
respawn anchor wins and everyone else still goes to the hub. The shipped default is `false`.

---

## LuckPermsChat / TAB is fighting the plugin

Chat format lives in **[config.yml](Config-config.yml)** under `CHAT`, not in `scoreboard.yml`:

```yaml
CHAT:
  APPLY-FORMAT: false
```

The tab list is also in `config.yml` under `TABLIST`, not in `scoreboard.yml`.
[scoreboard.yml](Config-scoreboard.yml) is the sidebar only. Set `TABLIST.ENABLED: false` if TAB
(or another tab plugin) should own the player list.

---

## LuckPerms prefix on the nametag above the head

UltimateDonutSMP V2 puts text next to a player's name in **three places**, and LuckPerms does not wire
itself into all of them automatically.

| Where players see text | What controls it | LuckPerms `prefix` meta? |
| :--- | :--- | :--- |
| **Tab list** (Tab key) | `TABLIST.NAME-FORMAT` in [config.yml](Config-config.yml) — default includes `%prefix%` | Yes, when LuckPerms (or Vault chat) is installed and PlaceholderAPI resolves `%luckperms_prefix%` |
| **Chat** | `CHAT.LINE-FORMAT` when `CHAT.APPLY-FORMAT: true` | Yes, via `%luckperms_prefix%` / `%prefix%` in the format string |
| **Line under the username** (balance) | [MONEY-NAMETAGS](Config-config.yml#section-money-nametags) and each viewer’s **Money Nametags** setting | No — that line is only `MONEY-NAMETAGS.FORMAT` (`{balance}`), not a rank prefix |
| **Floating nametag in the world** (text above the player model) | **Not** drawn by this plugin | Setting a LuckPerms prefix does **not** by itself change the in-world nametag. You need a nametag owner such as **TAB**, **NametagEdit**, or another plugin that applies scoreboard **team prefix/suffix** to players |

So if LuckPerms prefixes work in chat or on TAB but **not** above the player’s head, you are not
doing LuckPerms wrong — this plugin simply does not implement in-world nametag prefixes. Point your
nametag plugin at `%luckperms_prefix%` (or enable TAB’s LuckPerms hook), and keep only one plugin
updating the same nametag.

### `rank.media` is not the LuckPerms rank prefix

Nodes like `rank.media`, `media`, `rank.media.plus`, and `rank.media.include` only gate the **📹
Media** badge (and related tab-list pieces) in `TABLIST.NAME-FORMAT` — see
[Commands & Permissions — `rank.*`](Commands-and-Permissions#rank). They do **not** grant or
replace a LuckPerms `prefix`.

Grant `rank.media` (or `media`) when you want the pink media icon before the name **on the tab
list**, not when you want `[Admin]` from LuckPerms. Donut+ `+` / `++` / `+++` badges use
`ultimatedonutsmp2.donutplus` / `donutplusplus` / `donutplusplusplus`, not a LuckPerms prefix either.

### Making LuckPerms prefixes show on the **tab list**

1. Set the prefix in LuckPerms (group meta), for example:
   ` /lp group vip meta setprefix 100 "&6[VIP] &r" `
2. Install **LuckPerms** and **PlaceholderAPI**.
3. In `config.yml`, keep or edit:

```yaml
TABLIST:
  ENABLED: true
  SORT-BY-LUCKPERMS-WEIGHT: true
  NAME-FORMAT: '<media_badge>%prefix%<donut_badge>&f<nick>%team_suffix%'
```

`%prefix%` is filled from LuckPerms first when `SORT-BY-LUCKPERMS-WEIGHT` is `true`. Remove
`<media_badge>` or `%prefix%` from `NAME-FORMAT` if you do not want those parts.

4. Reload (`/ultimatedonutsmp2 reload`) or rejoin. LuckPerms changes usually refresh the tab list
   automatically; if not, toggle the rank or relog once.

If `%prefix%` stays empty on tab while chat works, check that the group **weight** and **prefix
meta** are on the player’s active track, and that another tab plugin is not overriding names with
`TABLIST.ENABLED: false` on this plugin **and** your external TAB configured separately.

### Making prefixes show **above the head** (like the money line, but on top)

Use a **nametag** plugin and its LuckPerms integration. Configure that plugin’s nametag format to
include `%luckperms_prefix%` (and `%player%` / `%player_name%`). This plugin’s **Money Nametags**
feature only uses the scoreboard **below-name** slot for balances; it does not duplicate LuckPerms
prefixes above the name.

---

## Adding potions to the shop

`/shop` is Quick Buy against the Auction House, not a classic admin stock list. Custom give
commands still work on **Shard Shop** entries in [shop.yml](Config-shop.yml) via `COMMAND`.
Sell prices are not in `shop.yml` — they come from [worth.yml](Config-worth.yml).

A lore line that starts with `Buy price:` (or `Harga beli:`) is rewritten with the live price when
the menu is drawn, so you do not have to keep the number in the lore in sync by hand.

---

## Text I wrote in capitals comes back in Title Case

The colour formatter title-cases a line whose visible letters are all uppercase **and** which
contains a colour code, hex code, MiniMessage tag or placeholder. Drop the colour code, mix in a
lowercase word, or use small-caps unicode if you need a shouty coloured line.

---

## `/rtp` prints coordinates in chat

Each player can hide them in `/settings` (RTP Coordinates). That swaps the chat line for
`MESSAGES.SAFE-LOCATION-FOUND-HIDDEN` in [rtp.yml](Config-rtp.yml). To pin it server-wide, set a
`DEFAULT` on the button in [menus.yml](Config-menus.yml), or remove `{x}` `{y}` `{z}` from the
message itself.

---

## Editing `messages.yml` does nothing

There is no shipped `messages.yml`. Player-facing text lives under `MESSAGES` in
`languages/<LANGUAGE.ACTIVE>.yml`. A leftover file from an older install is only a last-resort
fallback for keys the language files do not define — and every bundled key is defined.

See [Localization & Messages](Localization-and-Messages). With `LANGUAGE.PER-PLAYER` every player gets the file
of their own language.

---

## `filter.yml` is not a chat filter

[filter.yml](Config-filter.yml) is the item-category list used by Orders and the Auction House
browse buttons. Chat filtering is `CHAT` in [config.yml](Config-config.yml). Anvil rename filtering
is [anvil-moderation.yml](Config-anvil-moderation.yml).

---

## The enchantment GUI has no command

Correct. [enchantments.yml](Config-enchantments.yml) is opened from the **Orders** flow when a
player lists an enchantable item. There is no `/enchant` command.

---

## Fake player permissions do not work

`/fakeplayer` is gated by `ultimatedonutsmp2.command.fakeplayer`, but the manager then checks the
**legacy** prefix `ultimatedonutsmp.staff.fakeplayer` — without the `2`. Grant that node, plus
`.alert` and `.bypass` if needed. See [Staff & Security](Staff-and-Security).
