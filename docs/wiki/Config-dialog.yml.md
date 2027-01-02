# `dialog.yml`

Configures the native dialog screens — the server-driven UI introduced in Minecraft 1.21.6,
used here for the pause-screen entries, the pay flow, homes, stats, teleport and the rest
of the `*_DIALOG` screens listed below.

This is a client-capability feature. `DialogManager` only initialises when the running
server exposes the Paper dialog API; on older servers, or on Spigot, the plugin quietly
falls back to the chest-based menus in `menus.yml`. Setting `ENABLED` to `false` forces
that fallback everywhere.

That fallback is **server-wide**, not per player. A current Paper server still sends native
dialogs to everyone. Players on **Minecraft 1.21.5 or older** (ViaVersion / ViaBackwards)
cannot render those screens — menus look broken, and commands such as `/ah` will not present
a usable UI. Mojang added the Dialog API in 1.21.6; the old client has no renderer, so this
cannot be patched in the plugin. Require Java clients 1.21.6+ and block older protocol
versions on the proxy. Full write-up: [Dialog API & older clients](Dialog-API-and-Older-Clients).

`PAUSE-SCREEN` puts a button on the ESC screen that opens the same menu as `/menu`. It is written out
as a datapack, and the server only reads datapacks while it starts, before any plugin loads. So the
button appears after one restart, and the console tells you when one is needed. After a change to
`PAUSE-SCREEN` or `MAIN-SCREEN`, run `/uds reload` and then restart once. The button needs `ENABLED` at
the top of the file as well: with either switch on `false` the button is gone.

`QUICK-ACTIONS` puts the same menu on the Quick Actions key of Minecraft. That is **G**, and every player
can pick another key under Options → Controls. It is on for new servers and off on a server that is
updated, so set `QUICK-ACTIONS` → `ENABLED` to `true` there. It is part of the same datapack and needs the
same restart. If another datapack or plugin adds a dialog to that key too, Minecraft first shows a list
to pick from.

The pause screen offers its buttons at any time, so every button follows the rules of the command it
stands for. A player who is frozen, in a duel, in FFA or in combat gets the same message as for
`/homes` or `/pay`, and commands that another plugin blocks stay blocked here too.

All dialog titles, descriptions, button labels, and tooltips support `&` colour codes, `&#RRGGBB` /
`<#RRGGBB>` hex colours, gradients, MiniMessage formatting tags, and MiniMessage text shadows such as
`<shadow:#000000FF>text</shadow>`, `<shadow:black:0.8>text</shadow>`, or `<!shadow>text`.

Comment at the top of the shipped file:

```text
UltimateDonutSMP V2 - Dialog Configuration

Dialogs are the client-side menus introduced in Minecraft 1.21.6. They need a
Paper server (or a Paper fork) running 1.21.6 or newer. On Spigot, or on an
older server, every screen below silently falls back to the chest menus in
menus.yml, so this file is safe to ship either way.

BUTTONS take one of:
  ACTION:  "ultimatedonutsmp2:<id>"  a screen or toggle handled by the plugin
  COMMAND: "auctionhouse"            closes the dialog, then runs the command
ACTION wins when both are present. The namespace must stay lowercase; only
a-z, 0-9, '.', '_' and '-' are legal in a dialog action id.

A COMMAND that reads one of this dialog's own inputs — "msg $(player_name) hi"
— is handed to the client as a command template instead, and the dialog stays
open. Anything without a $(...) in it is dispatched by the plugin after the
dialog closes, so a command that opens no screen of its own does not leave the
menu sitting over the world.

WIDTH values are in GUI pixels and are clamped to 1..1024 by the client.
COLUMNS controls how many buttons sit side by side.
```

| | |
| :--- | :--- |
| **On disk** | `plugins/UltimateDonutSmp2/dialog.yml` |
| **Player-facing text** | `DIALOG` in `languages/<locale>.yml`. A text you change in this file wins over it |
| **Reload** | `/ultimatedonutsmp2 reload` |

## Sections in this file

| Section | Type | Contents |
| :--- | :--- | :--- |
| [`ENABLED`](#section-enabled) | boolean | `true` |
| [`PAUSE-SCREEN`](#section-pause-screen) | section | 3 keys |
| [`QUICK-ACTIONS`](#section-quick-actions) | section | 1 key |
| [`SCREENS`](#section-screens) | section | 15 keys |
| [`OTHER-SERVER`](#section-other-server) | string | ` &7(%server%)` |
| [`MAIN-SCREEN`](#section-main-screen) | section | 8 keys |
| [`SETTINGS-SCREEN`](#section-settings-screen) | section | 15 keys |
| [`PAY-SCREEN`](#section-pay-screen) | section | 11 keys |
| [`PAY-FIND-SCREEN`](#section-pay-find-screen) | section | 7 keys |
| [`PAY-PRESETS-SCREEN`](#section-pay-presets-screen) | section | 8 keys |
| [`PAY-TYPED-SCREEN`](#section-pay-typed-screen) | section | 7 keys |
| [`PAY-REVIEW-SCREEN`](#section-pay-review-screen) | section | 10 keys |
| [`LEADERBOARDS-SCREEN`](#section-leaderboards-screen) | section | 6 keys |
| [`LEADERBOARDS-MORE-SCREEN`](#section-leaderboards-more-screen) | section | 6 keys |
| [`LEADERBOARD-RANKING-SCREEN`](#section-leaderboard-ranking-screen) | section | 12 keys |
| [`HOMES-SCREEN`](#section-homes-screen) | section | 21 keys |
| [`HOME-NEW-SCREEN`](#section-home-new-screen) | section | 5 keys |
| [`HOME-OPTIONS-SCREEN`](#section-home-options-screen) | section | 5 keys |
| [`HOME-ICON-SCREEN`](#section-home-icon-screen) | section | 10 keys |
| [`HOME-RENAME-SCREEN`](#section-home-rename-screen) | section | 5 keys |
| [`HOME-DELETE-SCREEN`](#section-home-delete-screen) | section | 6 keys |
| [`STATS-PLAYERS-SCREEN`](#section-stats-players-screen) | section | 15 keys |
| [`STATS-FIND-SCREEN`](#section-stats-find-screen) | section | 7 keys |
| [`STATS-PROFILE-SCREEN`](#section-stats-profile-screen) | section | 9 keys |
| [`TELEPORT-SCREEN`](#section-teleport-screen) | section | 14 keys |
| [`TELEPORT-FIND-SCREEN`](#section-teleport-find-screen) | section | 5 keys |
| [`TELEPORT-CHOICE-SCREEN`](#section-teleport-choice-screen) | section | 7 keys |
| [`FRIENDS-SCREEN`](#section-friends-screen) | section | 28 keys |
| [`FRIENDS-LOOKUP-SCREEN`](#section-friends-lookup-screen) | section | 7 keys |
| [`FOLLOW-FIND-SCREEN`](#section-follow-find-screen) | section | 7 keys |
| [`FOLLOW-RESULTS-SCREEN`](#section-follow-results-screen) | section | 9 keys |
| [`FRIEND-PROFILE-SCREEN`](#section-friend-profile-screen) | section | 20 keys |
| [`FRIEND-RIGHTS-SCREEN`](#section-friend-rights-screen) | section | 16 keys |
| [`RTP-SCREEN`](#section-rtp-screen) | section | 9 keys |
| [`RTP-QUEUE-SCREEN`](#section-rtp-queue-screen) | section | 14 keys |
| [`RANKS-SCREEN`](#section-ranks-screen) | section | 5 keys |
| [`SHARDS-SCREEN`](#section-shards-screen) | section | 9 keys |
| [`LINK-SCREEN`](#section-link-screen) | section | 7 keys |

---

## Section: `ENABLED`

Master switch. false keeps every command on the old chest menus even on Paper, and takes the menu off the ESC screen and the G key.

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `ENABLED` | `boolean` | `true`, `false` | `true` | Master switch. false keeps every command on the old chest menus even on Paper, and takes the menu off the ESC screen and the G key. |

<details>
<summary>Default <code>ENABLED</code> block as shipped</summary>

```yaml
# Master switch. false keeps every command on the old chest menus even on Paper,
# and takes the menu off the ESC screen and the G key.
ENABLED: true
```

</details>

---

## Section: `PAUSE-SCREEN`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PAUSE-SCREEN.ENABLED` | `boolean` | `true`, `false` | `true` | The button on the ESC screen that opens the main menu. |
| `PAUSE-SCREEN.KEY` | `string` | Any text | `ultimatedonutsmp2:main_menu` | Key. |
| `PAUSE-SCREEN.PACK-FORMAT` | `integer` | Any integer | `80` | Only read by a loader that ignores supported_formats. Raise it if the server ever logs the generated pack as incompatible. |

<details>
<summary>Default <code>PAUSE-SCREEN</code> block as shipped</summary>

```yaml
# The ESC screen. The vanilla #minecraft:pause_screen_additions tag lives in a
# frozen registry, so only a datapack can add to it. With this on, the plugin
# writes a small datapack into the main world folder mirroring MAIN-SCREEN.
# The server only reads it while it starts, so a new plugin needs one restart
# before players see the button. After a change here or in MAIN-SCREEN, run
# /uds reload and then restart once. The button needs ENABLED at the top of this
# file too.
#
# The text on the button is MAIN-SCREEN.EXTERNAL-TITLE.
#
# Only the button labels are a snapshot: every button is a click that lands back
# in the plugin, so what it opens always follows the live config below.
PAUSE-SCREEN:
  ENABLED: true
  KEY: "ultimatedonutsmp2:main_menu"
  # Only read by a loader that ignores supported_formats. Raise it if the server
  # ever logs the generated pack as incompatible.
  PACK-FORMAT: 80
```

</details>

---

## Section: `QUICK-ACTIONS`

The Quick Actions key of Minecraft, which is G unless the player picked another key under Options > Controls. With this on, it opens the same menu as /menu and the ESC screen. It is part of the same datapack and uses the KEY above, so it needs the same restart. The pack is deleted when neither of the two is on.

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `QUICK-ACTIONS.ENABLED` | `boolean` | `true`, `false` | `true` | Opens the main menu with the Quick Actions key (G). A server that is updated gets `false`. |

<details>
<summary>Default <code>QUICK-ACTIONS</code> block as shipped</summary>

```yaml
# The Quick Actions key of Minecraft, which is G unless the player picked another
# key under Options > Controls. With this on, it opens the same menu as /menu and
# the ESC screen. It is part of the same datapack and uses the KEY above, so it
# needs the same restart. The pack is deleted when neither of the two is on.
QUICK-ACTIONS:
  ENABLED: true
```

</details>

---

## Section: `SCREENS`

Per-screen overrides. Set one to false to force that command back to its chest menu while leaving the rest of the dialog interface alone.

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SCREENS.MAIN` | `boolean` | `true`, `false` | `true` | On/off for main. |
| `SCREENS.SETTINGS` | `boolean` | `true`, `false` | `true` | On/off for settings. |
| `SCREENS.PAY` | `boolean` | `true`, `false` | `true` | On/off for pay. |
| `SCREENS.STATS` | `boolean` | `true`, `false` | `true` | On/off for stats. |
| `SCREENS.LEADERBOARDS` | `boolean` | `true`, `false` | `true` | On/off for leaderboards. |
| `SCREENS.HOMES` | `boolean` | `true`, `false` | `true` | On/off for homes. |
| `SCREENS.FRIENDS` | `boolean` | `true`, `false` | `true` | On/off for friends. |
| `SCREENS.TELEPORT` | `boolean` | `true`, `false` | `true` | On/off for teleport. |
| `SCREENS.RTP` | `boolean` | `true`, `false` | `true` | On/off for the `/rtp` world picker dialog. Setting this to `false` falls back to `RTP-PICKER-MENU` or direct default-world RTP in `rtp.yml`. |
| `SCREENS.RTP-QUEUE` | `boolean` | `true`, `false` | `true` | On/off for rtp queue. |
| `SCREENS.AMETHYST` | `boolean` | `true`, `false` | `true` | On/off for the `/amethysttool` Dialog API give flow. |
| `SCREENS.RANKS` | `boolean` | `true`, `false` | `true` | /ranks as a dialog, also for the Ranks button in the shard shop |
| `SCREENS.SHARDS` | `boolean` | `true`, `false` | `true` | Where to get more shards. Opens from the amethyst shard in the shard shop, and when a player picks an item there without having enough shards for it |
| `SCREENS.BALTOP` | `boolean` | `true`, `false` | `true` | /baltop as a dialog. It needs LEADERBOARDS too |
| `SCREENS.LINKS` | `boolean` | `true`, `false` | `true` | /store and /website offer to open the page. false writes the address into the chat |

<details>
<summary>Default <code>SCREENS</code> block as shipped</summary>

```yaml
# Per-screen overrides. Set one to false to force that command back to its chest
# menu while leaving the rest of the dialog interface alone.
SCREENS:
  MAIN: true
  SETTINGS: true
  PAY: true
  STATS: true
  LEADERBOARDS: true
  HOMES: true
  FRIENDS: true
  TELEPORT: true
  RTP: true
  RTP-QUEUE: true
  AMETHYST: true
  # /ranks as a dialog, also for the Ranks button in the shard shop
  RANKS: true
  # Where to get more shards. Opens from the amethyst shard in the shard shop, and when a player
  # picks an item there without having enough shards for it
  SHARDS: true
  # /baltop as a dialog. It needs LEADERBOARDS too
  BALTOP: true
  # /store and /website offer to open the page. false writes the address into the chat
  LINKS: true
```

</details>

---

## Section: `OTHER-SERVER`

Added to the name of a home or a player that is on another server of the network. `%server%` is that server's `DISPLAY` name in `network.yml`.

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `OTHER-SERVER` | `string` | Any text | ` &7(%server%)` | Added to the name of a home or a player that is on another server of the network. |

<details>
<summary>Default <code>OTHER-SERVER</code> block as shipped</summary>

```yaml
# Added to the name of a home or a player that is on another server of the network.
# %server% is that server's DISPLAY name in network.yml.
OTHER-SERVER: " &7(%server%)"
```

</details>

---

## Section: `MAIN-SCREEN`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `MAIN-SCREEN.TITLE` | `string` | Any text | `UltimateDonutSmp V2` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `MAIN-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `UltimateDonutSmp V2` | External title. |
| `MAIN-SCREEN.CAN-CLOSE-WITH-ESCAPE` | `boolean` | `true`, `false` | `true` | On/off for can close with escape. |
| `MAIN-SCREEN.AFTER-ACTION` | `string` | Any text | `NONE` | Keep this on NONE. With CLOSE the client drops back to the world the moment a button is pressed and only then receives the next screen, and Minecraft warps the mouse to the middle of the window every time a GUI opens from the world -- so every click threw the cursor to the centre. A button that opens nothing is closed by the plugin itself, so nothing needs CLOSE. |
| `MAIN-SCREEN.PAUSE` | `boolean` | `true`, `false` | `false` | On/off for pause. |
| `MAIN-SCREEN.COLUMNS` | `integer` | Any integer | `2` | Columns. |
| `MAIN-SCREEN.CELL-WIDTH` | `integer` | Any integer | `160` | Cell width. |
| `MAIN-SCREEN.BUTTONS` | `list` | A list of values | _list of 11 items_ | A label can start with a picture: &lt;item:emerald&gt; for an item, &lt;item:block/stone&gt; for a block, &lt;head:entity/player/slim/alex&gt; for the face of a skin that is part of the game and &lt;shard&gt; for the purple shard that stands in front of every price in the shard shop. |

<details>
<summary>Default contents of <code>MAIN-SCREEN.BUTTONS</code> (11 items)</summary>

```yaml
BUTTONS:
  - {ACTION: 'ultimatedonutsmp2:homes', LABEL: '<item:oak_door> Homes'}
  - {COMMAND: sell, LABEL: '<item:emerald> Sell'}
  - {ACTION: 'ultimatedonutsmp2:friends', LABEL: '<head:entity/player/slim/alex> Friends'}
  - {COMMAND: ah, LABEL: '<item:emerald> Auction'}
  - {ACTION: 'ultimatedonutsmp2:tpa', LABEL: '<item:ender_pearl> Teleport'}
  - {ACTION: 'ultimatedonutsmp2:orders', LABEL: '<item:emerald> Orders'}
  - {ACTION: 'ultimatedonutsmp2:stats_menu', LABEL: '<item:book> Stats'}
  - {ACTION: 'ultimatedonutsmp2:pay_menu', LABEL: '<item:emerald> Pay'}
  - {ACTION: 'ultimatedonutsmp2:leaderboards_menu', LABEL: '<item:golden_helmet> Leaderboards'}
  - {COMMAND: shardshop, LABEL: <shard> &#B34BFFShard Shop}
  - {ACTION: 'ultimatedonutsmp2:settings', LABEL: Settings}
```

</details>

<details>
<summary>Default <code>MAIN-SCREEN</code> block as shipped</summary>

```yaml
MAIN-SCREEN:
  TITLE: "UltimateDonutSmp V2"
  EXTERNAL-TITLE: "UltimateDonutSmp V2"
  CAN-CLOSE-WITH-ESCAPE: true
  # Keep this on NONE. With CLOSE the client drops back to the world the moment a button is
  # pressed and only then receives the next screen, and Minecraft warps the mouse to the middle
  # of the window every time a GUI opens from the world -- so every click threw the cursor to the
  # centre. A button that opens nothing is closed by the plugin itself, so nothing needs CLOSE.
  AFTER-ACTION: NONE
  PAUSE: false
  COLUMNS: 2
  CELL-WIDTH: 160
  # A label can start with a picture: <item:emerald> for an item, <item:block/stone> for a block,
  # <head:entity/player/slim/alex> for the face of a skin that is part of the game and <shard> for
  # the purple shard that stands in front of every price in the shard shop.
  BUTTONS:
    - LABEL: "<item:oak_door> Homes"
      ACTION: "ultimatedonutsmp2:homes"
    - LABEL: "<item:emerald> Sell"
      COMMAND: "sell"
    - LABEL: "<head:entity/player/slim/alex> Friends"
      ACTION: "ultimatedonutsmp2:friends"
    - LABEL: "<item:emerald> Auction"
      COMMAND: "ah"
    - LABEL: "<item:ender_pearl> Teleport"
      ACTION: "ultimatedonutsmp2:tpa"
    - LABEL: "<item:emerald> Orders"
      ACTION: "ultimatedonutsmp2:orders"
    - LABEL: "<item:book> Stats"
      ACTION: "ultimatedonutsmp2:stats_menu"
    - LABEL: "<item:emerald> Pay"
      ACTION: "ultimatedonutsmp2:pay_menu"
    - LABEL: "<item:golden_helmet> Leaderboards"
      ACTION: "ultimatedonutsmp2:leaderboards_menu"
    - LABEL: "<shard> &#B34BFFShard Shop"
      COMMAND: "shardshop"
    - LABEL: "Settings"
      ACTION: "ultimatedonutsmp2:settings"
```

</details>

---

## Section: `SETTINGS-SCREEN`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SETTINGS-SCREEN.TITLE` | `string` | Any text | `Settings` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `SETTINGS-SCREEN.TEXT` | `string` | Any text | `&7What would you like to set up in UltimateDonutSMP V2?` | Text. |
| `SETTINGS-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `Settings` | External title. |
| `SETTINGS-SCREEN.AFTER-ACTION` | `string` | Any text | `NONE` | After action. |
| `SETTINGS-SCREEN.ITEM` | `string` | Any text | `''` | Item. |
| `SETTINGS-SCREEN.COLUMNS` | `integer` | Any integer | `1` | Columns. |
| `SETTINGS-SCREEN.CELL-WIDTH` | `integer` | Any integer | `250` | Cell width. |
| `SETTINGS-SCREEN.OVERVIEW-COLUMNS` | `integer` | Any integer | `2` | Overview columns. |
| `SETTINGS-SCREEN.OVERVIEW-CELL-WIDTH` | `integer` | Any integer | `150` | Overview cell width. |
| `SETTINGS-SCREEN.CATEGORY-TITLE` | `string` | Any text | `Settings - %category%` | Category title. |
| `SETTINGS-SCREEN.RETURN-LABEL` | `string` | Any text | `''` | Return label. |
| `SETTINGS-SCREEN.RETURN-ACTION` | `string` | Any text | `ultimatedonutsmp2:main_menu` | Return action. |
| `SETTINGS-SCREEN.CATEGORY-RETURN-LABEL` | `string` | Any text | `&7Back` | Category return label. |
| `SETTINGS-SCREEN.CATEGORY-RETURN-ACTION` | `string` | Any text | `ultimatedonutsmp2:settings` | Category return action. |
| `SETTINGS-SCREEN.CATEGORIES` | `list` | A list of values | _list of 7 items_ | The categories list. |

<details>
<summary>Default contents of <code>SETTINGS-SCREEN.CATEGORIES</code> (7 items)</summary>

```yaml
CATEGORIES:
  - {BUTTONS: [{ACTION: 'ultimatedonutsmp2:toggle_publicchat', LABEL: 'Public Chat: %ultimatedonutsmp2_setting_publicchat%',
      TOOLTIP: What other players write in the chat}, {ACTION: 'ultimatedonutsmp2:toggle_privatemessages',
      LABEL: 'Private Messages: %ultimatedonutsmp2_setting_privatemessages%', TOOLTIP: Who
        may send you a private message}, {ACTION: 'ultimatedonutsmp2:toggle_servermessages',
      LABEL: 'Server Broadcasts: %ultimatedonutsmp2_setting_servermessages%', TOOLTIP: Announcements
        of the server in the chat}, {ACTION: 'ultimatedonutsmp2:toggle_hotbarmessages',
      LABEL: 'Hotbar Messages: %ultimatedonutsmp2_setting_hotbarmessages%', TOOLTIP: Short
        notes above your hotbar}, {ACTION: 'ultimatedonutsmp2:toggle_deathmessages',
      LABEL: 'Death Notices: %ultimatedonutsmp2_setting_deathmessages%', TOOLTIP: Whose
        deaths you read about}, {ACTION: 'ultimatedonutsmp2:toggle_advancementmessages',
      LABEL: 'Advancement Messages: %ultimatedonutsmp2_setting_advancementmessages%',
      TOOLTIP: Whose advancements you read about}, {ACTION: 'ultimatedonutsmp2:toggle_joinleavemessages',
      LABEL: 'Arrivals and Departures: %ultimatedonutsmp2_setting_joinleavemessages%',
      TOOLTIP: Who you see coming and going}], ID: chat, LABEL: '<item:oak_sign> Chat',
  NAME: Chat}
  - {BUTTONS: [{ACTION: 'ultimatedonutsmp2:toggle_payalerts', LABEL: 'Payment Notices:
        %ultimatedonutsmp2_setting_payalerts%', TOOLTIP: Tells you when somebody pays
        you}, {ACTION: 'ultimatedonutsmp2:toggle_tpaalerts', LABEL: 'Teleport Notices:
        %ultimatedonutsmp2_setting_tpaalerts%', TOOLTIP: Tells you when somebody wants
        to teleport}, {ACTION: 'ultimatedonutsmp2:toggle_followalerts', LABEL: 'New
        Follower Notices: %ultimatedonutsmp2_setting_followalerts%', TOOLTIP: Tells
        you when somebody follows you}, {ACTION: 'ultimatedonutsmp2:toggle_bountyalerts',
      LABEL: 'Bounty Notices: %ultimatedonutsmp2_setting_bountyalerts%', TOOLTIP: Tells
        you when the bounty on you changes}, {ACTION: 'ultimatedonutsmp2:toggle_auctionalerts',
      LABEL: 'Auction Notices: %ultimatedonutsmp2_setting_auctionalerts%', TOOLTIP: Tells
        you when an auction of yours is sold}, {ACTION: 'ultimatedonutsmp2:toggle_orderalerts',
      LABEL: 'Order Notices: %ultimatedonutsmp2_setting_orderalerts%', TOOLTIP: Tells
        you when somebody delivers to your order}, {ACTION: 'ultimatedonutsmp2:toggle_serversounds',
      LABEL: 'Notification Sounds: %ultimatedonutsmp2_setting_serversounds%', TOOLTIP: Plays
        a sound along with these notices}], ID: notifications, LABEL: '<item:bell>
    Notifications', NAME: Notifications}
  - {BUTTONS: [{ACTION: 'ultimatedonutsmp2:toggle_tparequests', LABEL: 'Tpa Requests:
        %ultimatedonutsmp2_setting_tparequests%', TOOLTIP: Who may ask to teleport
        to you}, {ACTION: 'ultimatedonutsmp2:toggle_tpahere', LABEL: 'Tpahere Invites:
        %ultimatedonutsmp2_setting_tpahere%', TOOLTIP: Who may ask you to come to
        them}, {ACTION: 'ultimatedonutsmp2:toggle_tpaconfirm', LABEL: 'Ask Before
        Tpa: %ultimatedonutsmp2_setting_tpaconfirm%', TOOLTIP: Shows a question before
        a request is sent or accepted}], ID: teleports, LABEL: '<item:ender_pearl>
    Teleports', NAME: Teleports}
  - {BUTTONS: [{ACTION: 'ultimatedonutsmp2:toggle_payments', LABEL: 'Payments From: %ultimatedonutsmp2_setting_payments%',
      TOOLTIP: Who may send you money}, {ACTION: 'ultimatedonutsmp2:toggle_privatetransactions',
      LABEL: 'Private Transactions: %ultimatedonutsmp2_setting_privatetransactions%',
      TOOLTIP: Keeps your trades out of the activity your friends see}, {ACTION: 'ultimatedonutsmp2:toggle_auctionquickbuy',
      LABEL: 'Auction Quick Buy: %ultimatedonutsmp2_setting_auctionquickbuy%', TOOLTIP: 'Buys
        an item with one click, without a question'}, {ACTION: 'ultimatedonutsmp2:toggle_auctionquicksell',
      LABEL: 'Auction Quick Sell: %ultimatedonutsmp2_setting_auctionquicksell%', TOOLTIP: Lists
        an item without a question}, {ACTION: 'ultimatedonutsmp2:toggle_shulkersaleprompts',
      LABEL: 'Ask Before Selling Shulkers: %ultimatedonutsmp2_setting_shulkersaleprompts%',
      TOOLTIP: Asks before what is in your boxes is sold}, {ACTION: 'ultimatedonutsmp2:toggle_worthdisplay',
      LABEL: 'Price Tags: %ultimatedonutsmp2_setting_worthdisplay%', TOOLTIP: Shows
        on every item what it sells for}], ID: economy, LABEL: '<item:emerald> Economy',
  NAME: Economy}
  - {BUTTONS: [{ACTION: 'ultimatedonutsmp2:toggle_mobspawns', LABEL: 'Mob Spawns: %ultimatedonutsmp2_setting_mobspawns%',
      TOOLTIP: Lets monsters appear around you}, {ACTION: 'ultimatedonutsmp2:toggle_phantomspawning',
      LABEL: 'Phantom Spawning: %ultimatedonutsmp2_setting_phantomspawning%', TOOLTIP: Lets
        phantoms come when you have not slept}, {ACTION: 'ultimatedonutsmp2:toggle_nightvision',
      LABEL: 'Night Vision: %ultimatedonutsmp2_setting_nightvision%', TOOLTIP: Lets
        you see in the dark}, {ACTION: 'ultimatedonutsmp2:toggle_destroypearlondeath',
      LABEL: 'Remove Pearls on Death: %ultimatedonutsmp2_setting_destroypearlondeath%',
      TOOLTIP: Removes your flying ender pearls when you die}, {ACTION: 'ultimatedonutsmp2:toggle_fastcrystals',
      LABEL: 'Fast Crystals: %ultimatedonutsmp2_setting_fastcrystals%', TOOLTIP: Makes
        end crystals react faster in a fight}], ID: gameplay, LABEL: '<item:iron_pickaxe>
    Gameplay', NAME: Gameplay}
  - {BUTTONS: [{ACTION: 'ultimatedonutsmp2:toggle_displaydonutplus', LABEL: 'Display Donut+:
        %ultimatedonutsmp2_setting_displaydonutplus%', TOOLTIP: Shows the ranks of
        other players}, {ACTION: 'ultimatedonutsmp2:toggle_moneynametags', LABEL: 'Money
        Nametags: %ultimatedonutsmp2_setting_moneynametags%', TOOLTIP: Shows how rich
        players are above their heads}, {ACTION: 'ultimatedonutsmp2:toggle_randomizedcoords',
      LABEL: 'Randomized Coords: %ultimatedonutsmp2_setting_randomizedcoords%', TOOLTIP: Makes
        the F3 screen show wrong coordinates}, {ACTION: 'ultimatedonutsmp2:toggle_totemparticles',
      LABEL: 'Totem Effects: %ultimatedonutsmp2_setting_totemparticles%', TOOLTIP: Shows
        the particles of a used totem}, {ACTION: 'ultimatedonutsmp2:toggle_explosionparticles',
      LABEL: 'Explosion Particles: %ultimatedonutsmp2_setting_explosionparticles%',
      TOOLTIP: Shows the particles of explosions}, {ACTION: 'ultimatedonutsmp2:toggle_explosionsounds',
      LABEL: 'Explosion Sounds: %ultimatedonutsmp2_setting_explosionsounds%', TOOLTIP: Plays
        the sound of explosions}, {ACTION: 'ultimatedonutsmp2:toggle_combattimer',
      LABEL: 'Combat Timer: %ultimatedonutsmp2_setting_combattimer%', TOOLTIP: Shows
        how long you are still in combat}], ID: visuals, LABEL: '<item:spyglass> Visuals',
  NAME: Visuals}
  - {BUTTONS: [{ACTION: 'ultimatedonutsmp2:toggle_scoreboard', LABEL: 'Scoreboard: %ultimatedonutsmp2_setting_scoreboard%',
      TOOLTIP: The board at the side of your screen}, {ACTION: 'ultimatedonutsmp2:toggle_scoreboardstyle',
      LABEL: 'Scoreboard Style: %ultimatedonutsmp2_setting_scoreboardstyle%', TOOLTIP: How
        the lines of the board look}, {ACTION: 'ultimatedonutsmp2:toggle_showmoney',
      LABEL: 'Show Money: %ultimatedonutsmp2_setting_showmoney%', TOOLTIP: The line
        with your money}, {ACTION: 'ultimatedonutsmp2:toggle_showshards', LABEL: 'Show
        Shards: %ultimatedonutsmp2_setting_showshards%', TOOLTIP: The line with your
        shards}, {ACTION: 'ultimatedonutsmp2:toggle_showkills', LABEL: 'Show Kills:
        %ultimatedonutsmp2_setting_showkills%', TOOLTIP: The line with your kills},
    {ACTION: 'ultimatedonutsmp2:toggle_showdeaths', LABEL: 'Show Deaths: %ultimatedonutsmp2_setting_showdeaths%',
      TOOLTIP: The line with your deaths}, {ACTION: 'ultimatedonutsmp2:toggle_showplaytime',
      LABEL: 'Show Playtime: %ultimatedonutsmp2_setting_showplaytime%', TOOLTIP: The
        line with your playtime}], ID: scoreboard, LABEL: '<item:paper> Scoreboard',
  NAME: Scoreboard}
```

</details>

<details>
<summary>Default <code>SETTINGS-SCREEN</code> block as shipped</summary>

```yaml
SETTINGS-SCREEN:
  TITLE: "Settings"
  TEXT: "&7What would you like to set up in UltimateDonutSMP V2?"
  EXTERNAL-TITLE: "Settings"
  AFTER-ACTION: NONE
  ITEM: ""
  COLUMNS: 1
  CELL-WIDTH: 250
  OVERVIEW-COLUMNS: 2
  OVERVIEW-CELL-WIDTH: 150
  CATEGORY-TITLE: "Settings - %category%"
  RETURN-LABEL: ""
  RETURN-ACTION: "ultimatedonutsmp2:main_menu"
  CATEGORY-RETURN-LABEL: "&7Back"
  CATEGORY-RETURN-ACTION: "ultimatedonutsmp2:settings"
  CATEGORIES:
    - ID: "chat"
      NAME: "Chat"
      LABEL: "<item:oak_sign> Chat"
      BUTTONS:
        - LABEL: "Public Chat: %ultimatedonutsmp2_setting_publicchat%"
          TOOLTIP: "What other players write in the chat"
          ACTION: "ultimatedonutsmp2:toggle_publicchat"
        - LABEL: "Private Messages: %ultimatedonutsmp2_setting_privatemessages%"
          TOOLTIP: "Who may send you a private message"
          ACTION: "ultimatedonutsmp2:toggle_privatemessages"
        - LABEL: "Server Broadcasts: %ultimatedonutsmp2_setting_servermessages%"
          TOOLTIP: "Announcements of the server in the chat"
          ACTION: "ultimatedonutsmp2:toggle_servermessages"
        - LABEL: "Hotbar Messages: %ultimatedonutsmp2_setting_hotbarmessages%"
          TOOLTIP: "Short notes above your hotbar"
          ACTION: "ultimatedonutsmp2:toggle_hotbarmessages"
        - LABEL: "Death Notices: %ultimatedonutsmp2_setting_deathmessages%"
          TOOLTIP: "Whose deaths you read about"
          ACTION: "ultimatedonutsmp2:toggle_deathmessages"
        - LABEL: "Advancement Messages: %ultimatedonutsmp2_setting_advancementmessages%"
          TOOLTIP: "Whose advancements you read about"
          ACTION: "ultimatedonutsmp2:toggle_advancementmessages"
        - LABEL: "Arrivals and Departures: %ultimatedonutsmp2_setting_joinleavemessages%"
          TOOLTIP: "Who you see coming and going"
          ACTION: "ultimatedonutsmp2:toggle_joinleavemessages"
    - ID: "notifications"
      NAME: "Notifications"
      LABEL: "<item:bell> Notifications"
      BUTTONS:
        - LABEL: "Payment Notices: %ultimatedonutsmp2_setting_payalerts%"
          TOOLTIP: "Tells you when somebody pays you"
          ACTION: "ultimatedonutsmp2:toggle_payalerts"
# ... section continues, see the file on disk for the full block
```

</details>

---

## Section: `PAY-SCREEN`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PAY-SCREEN.TITLE` | `string` | Any text | `Pay` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `PAY-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `Pay` | External title. |
| `PAY-SCREEN.DESCRIPTION` | `string` | Any text | `&7Who gets the money?` | Description. |
| `PAY-SCREEN.LIST-SIZE` | `integer` | Any integer | `24` | How many players the list offers: those picked before, then followed ones, then everybody online, on this server first and then on the others of the network. |
| `PAY-SCREEN.COLUMNS` | `integer` | Any integer | `2` | Columns. |
| `PAY-SCREEN.CELL-WIDTH` | `integer` | Any integer | `150` | Cell width. |
| `PAY-SCREEN.FIND-LABEL` | `string` | Any text | `&7+ Somebody Else` | Find label. |
| `PAY-SCREEN.FIND-WIDTH` | `integer` | Any integer | `150` | Find width. |
| `PAY-SCREEN.RETURN-LABEL` | `string` | Any text | `''` | Return label. |
| `PAY-SCREEN.RETURN-ACTION` | `string` | Any text | `ultimatedonutsmp2:main_menu` | Return action. |
| `PAY-SCREEN.EMPTY-TEXT` | `string` | Any text | `&7Nobody on your list yet.` | Empty text. |

<details>
<summary>Default <code>PAY-SCREEN</code> block as shipped</summary>

```yaml
PAY-SCREEN:
  TITLE: "Pay"
  EXTERNAL-TITLE: "Pay"
  DESCRIPTION: "&7Who gets the money?"
  # How many players the list offers: those picked before, then followed ones, then everybody online,
  # on this server first and then on the others of the network.
  LIST-SIZE: 24
  COLUMNS: 2
  CELL-WIDTH: 150
  FIND-LABEL: "&7+ Somebody Else"
  FIND-WIDTH: 150
  RETURN-LABEL: ""
  RETURN-ACTION: "ultimatedonutsmp2:main_menu"
  EMPTY-TEXT: "&7Nobody on your list yet."
```

</details>

---

## Section: `PAY-FIND-SCREEN`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PAY-FIND-SCREEN.TITLE` | `string` | Any text | `Find a Player` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `PAY-FIND-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `Find a Player` | External title. |
| `PAY-FIND-SCREEN.DESCRIPTION` | `string` | Any text | `&7Write a name and it joins your pay list.` | Description. |
| `PAY-FIND-SCREEN.COLUMNS` | `integer` | Any integer | `1` | Columns. |
| `PAY-FIND-SCREEN.CELL-WIDTH` | `integer` | Any integer | `250` | Cell width. |
| `PAY-FIND-SCREEN.INPUTS` | `list` | A list of values | _list of 1 item_ | The inputs list. |
| `PAY-FIND-SCREEN.BUTTONS` | `list` | A list of values | _list of 2 items_ | The buttons list. |

<details>
<summary>Default contents of <code>PAY-FIND-SCREEN.INPUTS</code> (1 item)</summary>

```yaml
INPUTS:
  - {ID: player_name, LABEL: Player Name, MAX-LENGTH: 16, WIDTH: 250}
```

</details>

<details>
<summary>Default contents of <code>PAY-FIND-SCREEN.BUTTONS</code> (2 items)</summary>

```yaml
BUTTONS:
  - {ACTION: 'ultimatedonutsmp2:execute_add_pay_player', LABEL: '&aPut on the List'}
  - {ACTION: 'ultimatedonutsmp2:pay_menu', LABEL: '&7Back'}
```

</details>

<details>
<summary>Default <code>PAY-FIND-SCREEN</code> block as shipped</summary>

```yaml
PAY-FIND-SCREEN:
  TITLE: "Find a Player"
  EXTERNAL-TITLE: "Find a Player"
  DESCRIPTION: "&7Write a name and it joins your pay list."
  COLUMNS: 1
  CELL-WIDTH: 250
  INPUTS:
    - ID: "player_name"
      LABEL: "Player Name"
      WIDTH: 250
      MAX-LENGTH: 16
  BUTTONS:
    - LABEL: "&aPut on the List"
      ACTION: "ultimatedonutsmp2:execute_add_pay_player"
    - LABEL: "&7Back"
      ACTION: "ultimatedonutsmp2:pay_menu"
```

</details>

---

## Section: `PAY-PRESETS-SCREEN`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PAY-PRESETS-SCREEN.TITLE` | `string` | Any text | `Pay %target%` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `PAY-PRESETS-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `Pay %target%` | External title. |
| `PAY-PRESETS-SCREEN.DESCRIPTION` | `string` | Any text | `&7How much do you want to send?` | Description. |
| `PAY-PRESETS-SCREEN.COLUMNS` | `integer` | Any integer | `2` | Columns. |
| `PAY-PRESETS-SCREEN.CELL-WIDTH` | `integer` | Any integer | `150` | Cell width. |
| `PAY-PRESETS-SCREEN.RETURN-LABEL` | `string` | Any text | `&7Back` | Return label. |
| `PAY-PRESETS-SCREEN.RETURN-ACTION` | `string` | Any text | `ultimatedonutsmp2:pay_menu` | Return action. |
| `PAY-PRESETS-SCREEN.PRESETS` | `list` | A list of values | _list of 7 items_ | The presets list. |

<details>
<summary>Default contents of <code>PAY-PRESETS-SCREEN.PRESETS</code> (7 items)</summary>

```yaml
AMOUNTS:
  - {AMOUNT: 100, LABEL: '&#00FC00$ &f100'}
  - {AMOUNT: 250, LABEL: '&#00FC00$ &f250'}
  - {AMOUNT: 1000, LABEL: '&#00FC00$ &f1K'}
  - {AMOUNT: 1300, LABEL: '&#00FC00$ &f1.3K'}
  - {AMOUNT: 2500, LABEL: '&#00FC00$ &f2.5K'}
  - {AMOUNT: 10000, LABEL: '&#00FC00$ &f10K'}
  - {ACTION: custom, LABEL: Something Else}
```

</details>

<details>
<summary>Default <code>PAY-PRESETS-SCREEN</code> block as shipped</summary>

```yaml
PAY-PRESETS-SCREEN:
  TITLE: "Pay %target%"
  EXTERNAL-TITLE: "Pay %target%"
  DESCRIPTION: "&7How much do you want to send?"
  COLUMNS: 2
  CELL-WIDTH: 150
  RETURN-LABEL: "&7Back"
  RETURN-ACTION: "ultimatedonutsmp2:pay_menu"
  PRESETS:
    - LABEL: "&#00FC00$ &f100"
      AMOUNT: 100
    - LABEL: "&#00FC00$ &f250"
      AMOUNT: 250
    - LABEL: "&#00FC00$ &f1K"
      AMOUNT: 1000
    - LABEL: "&#00FC00$ &f1.3K"
      AMOUNT: 1300
    - LABEL: "&#00FC00$ &f2.5K"
      AMOUNT: 2500
    - LABEL: "&#00FC00$ &f10K"
      AMOUNT: 10000
    - LABEL: "Something Else"
      ACTION: "custom"
```

</details>

---

## Section: `PAY-TYPED-SCREEN`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PAY-TYPED-SCREEN.TITLE` | `string` | Any text | `Pay %target%` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `PAY-TYPED-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `Pay %target%` | External title. |
| `PAY-TYPED-SCREEN.DESCRIPTION` | `string` | Any text | `&7Write the amount for %target%` | Description. |
| `PAY-TYPED-SCREEN.COLUMNS` | `integer` | Any integer | `1` | Columns. |
| `PAY-TYPED-SCREEN.CELL-WIDTH` | `integer` | Any integer | `250` | Cell width. |
| `PAY-TYPED-SCREEN.INPUTS` | `list` | A list of values | _list of 1 item_ | The inputs list. |
| `PAY-TYPED-SCREEN.BUTTONS` | `list` | A list of values | _list of 2 items_ | The buttons list. |

<details>
<summary>Default contents of <code>PAY-TYPED-SCREEN.INPUTS</code> (1 item)</summary>

```yaml
INPUTS:
  - {ID: amount, LABEL: Amount, MAX-LENGTH: 16, WIDTH: 250}
```

</details>

<details>
<summary>Default contents of <code>PAY-TYPED-SCREEN.BUTTONS</code> (2 items)</summary>

```yaml
BUTTONS:
  - {ACTION: 'ultimatedonutsmp2:pay_custom_continue_%target_uuid%', LABEL: '&aContinue'}
  - {ACTION: 'ultimatedonutsmp2:pay_target_%target_uuid%', LABEL: '&7Back'}
```

</details>

<details>
<summary>Default <code>PAY-TYPED-SCREEN</code> block as shipped</summary>

```yaml
PAY-TYPED-SCREEN:
  TITLE: "Pay %target%"
  EXTERNAL-TITLE: "Pay %target%"
  DESCRIPTION: "&7Write the amount for %target%"
  COLUMNS: 1
  CELL-WIDTH: 250
  INPUTS:
    - ID: "amount"
      LABEL: "Amount"
      WIDTH: 250
      MAX-LENGTH: 16
  BUTTONS:
    - LABEL: "&aContinue"
      ACTION: "ultimatedonutsmp2:pay_custom_continue_%target_uuid%"
    - LABEL: "&7Back"
      ACTION: "ultimatedonutsmp2:pay_target_%target_uuid%"
```

</details>

---

## Section: `PAY-REVIEW-SCREEN`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PAY-REVIEW-SCREEN.TITLE` | `string` | Any text | `Send money to %target%?` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `PAY-REVIEW-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `Send money to %target%?` | External title. |
| `PAY-REVIEW-SCREEN.COLUMNS` | `integer` | Any integer | `2` | Columns. |
| `PAY-REVIEW-SCREEN.CELL-WIDTH` | `integer` | Any integer | `150` | Cell width. |
| `PAY-REVIEW-SCREEN.SUM-LABEL` | `string` | Any text | `&#00FC00$ &f%amount%` | Sum label. |
| `PAY-REVIEW-SCREEN.TAX-LABEL` | `string` | Any text | `&7Tax (%percent%%): &f%tax%` | Only shown when PAYMENT-TAX-PERCENT in config.yml is above 0 |
| `PAY-REVIEW-SCREEN.DECLINE-LABEL` | `string` | Any text | `&cNo` | Decline label. |
| `PAY-REVIEW-SCREEN.DECLINE-ACTION` | `string` | Any text | `ultimatedonutsmp2:pay_target_%target_uuid%` | Decline action. |
| `PAY-REVIEW-SCREEN.ACCEPT-LABEL` | `string` | Any text | `&#00FC00Yes` | Accept label. |
| `PAY-REVIEW-SCREEN.ACCEPT-ACTION` | `string` | Any text | `ultimatedonutsmp2:pay_execute_%target_uuid%_%raw_amount%` | Accept action. |

<details>
<summary>Default <code>PAY-REVIEW-SCREEN</code> block as shipped</summary>

```yaml
PAY-REVIEW-SCREEN:
  TITLE: "Send money to %target%?"
  EXTERNAL-TITLE: "Send money to %target%?"
  COLUMNS: 2
  CELL-WIDTH: 150
  SUM-LABEL: "&#00FC00$ &f%amount%"
  # Only shown when PAYMENT-TAX-PERCENT in config.yml is above 0
  TAX-LABEL: "&7Tax (%percent%%): &f%tax%"
  DECLINE-LABEL: "&cNo"
  DECLINE-ACTION: "ultimatedonutsmp2:pay_target_%target_uuid%"
  ACCEPT-LABEL: "&#00FC00Yes"
  ACCEPT-ACTION: "ultimatedonutsmp2:pay_execute_%target_uuid%_%raw_amount%"
```

</details>

---

## Section: `LEADERBOARDS-SCREEN`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LEADERBOARDS-SCREEN.TITLE` | `string` | Any text | `Leaderboards` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `LEADERBOARDS-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `Leaderboards` | External title. |
| `LEADERBOARDS-SCREEN.ITEM` | `string` | Any text | `''` | Item. |
| `LEADERBOARDS-SCREEN.COLUMNS` | `integer` | Any integer | `2` | Columns. |
| `LEADERBOARDS-SCREEN.CELL-WIDTH` | `integer` | Any integer | `200` | Cell width. |
| `LEADERBOARDS-SCREEN.BUTTONS` | `list` | A list of values | _list of 5 items_ | The buttons list. |

<details>
<summary>Default contents of <code>LEADERBOARDS-SCREEN.BUTTONS</code> (5 items)</summary>

```yaml
BUTTONS:
  - {ACTION: 'ultimatedonutsmp2:lb_category_money', LABEL: Richest Players}
  - {ACTION: 'ultimatedonutsmp2:lb_category_playtime', LABEL: Most Active}
  - {ACTION: 'ultimatedonutsmp2:lb_category_deaths', LABEL: Most Deaths}
  - {ACTION: 'ultimatedonutsmp2:lb_category_followers', LABEL: Most Followed}
  - {ACTION: 'ultimatedonutsmp2:leaderboards_more', LABEL: '&7More Lists'}
```

</details>

<details>
<summary>Default <code>LEADERBOARDS-SCREEN</code> block as shipped</summary>

```yaml
LEADERBOARDS-SCREEN:
  TITLE: "Leaderboards"
  EXTERNAL-TITLE: "Leaderboards"
  ITEM: ""
  COLUMNS: 2
  CELL-WIDTH: 200
  BUTTONS:
    - LABEL: "Richest Players"
      ACTION: "ultimatedonutsmp2:lb_category_money"
    - LABEL: "Most Active"
      ACTION: "ultimatedonutsmp2:lb_category_playtime"
    - LABEL: "Most Deaths"
      ACTION: "ultimatedonutsmp2:lb_category_deaths"
    - LABEL: "Most Followed"
      ACTION: "ultimatedonutsmp2:lb_category_followers"
    - LABEL: "&7More Lists"
      ACTION: "ultimatedonutsmp2:leaderboards_more"
```

</details>

---

## Section: `LEADERBOARDS-MORE-SCREEN`

The second page of the leaderboards. lb_category_ works with every name under TYPE-LABELS in the TOP-PLAYERS-MENU of menus.yml, in lower case.

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LEADERBOARDS-MORE-SCREEN.TITLE` | `string` | Any text | `More Leaderboards` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `LEADERBOARDS-MORE-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `More Leaderboards` | External title. |
| `LEADERBOARDS-MORE-SCREEN.ITEM` | `string` | Any text | `''` | Item. |
| `LEADERBOARDS-MORE-SCREEN.COLUMNS` | `integer` | Any integer | `2` | Columns. |
| `LEADERBOARDS-MORE-SCREEN.CELL-WIDTH` | `integer` | Any integer | `200` | Cell width. |
| `LEADERBOARDS-MORE-SCREEN.BUTTONS` | `list` | A list of values | _list of 6 items_ | The buttons list. |

<details>
<summary>Default contents of <code>LEADERBOARDS-MORE-SCREEN.BUTTONS</code> (6 items)</summary>

```yaml
BUTTONS:
  - {ACTION: 'ultimatedonutsmp2:lb_category_kills', LABEL: Top Fighters}
  - {ACTION: 'ultimatedonutsmp2:lb_category_shards', LABEL: Shard Collectors}
  - {ACTION: 'ultimatedonutsmp2:lb_category_blocksplaced', LABEL: Top Builders}
  - {ACTION: 'ultimatedonutsmp2:lb_category_blocksbroken', LABEL: Top Miners}
  - {ACTION: 'ultimatedonutsmp2:lb_category_mobskilled', LABEL: Top Mob Hunters}
  - {ACTION: 'ultimatedonutsmp2:leaderboards_menu', LABEL: '&7Back'}
```

</details>

<details>
<summary>Default <code>LEADERBOARDS-MORE-SCREEN</code> block as shipped</summary>

```yaml
# The second page of the leaderboards. lb_category_ works with every name under TYPE-LABELS in the
# TOP-PLAYERS-MENU of menus.yml, in lower case.
LEADERBOARDS-MORE-SCREEN:
  TITLE: "More Leaderboards"
  EXTERNAL-TITLE: "More Leaderboards"
  ITEM: ""
  COLUMNS: 2
  CELL-WIDTH: 200
  BUTTONS:
    - LABEL: "Top Fighters"
      ACTION: "ultimatedonutsmp2:lb_category_kills"
    - LABEL: "Shard Collectors"
      ACTION: "ultimatedonutsmp2:lb_category_shards"
    - LABEL: "Top Builders"
      ACTION: "ultimatedonutsmp2:lb_category_blocksplaced"
    - LABEL: "Top Miners"
      ACTION: "ultimatedonutsmp2:lb_category_blocksbroken"
    - LABEL: "Top Mob Hunters"
      ACTION: "ultimatedonutsmp2:lb_category_mobskilled"
    - LABEL: "&7Back"
      ACTION: "ultimatedonutsmp2:leaderboards_menu"
```

</details>

---

## Section: `LEADERBOARD-RANKING-SCREEN`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LEADERBOARD-RANKING-SCREEN.TITLE` | `string` | Any text | `Top %category%` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `LEADERBOARD-RANKING-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `Top %category%` | External title. |
| `LEADERBOARD-RANKING-SCREEN.ROW-FORMAT` | `string` | Any text | `%rank_color%#%rank% %skin% %name_color%%player% &8— %scor…` | %rank_color% is the color of the rank below. %name_color% is the same for the first three and white for the others. %score% is the value in white with a green $ if it is money, %value% has no color |
| `LEADERBOARD-RANKING-SCREEN.ROW-TOOLTIP` | `string` | Any text | `Open the profile` | Pointing at a row shows this, and a click opens the profile of the player. "" switches both off |
| `LEADERBOARD-RANKING-SCREEN.EMPTY-TEXT` | `string` | Any text | `&cNobody is on this list yet.` | Empty text. |
| `LEADERBOARD-RANKING-SCREEN.COLUMNS` | `integer` | Any integer | `1` | Columns. |
| `LEADERBOARD-RANKING-SCREEN.CELL-WIDTH` | `integer` | Any integer | `200` | Cell width. |
| `LEADERBOARD-RANKING-SCREEN.SHORT-BUTTONS` | `list` | A list of values | _list of 1 item_ | Shown on the top 10 view. |
| `LEADERBOARD-RANKING-SCREEN.FULL-BUTTONS` | `list` | A list of values | _list of 1 item_ | Shown on the expanded view. |
| `LEADERBOARD-RANKING-SCREEN.SHORT-LIMIT` | `integer` | Any integer | `10` | How many rows each view shows. |
| `LEADERBOARD-RANKING-SCREEN.FULL-LIMIT` | `integer` | Any integer | `200` | Full limit. |

<details>
<summary>Default contents of <code>LEADERBOARD-RANKING-SCREEN.SHORT-BUTTONS</code> (1 item)</summary>

```yaml
SHORT-BUTTONS:
  - {ACTION: 'ultimatedonutsmp2:lb_full_%category_lower%', LABEL: '&7Show the Whole List'}
```

</details>

<details>
<summary>Default contents of <code>LEADERBOARD-RANKING-SCREEN.FULL-BUTTONS</code> (1 item)</summary>

```yaml
FULL-BUTTONS:
  - {ACTION: 'ultimatedonutsmp2:lb_category_%category_lower%', LABEL: '&7Back'}
```

</details>

### `LEADERBOARD-RANKING-SCREEN.RANK-COLORS`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LEADERBOARD-RANKING-SCREEN.RANK-COLORS.FIRST` | `string` | Any text | `&#FFD700` | First. |
| `LEADERBOARD-RANKING-SCREEN.RANK-COLORS.SECOND` | `string` | Any text | `&#C0C0C0` | Second. |
| `LEADERBOARD-RANKING-SCREEN.RANK-COLORS.THIRD` | `string` | Any text | `&#CD7F32` | Third. |
| `LEADERBOARD-RANKING-SCREEN.RANK-COLORS.OTHERS` | `string` | Any text | `&#AAAAAA` | Others. |

<details>
<summary>Default <code>LEADERBOARD-RANKING-SCREEN</code> block as shipped</summary>

```yaml
LEADERBOARD-RANKING-SCREEN:
  TITLE: "Top %category%"
  EXTERNAL-TITLE: "Top %category%"
  # %rank_color% is the color of the rank below. %name_color% is the same for the first three and white
  # for the others. %score% is the value in white with a green $ if it is money, %value% has no color
  ROW-FORMAT: "%rank_color%#%rank% %skin% %name_color%%player% &8— %score%"
  # Pointing at a row shows this, and a click opens the profile of the player. "" switches both off
  ROW-TOOLTIP: "Open the profile"
  RANK-COLORS:
    FIRST: "&#FFD700"
    SECOND: "&#C0C0C0"
    THIRD: "&#CD7F32"
    OTHERS: "&#AAAAAA"
  EMPTY-TEXT: "&cNobody is on this list yet."
  COLUMNS: 1
  CELL-WIDTH: 200
  # Shown on the top 10 view.
  SHORT-BUTTONS:
    - LABEL: "&7Show the Whole List"
      ACTION: "ultimatedonutsmp2:lb_full_%category_lower%"
  # Shown on the expanded view.
  FULL-BUTTONS:
    - LABEL: "&7Back"
      ACTION: "ultimatedonutsmp2:lb_category_%category_lower%"
  # How many rows each view shows.
  SHORT-LIMIT: 10
  FULL-LIMIT: 200
```

</details>

---

## Section: `HOMES-SCREEN`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `HOMES-SCREEN.TITLE` | `string` | Any text | `Homes` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `HOMES-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `Homes` | External title. |
| `HOMES-SCREEN.ITEM` | `string` | Any text | `WHITE_BED` | Item. |
| `HOMES-SCREEN.COLUMNS` | `integer` | Any integer | `4` | Columns. |
| `HOMES-SCREEN.EXPANDED-COLUMNS` | `integer` | Any integer | `6` | Expanded columns. |
| `HOMES-SCREEN.CELL-WIDTH` | `integer` | Any integer | `65` | Cell width. |
| `HOMES-SCREEN.ROW-FORMAT` | `string` | Any text | `%icon% %name%` | %icon% is the whole icon tag for the home's icon: &lt;item:block/white_wool&gt; for a bed, &lt;head:entity/creeper/creeper&gt; for a creeper head. A material this server no longer knows leaves it blank, and the entry falls back to ROW-FORMAT-NO-ICON. |
| `HOMES-SCREEN.ROW-FORMAT-NO-ICON` | `string` | Any text | `%name%` | Row format no icon. |
| `HOMES-SCREEN.HOME-TOOLTIP` | `string` | Any text | `%name% Click to manage` | Home tooltip. |
| `HOMES-SCREEN.FREE-SLOT-LABEL` | `string` | Any text | `Set a Home` | Free slot label. |
| `HOMES-SCREEN.FREE-SLOT-TOOLTIP` | `string` | Any text | `Save this spot as a home` | Free slot tooltip. |
| `HOMES-SCREEN.TEAM-LABEL` | `string` | Any text | `Team Home` | Team label. |
| `HOMES-SCREEN.LOCKED-SLOT-LABEL` | `string` | Any text | `&cLocked` | Locked slot label. |
| `HOMES-SCREEN.LOCKED-SLOT-TOOLTIP` | `string` | Any text | `More homes come with Donut&#00A4FC+` | Locked slot tooltip. |
| `HOMES-SCREEN.LOCKED-SLOT-TOOLTIP-PLUS` | `string` | Any text | `More homes come with Donut&#00A4FC+` | Locked slot tooltip plus. |
| `HOMES-SCREEN.LOCKED-SLOT-TOOLTIP-PLUS-PLUS` | `string` | Any text | `More homes come with Donut&#00A4FC++` | Locked slot tooltip plus plus. |
| `HOMES-SCREEN.LOCKED-SLOT-TOOLTIP-PLUS-PLUS-PLUS` | `string` | Any text | `More homes come with Donut&#00A4FC+++` | Locked slot tooltip plus plus plus. |
| `HOMES-SCREEN.EXPAND-LABEL` | `string` | Any text | `+ More` | Expand label. |
| `HOMES-SCREEN.ASK-FOR-NAME` | `boolean` | `true`, `false` | `false` | A free slot saves the home at once, as "Home 1", "Home 2" and so on, and it can be renamed later. true asks for a name first, with the screen in HOME-NEW-SCREEN. |
| `HOMES-SCREEN.TOTAL-SLOTS` | `integer` | Any integer | `90` | Total slots. |
| `HOMES-SCREEN.TIERS` | `list` | A list of values | _list of 4 items_ | The tiers list. |

<details>
<summary>Default contents of <code>HOMES-SCREEN.TIERS</code> (4 items)</summary>

```yaml
TIERS:
  - 3
  - 9
  - 27
  - 90
```

</details>

<details>
<summary>Default <code>HOMES-SCREEN</code> block as shipped</summary>

```yaml
HOMES-SCREEN:
  TITLE: "Homes"
  EXTERNAL-TITLE: "Homes"
  ITEM: "WHITE_BED"
  COLUMNS: 4
  EXPANDED-COLUMNS: 6
  CELL-WIDTH: 65
  # %icon% is the whole icon tag for the home's icon: <item:block/white_wool> for a bed,
  # <head:entity/creeper/creeper> for a creeper head. A material this server no longer knows
  # leaves it blank, and the entry falls back to ROW-FORMAT-NO-ICON.
  ROW-FORMAT: "%icon% %name%"
  ROW-FORMAT-NO-ICON: "%name%"
  HOME-TOOLTIP: "%name%\nClick to manage"
  FREE-SLOT-LABEL: "Set a Home"
  FREE-SLOT-TOOLTIP: "Save this spot as a home"
  TEAM-LABEL: "Team Home"
  LOCKED-SLOT-LABEL: "&cLocked"
  LOCKED-SLOT-TOOLTIP: "More homes come with Donut&#00A4FC+"
  LOCKED-SLOT-TOOLTIP-PLUS: "More homes come with Donut&#00A4FC+"
  LOCKED-SLOT-TOOLTIP-PLUS-PLUS: "More homes come with Donut&#00A4FC++"
  LOCKED-SLOT-TOOLTIP-PLUS-PLUS-PLUS: "More homes come with Donut&#00A4FC+++"
  EXPAND-LABEL: "+ More"
  # A free slot saves the home at once, as "Home 1", "Home 2" and so on, and it can be renamed later.
  # true asks for a name first, with the screen in HOME-NEW-SCREEN.
  ASK-FOR-NAME: false
  TOTAL-SLOTS: 90
  TIERS:
    - 3
    - 9
    - 27
    - 90
```

</details>

---

## Section: `HOME-NEW-SCREEN`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `HOME-NEW-SCREEN.TITLE` | `string` | Any text | `Save a Home Here` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `HOME-NEW-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `Save a Home Here` | External title. |
| `HOME-NEW-SCREEN.ITEM` | `string` | Any text | `WHITE_BED` | Item. |
| `HOME-NEW-SCREEN.INPUTS` | `list` | A list of values | _list of 1 item_ | The inputs list. |
| `HOME-NEW-SCREEN.BUTTONS` | `list` | A list of values | _list of 2 items_ | The buttons list. |

<details>
<summary>Default contents of <code>HOME-NEW-SCREEN.INPUTS</code> (1 item)</summary>

```yaml
INPUTS:
  - {ID: home_name, LABEL: What to call it, MAX-LENGTH: 16, WIDTH: 200}
```

</details>

<details>
<summary>Default contents of <code>HOME-NEW-SCREEN.BUTTONS</code> (2 items)</summary>

```yaml
BUTTONS:
  - {ACTION: 'ultimatedonutsmp2:execute_create_home', LABEL: '&#00FC00Save It'}
  - {ACTION: 'ultimatedonutsmp2:homes_menu', LABEL: Cancel}
```

</details>

<details>
<summary>Default <code>HOME-NEW-SCREEN</code> block as shipped</summary>

```yaml
HOME-NEW-SCREEN:
  TITLE: "Save a Home Here"
  EXTERNAL-TITLE: "Save a Home Here"
  ITEM: "WHITE_BED"
  INPUTS:
    - ID: "home_name"
      LABEL: "What to call it"
      WIDTH: 200
      MAX-LENGTH: 16
  BUTTONS:
    - LABEL: "&#00FC00Save It"
      ACTION: "ultimatedonutsmp2:execute_create_home"
    - LABEL: "Cancel"
      ACTION: "ultimatedonutsmp2:homes_menu"
```

</details>

---

## Section: `HOME-OPTIONS-SCREEN`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `HOME-OPTIONS-SCREEN.TITLE` | `string` | Any text | `%name%` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `HOME-OPTIONS-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `%name%` | External title. |
| `HOME-OPTIONS-SCREEN.COLUMNS` | `integer` | Any integer | `2` | Columns. |
| `HOME-OPTIONS-SCREEN.CELL-WIDTH` | `integer` | Any integer | `150` | Cell width. |
| `HOME-OPTIONS-SCREEN.BUTTONS` | `list` | A list of values | _list of 5 items_ | The buttons list. |

<details>
<summary>Default contents of <code>HOME-OPTIONS-SCREEN.BUTTONS</code> (5 items)</summary>

```yaml
BUTTONS:
  - {ACTION: 'ultimatedonutsmp2:teleport_home_%slot%', LABEL: Teleport}
  - {ACTION: 'ultimatedonutsmp2:change_icon_prompt_%slot%', LABEL: Pick an Icon}
  - {ACTION: 'ultimatedonutsmp2:rename_home_prompt_%slot%', LABEL: Rename}
  - {ACTION: 'ultimatedonutsmp2:delete_home_prompt_%slot%', LABEL: '&cDelete'}
  - {ACTION: 'ultimatedonutsmp2:homes_menu', LABEL: Back}
```

</details>

<details>
<summary>Default <code>HOME-OPTIONS-SCREEN</code> block as shipped</summary>

```yaml
HOME-OPTIONS-SCREEN:
  TITLE: "%name%"
  EXTERNAL-TITLE: "%name%"
  COLUMNS: 2
  CELL-WIDTH: 150
  BUTTONS:
    - LABEL: "Teleport"
      ACTION: "ultimatedonutsmp2:teleport_home_%slot%"
    - LABEL: "Pick an Icon"
      ACTION: "ultimatedonutsmp2:change_icon_prompt_%slot%"
    - LABEL: "Rename"
      ACTION: "ultimatedonutsmp2:rename_home_prompt_%slot%"
    - LABEL: "&cDelete"
      ACTION: "ultimatedonutsmp2:delete_home_prompt_%slot%"
    - LABEL: "Back"
      ACTION: "ultimatedonutsmp2:homes_menu"
```

</details>

---

## Section: `HOME-ICON-SCREEN`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `HOME-ICON-SCREEN.TITLE` | `string` | Any text | `Icon for This Home` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `HOME-ICON-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `Icon for This Home` | External title. |
| `HOME-ICON-SCREEN.QUERY-LABEL` | `string` | Any text | `Search` | Query label. |
| `HOME-ICON-SCREEN.LOOKUP-LABEL` | `string` | Any text | `Search` | Lookup label. |
| `HOME-ICON-SCREEN.RESET-LABEL` | `string` | Any text | `Usual Icon` | Reset label. |
| `HOME-ICON-SCREEN.RETURN-LABEL` | `string` | Any text | `Back` | Return label. |
| `HOME-ICON-SCREEN.CELL-WIDTH` | `integer` | Any integer | `96` | CELL-WIDTH sizes the three controls above the results; the results themselves are wider so the longest item names still fit on one line. |
| `HOME-ICON-SCREEN.RESULT-WIDTH` | `integer` | Any integer | `128` | Result width. |
| `HOME-ICON-SCREEN.COLUMNS` | `integer` | Any integer | `4` | Columns. |
| `HOME-ICON-SCREEN.MAX-RESULTS` | `integer` | Any integer | `2000` | Icon results shown per search. The default lists every item and lets the client scroll. Bedrock players get 50 at most, because a longer list freezes their client. |

<details>
<summary>Default <code>HOME-ICON-SCREEN</code> block as shipped</summary>

```yaml
HOME-ICON-SCREEN:
  TITLE: "Icon for This Home"
  EXTERNAL-TITLE: "Icon for This Home"
  QUERY-LABEL: "Search"
  LOOKUP-LABEL: "Search"
  RESET-LABEL: "Usual Icon"
  RETURN-LABEL: "Back"
  # CELL-WIDTH sizes the three controls above the results; the results themselves are wider so
  # the longest item names still fit on one line.
  CELL-WIDTH: 96
  RESULT-WIDTH: 128
  COLUMNS: 4
  # Icon results shown per search. The default lists every item and lets the client scroll.
  # Bedrock players get 50 at most, because a longer list freezes their client.
  MAX-RESULTS: 2000
```

</details>

---

## Section: `HOME-RENAME-SCREEN`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `HOME-RENAME-SCREEN.TITLE` | `string` | Any text | `Rename` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `HOME-RENAME-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `Rename` | External title. |
| `HOME-RENAME-SCREEN.ITEM` | `string` | Any text | `''` | Item. |
| `HOME-RENAME-SCREEN.INPUTS` | `list` | A list of values | _list of 1 item_ | The inputs list. |
| `HOME-RENAME-SCREEN.BUTTONS` | `list` | A list of values | _list of 2 items_ | The buttons list. |

<details>
<summary>Default contents of <code>HOME-RENAME-SCREEN.INPUTS</code> (1 item)</summary>

```yaml
INPUTS:
  - {ID: new_name, LABEL: What to call it now, MAX-LENGTH: 16, WIDTH: 200}
```

</details>

<details>
<summary>Default contents of <code>HOME-RENAME-SCREEN.BUTTONS</code> (2 items)</summary>

```yaml
BUTTONS:
  - {ACTION: 'ultimatedonutsmp2:execute_rename_home_%slot%', LABEL: Save}
  - {ACTION: 'ultimatedonutsmp2:manage_home_%slot%', LABEL: Cancel}
```

</details>

<details>
<summary>Default <code>HOME-RENAME-SCREEN</code> block as shipped</summary>

```yaml
HOME-RENAME-SCREEN:
  TITLE: "Rename"
  EXTERNAL-TITLE: "Rename"
  ITEM: ""
  INPUTS:
    - ID: "new_name"
      LABEL: "What to call it now"
      WIDTH: 200
      MAX-LENGTH: 16
  BUTTONS:
    - LABEL: "Save"
      ACTION: "ultimatedonutsmp2:execute_rename_home_%slot%"
    - LABEL: "Cancel"
      ACTION: "ultimatedonutsmp2:manage_home_%slot%"
```

</details>

---

## Section: `HOME-DELETE-SCREEN`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `HOME-DELETE-SCREEN.TITLE` | `string` | Any text | `&cDelete %name%?` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `HOME-DELETE-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `&cDelete %name%?` | External title. |
| `HOME-DELETE-SCREEN.ITEM` | `string` | Any text | `''` | Item. |
| `HOME-DELETE-SCREEN.COLUMNS` | `integer` | Any integer | `2` | Columns. |
| `HOME-DELETE-SCREEN.CELL-WIDTH` | `integer` | Any integer | `100` | Cell width. |
| `HOME-DELETE-SCREEN.BUTTONS` | `list` | A list of values | _list of 2 items_ | The buttons list. |

<details>
<summary>Default contents of <code>HOME-DELETE-SCREEN.BUTTONS</code> (2 items)</summary>

```yaml
BUTTONS:
  - {ACTION: 'ultimatedonutsmp2:manage_home_%slot%', LABEL: Cancel}
  - {ACTION: 'ultimatedonutsmp2:execute_delete_home_%slot%', LABEL: '&cDelete'}
```

</details>

<details>
<summary>Default <code>HOME-DELETE-SCREEN</code> block as shipped</summary>

```yaml
HOME-DELETE-SCREEN:
  TITLE: "&cDelete %name%?"
  EXTERNAL-TITLE: "&cDelete %name%?"
  ITEM: ""
  COLUMNS: 2
  CELL-WIDTH: 100
  BUTTONS:
    - LABEL: "Cancel"
      ACTION: "ultimatedonutsmp2:manage_home_%slot%"
    - LABEL: "&cDelete"
      ACTION: "ultimatedonutsmp2:execute_delete_home_%slot%"
```

</details>

---

## Section: `STATS-PLAYERS-SCREEN`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `STATS-PLAYERS-SCREEN.TITLE` | `string` | Any text | `Player Stats` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `STATS-PLAYERS-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `Player Stats` | External title. |
| `STATS-PLAYERS-SCREEN.DESCRIPTION` | `string` | Any text | `&7Whose stats do you want to see?` | Description. |
| `STATS-PLAYERS-SCREEN.AFTER-ACTION` | `string` | Any text | `NONE` | After action. |
| `STATS-PLAYERS-SCREEN.COLUMNS` | `integer` | Any integer | `2` | Columns. |
| `STATS-PLAYERS-SCREEN.CELL-WIDTH` | `integer` | Any integer | `150` | Cell width. |
| `STATS-PLAYERS-SCREEN.FIND-WIDTH` | `integer` | Any integer | `150` | Find width. |
| `STATS-PLAYERS-SCREEN.LIST-SIZE` | `integer` | Any integer | `8` | How many player buttons sit in the grid before the Add button. Self, pinned names, incoming follow requests, people the player follows, then other online players fill it. |
| `STATS-PLAYERS-SCREEN.FIND-LABEL` | `string` | Any text | `&7+ Somebody Else` | Find label. |
| `STATS-PLAYERS-SCREEN.YOU-TOOLTIP` | `string` | Any text | `You` | You tooltip. |
| `STATS-PLAYERS-SCREEN.RECOMMENDED-TOOLTIP` | `string` | Any text | `Recommended` | Recommended tooltip. |
| `STATS-PLAYERS-SCREEN.REQUEST-TOOLTIP` | `string` | Any text | `Sent you a request %time% ago` | Request tooltip. |
| `STATS-PLAYERS-SCREEN.RETURN-LABEL` | `string` | Any text | `''` | Leave blank: the reference has no Back on this screen. Escape still closes it. |
| `STATS-PLAYERS-SCREEN.RETURN-ACTION` | `string` | Any text | `ultimatedonutsmp2:main_menu` | Return action. |
| `STATS-PLAYERS-SCREEN.EMPTY-TEXT` | `string` | Any text | `&7Nobody on your list yet.` | Empty text. |

<details>
<summary>Default <code>STATS-PLAYERS-SCREEN</code> block as shipped</summary>

```yaml
STATS-PLAYERS-SCREEN:
  TITLE: "Player Stats"
  EXTERNAL-TITLE: "Player Stats"
  DESCRIPTION: "&7Whose stats do you want to see?"
  AFTER-ACTION: NONE
  COLUMNS: 2
  CELL-WIDTH: 150
  FIND-WIDTH: 150
  # How many player buttons sit in the grid before the Add button. Self, pinned names,
  # incoming follow requests, people the player follows, then other online players fill it.
  LIST-SIZE: 8
  FIND-LABEL: "&7+ Somebody Else"
  YOU-TOOLTIP: "You"
  RECOMMENDED-TOOLTIP: "Recommended"
  REQUEST-TOOLTIP: "Sent you a request %time% ago"
  # Leave blank: the reference has no Back on this screen. Escape still closes it.
  RETURN-LABEL: ""
  RETURN-ACTION: "ultimatedonutsmp2:main_menu"
  EMPTY-TEXT: "&7Nobody on your list yet."
```

</details>

---

## Section: `STATS-FIND-SCREEN`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `STATS-FIND-SCREEN.TITLE` | `string` | Any text | `Find a Player` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `STATS-FIND-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `Find a Player` | External title. |
| `STATS-FIND-SCREEN.AFTER-ACTION` | `string` | Any text | `NONE` | After action. |
| `STATS-FIND-SCREEN.DESCRIPTION` | `string` | Any text | `Write a name and it joins your stats list.` | Description. |
| `STATS-FIND-SCREEN.CELL-WIDTH` | `integer` | Any integer | `250` | Cell width. |
| `STATS-FIND-SCREEN.INPUTS` | `list` | A list of values | _list of 1 item_ | The inputs list. |
| `STATS-FIND-SCREEN.BUTTONS` | `list` | A list of values | _list of 2 items_ | The buttons list. |

<details>
<summary>Default contents of <code>STATS-FIND-SCREEN.INPUTS</code> (1 item)</summary>

```yaml
INPUTS:
  - {ID: player_name, LABEL: Player Name, MAX-LENGTH: 16, WIDTH: 250}
```

</details>

<details>
<summary>Default contents of <code>STATS-FIND-SCREEN.BUTTONS</code> (2 items)</summary>

```yaml
BUTTONS:
  - {ACTION: 'ultimatedonutsmp2:execute_add_stats_player', LABEL: '&#00FC00Put on the List'}
  - {ACTION: 'ultimatedonutsmp2:stats_menu', LABEL: Back}
```

</details>

<details>
<summary>Default <code>STATS-FIND-SCREEN</code> block as shipped</summary>

```yaml
STATS-FIND-SCREEN:
  TITLE: "Find a Player"
  EXTERNAL-TITLE: "Find a Player"
  AFTER-ACTION: NONE
  DESCRIPTION: "Write a name and it joins your stats list."
  CELL-WIDTH: 250
  INPUTS:
    - ID: "player_name"
      LABEL: "Player Name"
      WIDTH: 250
      MAX-LENGTH: 16
  BUTTONS:
    - LABEL: "&#00FC00Put on the List"
      ACTION: "ultimatedonutsmp2:execute_add_stats_player"
    - LABEL: "Back"
      ACTION: "ultimatedonutsmp2:stats_menu"
```

</details>

---

## Section: `STATS-PROFILE-SCREEN`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `STATS-PROFILE-SCREEN.TITLE` | `string` | Any text | `%player%` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `STATS-PROFILE-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `%player%` | External title. |
| `STATS-PROFILE-SCREEN.AFTER-ACTION` | `string` | Any text | `NONE` | After action. |
| `STATS-PROFILE-SCREEN.COLUMNS` | `integer` | Any integer | `1` | Columns. |
| `STATS-PROFILE-SCREEN.CELL-WIDTH` | `integer` | Any integer | `200` | Cell width. |
| `STATS-PROFILE-SCREEN.ONLINE-ITEM` | `string` | Any text | `LIME_CONCRETE` | The banner is the player's current head (SkinsRestorer included). These materials are only used when that head cannot be built. |
| `STATS-PROFILE-SCREEN.OFFLINE-ITEM` | `string` | Any text | `GRAY_CONCRETE` | Offline item. |
| `STATS-PROFILE-SCREEN.STAT-LINES` | `list` | A list of values | _list of 5 items_ | The stat lines list. |
| `STATS-PROFILE-SCREEN.BUTTONS` | `list` | A list of values | _list of 2 items_ | The buttons list. |

<details>
<summary>Default contents of <code>STATS-PROFILE-SCREEN.STAT-LINES</code> (5 items)</summary>

```yaml
STAT-LINES:
  - '&7Balance: &#00FC00$ &f%money%'
  - '&7Played: &f%playtime%'
  - '&7Kills: &f%kills%'
  - '&7Deaths: &f%deaths%'
  - '&7Followers: &f%followers%'
```

</details>

<details>
<summary>Default contents of <code>STATS-PROFILE-SCREEN.BUTTONS</code> (2 items)</summary>

```yaml
BUTTONS:
  - {ACTION: 'ultimatedonutsmp2:stats_view_full_%player_uuid%', LABEL: Open the Whole
    Profile}
  - {ACTION: 'ultimatedonutsmp2:stats_menu', LABEL: '&7Back'}
```

</details>

<details>
<summary>Default <code>STATS-PROFILE-SCREEN</code> block as shipped</summary>

```yaml
STATS-PROFILE-SCREEN:
  TITLE: "%player%"
  EXTERNAL-TITLE: "%player%"
  AFTER-ACTION: NONE
  COLUMNS: 1
  CELL-WIDTH: 200
  # The banner is the player's current head (SkinsRestorer included). These materials are
  # only used when that head cannot be built.
  ONLINE-ITEM: "LIME_CONCRETE"
  OFFLINE-ITEM: "GRAY_CONCRETE"
  STAT-LINES:
    - "&7Balance: &#00FC00$ &f%money%"
    - "&7Played: &f%playtime%"
    - "&7Kills: &f%kills%"
    - "&7Deaths: &f%deaths%"
    - "&7Followers: &f%followers%"
  BUTTONS:
    - LABEL: "Open the Whole Profile"
      ACTION: "ultimatedonutsmp2:stats_view_full_%player_uuid%"
    - LABEL: "&7Back"
      ACTION: "ultimatedonutsmp2:stats_menu"
```

</details>

---

## Section: `TELEPORT-SCREEN`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `TELEPORT-SCREEN.TITLE` | `string` | Any text | `Teleport` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `TELEPORT-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `Teleport` | External title. |
| `TELEPORT-SCREEN.DESCRIPTION` | `string` | Any text | `&7Go somewhere random, or click a player` | Description. |
| `TELEPORT-SCREEN.RANDOM-TELEPORT` | `boolean` | `true`, `false` | `true` | The buttons for /rtp and for the RTP queue above the players |
| `TELEPORT-SCREEN.RTP-LABEL` | `string` | Any text | `RTP` | Rtp label. |
| `TELEPORT-SCREEN.RTP-QUEUE-LABEL` | `string` | Any text | `RTP Queue` | Rtp queue label. |
| `TELEPORT-SCREEN.LIST-SIZE` | `integer` | Any integer | `24` | How many players the list offers: those picked before, then followed ones, then everybody online, on this server first and then on the others of the network. |
| `TELEPORT-SCREEN.COLUMNS` | `integer` | Any integer | `2` | Columns. |
| `TELEPORT-SCREEN.CELL-WIDTH` | `integer` | Any integer | `150` | Cell width. |
| `TELEPORT-SCREEN.FIND-LABEL` | `string` | Any text | `&7+ Somebody Else` | Find label. |
| `TELEPORT-SCREEN.FIND-TOOLTIP` | `string` | Any text | `Type a player name to add` | Find tooltip. |
| `TELEPORT-SCREEN.FIND-WIDTH` | `integer` | Any integer | `150` | Find width. |
| `TELEPORT-SCREEN.RETURN-LABEL` | `string` | Any text | `''` | Return label. |
| `TELEPORT-SCREEN.EMPTY-TEXT` | `string` | Any text | `&7Nobody on your list yet.` | Empty text. |

<details>
<summary>Default <code>TELEPORT-SCREEN</code> block as shipped</summary>

```yaml
TELEPORT-SCREEN:
  TITLE: "Teleport"
  EXTERNAL-TITLE: "Teleport"
  DESCRIPTION: "&7Go somewhere random, or click a player"
  # The buttons for /rtp and for the RTP queue above the players
  RANDOM-TELEPORT: true
  RTP-LABEL: "RTP"
  RTP-QUEUE-LABEL: "RTP Queue"
  # How many players the list offers: those picked before, then followed ones, then everybody online,
  # on this server first and then on the others of the network.
  LIST-SIZE: 24
  COLUMNS: 2
  CELL-WIDTH: 150
  FIND-LABEL: "&7+ Somebody Else"
  FIND-TOOLTIP: "Type a player name to add"
  FIND-WIDTH: 150
  RETURN-LABEL: ""
  EMPTY-TEXT: "&7Nobody on your list yet."
```

</details>

---

## Section: `TELEPORT-FIND-SCREEN`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `TELEPORT-FIND-SCREEN.TITLE` | `string` | Any text | `Find a Player` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `TELEPORT-FIND-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `Find a Player` | External title. |
| `TELEPORT-FIND-SCREEN.DESCRIPTION` | `string` | Any text | `Write a name and it joins your teleport list.` | Description. |
| `TELEPORT-FIND-SCREEN.INPUTS` | `list` | A list of values | _list of 1 item_ | The inputs list. |
| `TELEPORT-FIND-SCREEN.BUTTONS` | `list` | A list of values | _list of 2 items_ | The buttons list. |

<details>
<summary>Default contents of <code>TELEPORT-FIND-SCREEN.INPUTS</code> (1 item)</summary>

```yaml
INPUTS:
  - {ID: player_name, LABEL: Player Name, MAX-LENGTH: 16, WIDTH: 200}
```

</details>

<details>
<summary>Default contents of <code>TELEPORT-FIND-SCREEN.BUTTONS</code> (2 items)</summary>

```yaml
BUTTONS:
  - {ACTION: 'ultimatedonutsmp2:execute_add_tpa_player', LABEL: '&#00FC00Put on the List'}
  - {ACTION: 'ultimatedonutsmp2:tpa', LABEL: Back}
```

</details>

<details>
<summary>Default <code>TELEPORT-FIND-SCREEN</code> block as shipped</summary>

```yaml
TELEPORT-FIND-SCREEN:
  TITLE: "Find a Player"
  EXTERNAL-TITLE: "Find a Player"
  DESCRIPTION: "Write a name and it joins your teleport list."
  INPUTS:
    - ID: "player_name"
      LABEL: "Player Name"
      WIDTH: 200
      MAX-LENGTH: 16
  BUTTONS:
    - LABEL: "&#00FC00Put on the List"
      ACTION: "ultimatedonutsmp2:execute_add_tpa_player"
    - LABEL: "Back"
      ACTION: "ultimatedonutsmp2:tpa"
```

</details>

---

## Section: `TELEPORT-CHOICE-SCREEN`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `TELEPORT-CHOICE-SCREEN.TITLE` | `string` | Any text | `Teleport with %target%?` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `TELEPORT-CHOICE-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `Teleport with %target%?` | External title. |
| `TELEPORT-CHOICE-SCREEN.COLUMNS` | `integer` | Any integer | `1` | Columns. |
| `TELEPORT-CHOICE-SCREEN.CELL-WIDTH` | `integer` | Any integer | `150` | Cell width. |
| `TELEPORT-CHOICE-SCREEN.TELEPORT-TO-LABEL` | `string` | Any text | `Teleport to` | Teleport to label. |
| `TELEPORT-CHOICE-SCREEN.TELEPORT-HERE-LABEL` | `string` | Any text | `Teleport here` | Teleport here label. |
| `TELEPORT-CHOICE-SCREEN.RETURN-LABEL` | `string` | Any text | `Back` | Return label. |

<details>
<summary>Default <code>TELEPORT-CHOICE-SCREEN</code> block as shipped</summary>

```yaml
TELEPORT-CHOICE-SCREEN:
  TITLE: "Teleport with %target%?"
  EXTERNAL-TITLE: "Teleport with %target%?"
  COLUMNS: 1
  CELL-WIDTH: 150
  TELEPORT-TO-LABEL: "Teleport to"
  TELEPORT-HERE-LABEL: "Teleport here"
  RETURN-LABEL: "Back"
```

</details>

---

## Section: `FRIENDS-SCREEN`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `FRIENDS-SCREEN.TITLE` | `string` | Any text | `Friends: {friends} mutual, {following} followed` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `FRIENDS-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `Friends: {friends} mutual, {following} followed` | External title. |
| `FRIENDS-SCREEN.SHORT-WHEN-EMPTY` | `boolean` | `true`, `false` | `true` | Without a single friend there is nothing to search. The screen is one row then: the filter, EMPTY-ALL and the button to follow somebody |
| `FRIENDS-SCREEN.TITLE-EMPTY` | `string` | Any text | `Friends` | Title empty. |
| `FRIENDS-SCREEN.AFTER-ACTION` | `string` | Any text | `NONE` | After action. |
| `FRIENDS-SCREEN.COLUMNS` | `integer` | Any integer | `3` | Columns. |
| `FRIENDS-SCREEN.VIEW-WIDTH` | `integer` | Any integer | `90` | View width. |
| `FRIENDS-SCREEN.LOOKUP-WIDTH` | `integer` | Any integer | `90` | Lookup width. |
| `FRIENDS-SCREEN.ENTRY-WIDTH` | `integer` | Any integer | `120` | Entry width. |
| `FRIENDS-SCREEN.ADD-FOLLOW-WIDTH` | `integer` | Any integer | `120` | Add follow width. |
| `FRIENDS-SCREEN.VIEW-LABEL` | `string` | Any text | `Filter` | View label. |
| `FRIENDS-SCREEN.LOOKUP-LABEL` | `string` | Any text | `Search` | Lookup label. |
| `FRIENDS-SCREEN.ADD-FOLLOW-LABEL` | `string` | Any text | `&#00FC00+ Follow Somebody` | Add follow label. |
| `FRIENDS-SCREEN.ADD-FOLLOW-TOOLTIP` | `string` | Any text | `&7Search for a player to follow` | Add follow tooltip. |
| `FRIENDS-SCREEN.RETURN-LABEL` | `string` | Any text | `''` | The reference has no Back on this screen. Escape still closes it. |
| `FRIENDS-SCREEN.RETURN-ACTION` | `string` | Any text | `ultimatedonutsmp2:main_menu` | Return action. |
| `FRIENDS-SCREEN.EMPTY-ALL` | `string` | Any text | `&7Nobody here yet` | Empty all. |
| `FRIENDS-SCREEN.EMPTY-FRIENDS` | `string` | Any text | `&7No friends` | Empty friends. |
| `FRIENDS-SCREEN.EMPTY-FOLLOWING` | `string` | Any text | `&7No following` | Empty following. |
| `FRIENDS-SCREEN.EMPTY-FOLLOWERS` | `string` | Any text | `&7No followers` | Empty followers. |
| `FRIENDS-SCREEN.EMPTY-SEARCH` | `string` | Any text | `&7No match found` | Empty search. |
| `FRIENDS-SCREEN.LOOKUP-TOOLTIP` | `string` | Any text | `&7Start a search` | Lookup tooltip. |
| `FRIENDS-SCREEN.LOOKUP-ACTIVE-TOOLTIP` | `string` | Any text | `&7Looking for: &f%query% &7Start a new search` | Lookup active tooltip. |
| `FRIENDS-SCREEN.VIEW-TOOLTIP` | `string` | Any text | `&7Next option %all% %friends% %following% %followers%` | View tooltip. |
| `FRIENDS-SCREEN.CURRENT-VIEW-FORMAT` | `string` | Any text | `&f- %label%` | Current view format. |
| `FRIENDS-SCREEN.OTHER-VIEW-FORMAT` | `string` | Any text | `&7%label%` | Other view format. |

### `FRIENDS-SCREEN.VIEW-NAMES`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `FRIENDS-SCREEN.VIEW-NAMES.ALL` | `string` | Any text | `All` | All. |
| `FRIENDS-SCREEN.VIEW-NAMES.FRIENDS` | `string` | Any text | `Friends` | Friends. |
| `FRIENDS-SCREEN.VIEW-NAMES.FOLLOWING` | `string` | Any text | `Following` | Following. |
| `FRIENDS-SCREEN.VIEW-NAMES.FOLLOWERS` | `string` | Any text | `Followers` | Followers. |

### `FRIENDS-SCREEN.RELATION-HINTS`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `FRIENDS-SCREEN.RELATION-HINTS.FRIENDS` | `string` | Any text | `&fFriends` | Friends. |
| `FRIENDS-SCREEN.RELATION-HINTS.FOLLOWING` | `string` | Any text | `&fFollowing` | Following. |
| `FRIENDS-SCREEN.RELATION-HINTS.FOLLOWERS` | `string` | Any text | `&fIs following you` | Followers. |
| `FRIENDS-SCREEN.RELATION-HINTS.ONLINE` | `string` | Any text | `&#00FC00Online` | Online. |
| `FRIENDS-SCREEN.RELATION-HINTS.OFFLINE` | `string` | Any text | `&7Offline` | Offline. |
| `FRIENDS-SCREEN.RELATION-HINTS.EDIT-HINT` | `string` | Any text | `&7Open this player` | Edit hint. |
| `FRIENDS-SCREEN.RELATION-HINTS.FOLLOW-HINT` | `string` | Any text | `&7Follow this player` | Follow hint. |

<details>
<summary>Default <code>FRIENDS-SCREEN</code> block as shipped</summary>

```yaml
FRIENDS-SCREEN:
  TITLE: "Friends: {friends} mutual, {following} followed"
  EXTERNAL-TITLE: "Friends: {friends} mutual, {following} followed"
  # Without a single friend there is nothing to search. The screen is one row then: the filter,
  # EMPTY-ALL and the button to follow somebody
  SHORT-WHEN-EMPTY: true
  TITLE-EMPTY: "Friends"
  AFTER-ACTION: NONE
  COLUMNS: 3
  VIEW-WIDTH: 90
  LOOKUP-WIDTH: 90
  ENTRY-WIDTH: 120
  ADD-FOLLOW-WIDTH: 120
  VIEW-LABEL: "Filter"
  LOOKUP-LABEL: "Search"
  ADD-FOLLOW-LABEL: "&#00FC00+ Follow Somebody"
  ADD-FOLLOW-TOOLTIP: "&7Search for a player to follow"
  # The reference has no Back on this screen. Escape still closes it.
  RETURN-LABEL: ""
  RETURN-ACTION: "ultimatedonutsmp2:main_menu"
  EMPTY-ALL: "&7Nobody here yet"
  EMPTY-FRIENDS: "&7No friends"
  EMPTY-FOLLOWING: "&7No following"
  EMPTY-FOLLOWERS: "&7No followers"
  EMPTY-SEARCH: "&7No match found"
  LOOKUP-TOOLTIP: "&7Start a search"
  LOOKUP-ACTIVE-TOOLTIP: "&7Looking for: &f%query%\n&7Start a new search"
  VIEW-TOOLTIP: "&7Next option\n%all%\n%friends%\n%following%\n%followers%"
  CURRENT-VIEW-FORMAT: "&f- %label%"
  OTHER-VIEW-FORMAT: "&7%label%"
  VIEW-NAMES:
    ALL: "All"
    FRIENDS: "Friends"
    FOLLOWING: "Following"
    FOLLOWERS: "Followers"
  RELATION-HINTS:
    FRIENDS: "&fFriends"
    FOLLOWING: "&fFollowing"
    FOLLOWERS: "&fIs following you"
    ONLINE: "&#00FC00Online"
    OFFLINE: "&7Offline"
    EDIT-HINT: "&7Open this player"
    FOLLOW-HINT: "&7Follow this player"
```

</details>

---

## Section: `FRIENDS-LOOKUP-SCREEN`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `FRIENDS-LOOKUP-SCREEN.TITLE` | `string` | Any text | `Look Up a Friend` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `FRIENDS-LOOKUP-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `Look Up a Friend` | External title. |
| `FRIENDS-LOOKUP-SCREEN.AFTER-ACTION` | `string` | Any text | `NONE` | After action. |
| `FRIENDS-LOOKUP-SCREEN.COLUMNS` | `integer` | Any integer | `1` | Columns. |
| `FRIENDS-LOOKUP-SCREEN.DESCRIPTION` | `string` | Any text | `Type a name to search your friends` | Description. |
| `FRIENDS-LOOKUP-SCREEN.INPUTS` | `list` | A list of values | _list of 1 item_ | The inputs list. |
| `FRIENDS-LOOKUP-SCREEN.BUTTONS` | `list` | A list of values | _list of 2 items_ | The buttons list. |

<details>
<summary>Default contents of <code>FRIENDS-LOOKUP-SCREEN.INPUTS</code> (1 item)</summary>

```yaml
INPUTS:
  - {ID: player_name, LABEL: Player Name, MAX-LENGTH: 16, WIDTH: 200}
```

</details>

<details>
<summary>Default contents of <code>FRIENDS-LOOKUP-SCREEN.BUTTONS</code> (2 items)</summary>

```yaml
BUTTONS:
  - {ACTION: 'ultimatedonutsmp2:execute_friends_search', LABEL: '&#00FC00Search'}
  - {ACTION: 'ultimatedonutsmp2:friends', LABEL: Back}
```

</details>

<details>
<summary>Default <code>FRIENDS-LOOKUP-SCREEN</code> block as shipped</summary>

```yaml
FRIENDS-LOOKUP-SCREEN:
  TITLE: "Look Up a Friend"
  EXTERNAL-TITLE: "Look Up a Friend"
  AFTER-ACTION: NONE
  COLUMNS: 1
  DESCRIPTION: "Type a name to search your friends"
  INPUTS:
    - ID: "player_name"
      LABEL: "Player Name"
      WIDTH: 200
      MAX-LENGTH: 16
  BUTTONS:
    - LABEL: "&#00FC00Search"
      ACTION: "ultimatedonutsmp2:execute_friends_search"
    - LABEL: "Back"
      ACTION: "ultimatedonutsmp2:friends"
```

</details>

---

## Section: `FOLLOW-FIND-SCREEN`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `FOLLOW-FIND-SCREEN.TITLE` | `string` | Any text | `Follow Somebody` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `FOLLOW-FIND-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `Follow Somebody` | External title. |
| `FOLLOW-FIND-SCREEN.AFTER-ACTION` | `string` | Any text | `NONE` | After action. |
| `FOLLOW-FIND-SCREEN.COLUMNS` | `integer` | Any integer | `1` | Columns. |
| `FOLLOW-FIND-SCREEN.DESCRIPTION` | `string` | Any text | `Type a name to search` | Description. |
| `FOLLOW-FIND-SCREEN.INPUTS` | `list` | A list of values | _list of 1 item_ | The inputs list. |
| `FOLLOW-FIND-SCREEN.BUTTONS` | `list` | A list of values | _list of 2 items_ | The buttons list. |

<details>
<summary>Default contents of <code>FOLLOW-FIND-SCREEN.INPUTS</code> (1 item)</summary>

```yaml
INPUTS:
  - {ID: player_name, LABEL: Player Name, MAX-LENGTH: 16, WIDTH: 200}
```

</details>

<details>
<summary>Default contents of <code>FOLLOW-FIND-SCREEN.BUTTONS</code> (2 items)</summary>

```yaml
BUTTONS:
  - {ACTION: 'ultimatedonutsmp2:execute_follow_search', LABEL: '&#00FC00Search'}
  - {ACTION: 'ultimatedonutsmp2:friends', LABEL: Back}
```

</details>

<details>
<summary>Default <code>FOLLOW-FIND-SCREEN</code> block as shipped</summary>

```yaml
FOLLOW-FIND-SCREEN:
  TITLE: "Follow Somebody"
  EXTERNAL-TITLE: "Follow Somebody"
  AFTER-ACTION: NONE
  COLUMNS: 1
  DESCRIPTION: "Type a name to search"
  INPUTS:
    - ID: "player_name"
      LABEL: "Player Name"
      WIDTH: 200
      MAX-LENGTH: 16
  BUTTONS:
    - LABEL: "&#00FC00Search"
      ACTION: "ultimatedonutsmp2:execute_follow_search"
    - LABEL: "Back"
      ACTION: "ultimatedonutsmp2:friends"
```

</details>

---

## Section: `FOLLOW-RESULTS-SCREEN`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `FOLLOW-RESULTS-SCREEN.TITLE` | `string` | Any text | `Players Found` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `FOLLOW-RESULTS-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `Players Found` | External title. |
| `FOLLOW-RESULTS-SCREEN.AFTER-ACTION` | `string` | Any text | `NONE` | After action. |
| `FOLLOW-RESULTS-SCREEN.COLUMNS` | `integer` | Any integer | `2` | Columns. |
| `FOLLOW-RESULTS-SCREEN.CELL-WIDTH` | `integer` | Any integer | `100` | Cell width. |
| `FOLLOW-RESULTS-SCREEN.RETURN-WIDTH` | `integer` | Any integer | `100` | Return width. |
| `FOLLOW-RESULTS-SCREEN.RETURN-LABEL` | `string` | Any text | `Back` | Return label. |
| `FOLLOW-RESULTS-SCREEN.RETURN-ACTION` | `string` | Any text | `ultimatedonutsmp2:friends_follow_prompt` | Return action. |
| `FOLLOW-RESULTS-SCREEN.NO-RESULTS` | `string` | Any text | `&7No players matched that name.` | No results. |

<details>
<summary>Default <code>FOLLOW-RESULTS-SCREEN</code> block as shipped</summary>

```yaml
FOLLOW-RESULTS-SCREEN:
  TITLE: "Players Found"
  EXTERNAL-TITLE: "Players Found"
  AFTER-ACTION: NONE
  COLUMNS: 2
  CELL-WIDTH: 100
  RETURN-WIDTH: 100
  RETURN-LABEL: "Back"
  RETURN-ACTION: "ultimatedonutsmp2:friends_follow_prompt"
  NO-RESULTS: "&7No players matched that name."
```

</details>

---

## Section: `FRIEND-PROFILE-SCREEN`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `FRIEND-PROFILE-SCREEN.TITLE` | `string` | Any text | `You follow %name%` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `FRIEND-PROFILE-SCREEN.TITLE-FOLLOWING` | `string` | Any text | `You follow %name%` | Title following. |
| `FRIEND-PROFILE-SCREEN.TITLE-FRIENDS` | `string` | Any text | `You and %name% are friends` | Title friends. |
| `FRIEND-PROFILE-SCREEN.TITLE-FOLLOWERS` | `string` | Any text | `%name% follows you` | Title followers. |
| `FRIEND-PROFILE-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `You follow %name%` | External title. |
| `FRIEND-PROFILE-SCREEN.AFTER-ACTION` | `string` | Any text | `NONE` | After action. |
| `FRIEND-PROFILE-SCREEN.COLUMNS` | `integer` | Any integer | `1` | Columns. |
| `FRIEND-PROFILE-SCREEN.CELL-WIDTH` | `integer` | Any integer | `300` | Cell width. |
| `FRIEND-PROFILE-SCREEN.RETURN-WIDTH` | `integer` | Any integer | `150` | Return width. |
| `FRIEND-PROFILE-SCREEN.PROFILE-LABEL` | `string` | Any text | `Their Stats` | Profile label. |
| `FRIEND-PROFILE-SCREEN.PROFILE-TOOLTIP` | `string` | Any text | `Open the profile of %name%` | Profile tooltip. |
| `FRIEND-PROFILE-SCREEN.SEND-MONEY-LABEL` | `string` | Any text | `Pay` | Send money label. |
| `FRIEND-PROFILE-SCREEN.SEND-MONEY-TOOLTIP` | `string` | Any text | `Send money to %name%` | Send money tooltip. |
| `FRIEND-PROFILE-SCREEN.TRAVEL-LABEL` | `string` | Any text | `Teleport` | Travel label. |
| `FRIEND-PROFILE-SCREEN.TRAVEL-TOOLTIP` | `string` | Any text | `Teleport to or bring %name%` | Travel tooltip. |
| `FRIEND-PROFILE-SCREEN.RIGHTS-LABEL` | `string` | Any text | `Settings` | Rights label. |
| `FRIEND-PROFILE-SCREEN.RIGHTS-TOOLTIP` | `string` | Any text | `Change settings for %name%` | Rights tooltip. |
| `FRIEND-PROFILE-SCREEN.ADD-FOLLOW-LABEL` | `string` | Any text | `&#00FC00Follow` | Add follow label. |
| `FRIEND-PROFILE-SCREEN.DROP-FOLLOW-LABEL` | `string` | Any text | `&cUnfollow` | Drop follow label. |
| `FRIEND-PROFILE-SCREEN.RETURN-LABEL` | `string` | Any text | `Back` | Return label. |

<details>
<summary>Default <code>FRIEND-PROFILE-SCREEN</code> block as shipped</summary>

```yaml
FRIEND-PROFILE-SCREEN:
  TITLE: "You follow %name%"
  TITLE-FOLLOWING: "You follow %name%"
  TITLE-FRIENDS: "You and %name% are friends"
  TITLE-FOLLOWERS: "%name% follows you"
  EXTERNAL-TITLE: "You follow %name%"
  AFTER-ACTION: NONE
  COLUMNS: 1
  CELL-WIDTH: 300
  RETURN-WIDTH: 150
  PROFILE-LABEL: "Their Stats"
  PROFILE-TOOLTIP: "Open the profile of %name%"
  SEND-MONEY-LABEL: "Pay"
  SEND-MONEY-TOOLTIP: "Send money to %name%"
  TRAVEL-LABEL: "Teleport"
  TRAVEL-TOOLTIP: "Teleport to or bring %name%"
  RIGHTS-LABEL: "Settings"
  RIGHTS-TOOLTIP: "Change settings for %name%"
  ADD-FOLLOW-LABEL: "&#00FC00Follow"
  DROP-FOLLOW-LABEL: "&cUnfollow"
  RETURN-LABEL: "Back"
```

</details>

---

## Section: `FRIEND-RIGHTS-SCREEN`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `FRIEND-RIGHTS-SCREEN.TITLE` | `string` | Any text | `What %name% may do` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `FRIEND-RIGHTS-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `What %name% may do` | External title. |
| `FRIEND-RIGHTS-SCREEN.AFTER-ACTION` | `string` | Any text | `NONE` | After action. |
| `FRIEND-RIGHTS-SCREEN.COLUMNS` | `integer` | Any integer | `1` | Columns. |
| `FRIEND-RIGHTS-SCREEN.CELL-WIDTH` | `integer` | Any integer | `300` | Cell width. |
| `FRIEND-RIGHTS-SCREEN.RETURN-WIDTH` | `integer` | Any integer | `300` | Return width. |
| `FRIEND-RIGHTS-SCREEN.JOIN-ALERTS-LABEL` | `string` | Any text | `Tell me when they join: %state%` | Join alerts label. |
| `FRIEND-RIGHTS-SCREEN.TRADE-ALERTS-LABEL` | `string` | Any text | `Tell me about their trades: %state%` | Trade alerts label. |
| `FRIEND-RIGHTS-SCREEN.PAYMENT-ALERTS-LABEL` | `string` | Any text | `Tell me when they pay me: %state%` | Payment alerts label. |
| `FRIEND-RIGHTS-SCREEN.DIRECT-MESSAGE-LABEL` | `string` | Any text | `May message me: %state%` | Direct message label. |
| `FRIEND-RIGHTS-SCREEN.ASK-TPA-LABEL` | `string` | Any text | `May ask to teleport: %state%` | Ask tpa label. |
| `FRIEND-RIGHTS-SCREEN.INSTANT-TPA-LABEL` | `string` | Any text | `Teleports without asking: %state%` | Instant tpa label. |
| `FRIEND-RIGHTS-SCREEN.SEND-MONEY-LABEL` | `string` | Any text | `May pay me: %state%` | Send money label. |
| `FRIEND-RIGHTS-SCREEN.RETURN-LABEL` | `string` | Any text | `Back` | Return label. |
| `FRIEND-RIGHTS-SCREEN.STATE-ON` | `string` | Any text | `&aON` | State on. |
| `FRIEND-RIGHTS-SCREEN.STATE-OFF` | `string` | Any text | `&cOFF` | State off. |

<details>
<summary>Default <code>FRIEND-RIGHTS-SCREEN</code> block as shipped</summary>

```yaml
FRIEND-RIGHTS-SCREEN:
  TITLE: "What %name% may do"
  EXTERNAL-TITLE: "What %name% may do"
  AFTER-ACTION: NONE
  COLUMNS: 1
  CELL-WIDTH: 300
  RETURN-WIDTH: 300
  JOIN-ALERTS-LABEL: "Tell me when they join: %state%"
  TRADE-ALERTS-LABEL: "Tell me about their trades: %state%"
  PAYMENT-ALERTS-LABEL: "Tell me when they pay me: %state%"
  DIRECT-MESSAGE-LABEL: "May message me: %state%"
  ASK-TPA-LABEL: "May ask to teleport: %state%"
  INSTANT-TPA-LABEL: "Teleports without asking: %state%"
  SEND-MONEY-LABEL: "May pay me: %state%"
  RETURN-LABEL: "Back"
  STATE-ON: "&aON"
  STATE-OFF: "&cOFF"
```

</details>

---

## Section: `RTP-SCREEN`

`/rtp` without a world argument. Set `SCREENS.RTP` above to `false` to fall back to `RTP-PICKER-MENU` or direct default-world RTP from `rtp.yml`.

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `RTP-SCREEN.TITLE` | `string` | Any text | `Random Teleport` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `RTP-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `Random Teleport` | External title. |
| `RTP-SCREEN.DESCRIPTION` | `string` | Any text | `&7Choose a world to randomly teleport to` | Description shown above the world buttons. |
| `RTP-SCREEN.CAN-CLOSE-WITH-ESCAPE` | `boolean` | `true`, `false` | `true` | On/off for closing the dialog with Escape. |
| `RTP-SCREEN.AFTER-ACTION` | `string` | Any text | `NONE` | After action. |
| `RTP-SCREEN.PAUSE` | `boolean` | `true`, `false` | `false` | On/off for pausing singleplayer/dialog pause state. |
| `RTP-SCREEN.COLUMNS` | `integer` | `1`–`8` | `3` | Number of button columns. |
| `RTP-SCREEN.CELL-WIDTH` | `integer` | `1`–`1024` | `110` | Button width in GUI pixels. |
| `RTP-SCREEN.BUTTONS` | `section` | Map of world button entries | `OVERWORLD`, `NETHER`, `THE_END` | World choices shown in the popup. Each entry takes `LABEL`, `WORLD`, optional `TOOLTIP` (supports `\n` and `{players}`, `{ping}`, `{world}`, `{min_radius}`, `{max_radius}`, `{cooldown}`, `{required_playtime}`, `{status}`), optional `WIDTH`, and optional `ENABLED`. |

<details>
<summary>Default <code>RTP-SCREEN</code> block as shipped</summary>

```yaml
# /rtp without a world argument. Set SCREENS.RTP above to false to fall back to RTP-PICKER-MENU
# or direct default-world RTP from rtp.yml.
RTP-SCREEN:
  TITLE: "Random Teleport"
  EXTERNAL-TITLE: "Random Teleport"
  DESCRIPTION: "&7Choose a world to randomly teleport to"
  CAN-CLOSE-WITH-ESCAPE: true
  AFTER-ACTION: NONE
  PAUSE: false
  COLUMNS: 3
  CELL-WIDTH: 110
  BUTTONS:
    OVERWORLD:
      LABEL: "<item:block/grass_block_side> &#4B72FFOverworld"
      WORLD: "world"
      TOOLTIP: "&fLand somewhere in Overworld\n&7Players: &b{players}\n&7Range: &b{min_radius}-{max_radius}\n&7Cooldown: &b{cooldown}s"
    NETHER:
      LABEL: "<item:block/netherrack> &#FF4B4BNether"
      WORLD: "world_nether"
      TOOLTIP: "&fLand somewhere in Nether\n&7Players: &b{players}\n&7Range: &b{min_radius}-{max_radius}\n&7Cooldown: &b{cooldown}s\n&7Required playtime: &b{required_playtime}"
    THE_END:
      LABEL: "<item:block/end_stone> &#A84BFFThe End"
      WORLD: "world_the_end"
      TOOLTIP: "&fLand somewhere in The End\n&7Players: &b{players}\n&7Range: &b{min_radius}-{max_radius}\n&7Cooldown: &b{cooldown}s\n&7Required playtime: &b{required_playtime}"
```

</details>

---

## Section: `RTP-QUEUE-SCREEN`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `RTP-QUEUE-SCREEN.TITLE` | `string` | Any text | `RTP Queue` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `RTP-QUEUE-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `RTP Queue` | External title. |
| `RTP-QUEUE-SCREEN.CAN-CLOSE-WITH-ESCAPE` | `boolean` | `true`, `false` | `true` | On/off for can close with escape. |
| `RTP-QUEUE-SCREEN.AFTER-ACTION` | `string` | Any text | `NONE` | After action. |
| `RTP-QUEUE-SCREEN.PAUSE` | `boolean` | `true`, `false` | `false` | On/off for pause. |
| `RTP-QUEUE-SCREEN.ITEM` | `string` | Any text | `''` | Item. |
| `RTP-QUEUE-SCREEN.COLUMNS` | `integer` | Any integer | `2` | Columns. |
| `RTP-QUEUE-SCREEN.CELL-WIDTH` | `integer` | Any integer | `150` | Cell width. |
| `RTP-QUEUE-SCREEN.TEXT-WIDTH` | `integer` | Any integer | `200` | Text width. |
| `RTP-QUEUE-SCREEN.PROMPT-TEXT` | `string` | Any text | `You and another player land together somewhere random. Re…` | Prompt text. |
| `RTP-QUEUE-SCREEN.DECLINE-LABEL` | `string` | Any text | `&cNo` | Decline label. |
| `RTP-QUEUE-SCREEN.DECLINE-ACTION` | `string` | Any text | `ultimatedonutsmp2:rtp_queue_deny` | Decline action. |
| `RTP-QUEUE-SCREEN.ACCEPT-LABEL` | `string` | Any text | `&#00FC00Yes` | Accept label. |
| `RTP-QUEUE-SCREEN.ACCEPT-ACTION` | `string` | Any text | `ultimatedonutsmp2:rtp_queue_accept` | Accept action. |

<details>
<summary>Default <code>RTP-QUEUE-SCREEN</code> block as shipped</summary>

```yaml
RTP-QUEUE-SCREEN:
  TITLE: "RTP Queue"
  EXTERNAL-TITLE: "RTP Queue"
  CAN-CLOSE-WITH-ESCAPE: true
  AFTER-ACTION: NONE
  PAUSE: false
  ITEM: ""
  COLUMNS: 2
  CELL-WIDTH: 150
  TEXT-WIDTH: 200
  PROMPT-TEXT: "You and another player land together somewhere random. Ready?"
  DECLINE-LABEL: "&cNo"
  DECLINE-ACTION: "ultimatedonutsmp2:rtp_queue_deny"
  ACCEPT-LABEL: "&#00FC00Yes"
  ACCEPT-ACTION: "ultimatedonutsmp2:rtp_queue_accept"
```

</details>

---

## Section: `RANKS-SCREEN`

/ranks. The names and what each rank offers come from RANK-STORE-MENU in menus.yml.

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `RANKS-SCREEN.TITLE` | `string` | Any text | `Ranks` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `RANKS-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `Ranks` | External title. |
| `RANKS-SCREEN.STORE-LABEL` | `string` | Any text | `Open the Store` | Leads to the address in SOCIAL.STORE of the messages. Without an address there is no button |
| `RANKS-SCREEN.STORE-TOOLTIP` | `string` | Any text | `&fOpen the store` | Store tooltip. |
| `RANKS-SCREEN.CELL-WIDTH` | `integer` | Any integer | `150` | Cell width. |

<details>
<summary>Default <code>RANKS-SCREEN</code> block as shipped</summary>

```yaml
# /ranks. The names and what each rank offers come from RANK-STORE-MENU in menus.yml.
RANKS-SCREEN:
  TITLE: "Ranks"
  EXTERNAL-TITLE: "Ranks"
  # Leads to the address in SOCIAL.STORE of the messages. Without an address there is no button
  STORE-LABEL: "Open the Store"
  STORE-TOOLTIP: "&fOpen the store"
  CELL-WIDTH: 150
```

</details>

---

## Section: `SHARDS-SCREEN`

Where to get more shards. Like /ranks, it leads to the address in SOCIAL.STORE of the messages, and without an address it doesn't open.

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SHARDS-SCREEN.TITLE` | `string` | Any text | `Shards` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `SHARDS-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `Shards` | External title. |
| `SHARDS-SCREEN.DESCRIPTION` | `string` | Any text | `&7Get more shards` | Description. |
| `SHARDS-SCREEN.PACKS` | `list` | A list of values | _list of 6 items_ | One line per pack that your store sells. BONUS is in percent, and a pack without one doesn't need it. Add a URL to a pack if it has a page of its own in the store. |
| `SHARDS-SCREEN.PACK-LABEL` | `string` | Any text | `&lt;shard&gt; &#B34BFF&l%amount%` | Pack label. |
| `SHARDS-SCREEN.BONUS-LABEL` | `string` | Any text | `&#B34BFF  +%bonus%% Bonus` | Goes behind PACK-LABEL |
| `SHARDS-SCREEN.PACK-TOOLTIP` | `string` | Any text | `&7Click to buy` | Pack tooltip. |
| `SHARDS-SCREEN.STORE-LABEL` | `string` | Any text | `Visit the Store` | Store label. |
| `SHARDS-SCREEN.CELL-WIDTH` | `integer` | Any integer | `150` | Cell width. |

<details>
<summary>Default contents of <code>SHARDS-SCREEN.PACKS</code> (6 items)</summary>

```yaml
PACKS:
  - {AMOUNT: 400}
  - {AMOUNT: 2500}
  - {AMOUNT: 5500, BONUS: 10}
  - {AMOUNT: 12000, BONUS: 20}
  - {AMOUNT: 32000, BONUS: 28}
  - {AMOUNT: 70000, BONUS: 40}
```

</details>

<details>
<summary>Default <code>SHARDS-SCREEN</code> block as shipped</summary>

```yaml
# Where to get more shards. Like /ranks, it leads to the address in SOCIAL.STORE of the messages, and
# without an address it doesn't open.
SHARDS-SCREEN:
  TITLE: "Shards"
  EXTERNAL-TITLE: "Shards"
  DESCRIPTION: "&7Get more shards"
  # One line per pack that your store sells. BONUS is in percent, and a pack without one doesn't need
  # it. Add a URL to a pack if it has a page of its own in the store.
  PACKS:
    - AMOUNT: 400
    - AMOUNT: 2500
    - AMOUNT: 5500
      BONUS: 10
    - AMOUNT: 12000
      BONUS: 20
    - AMOUNT: 32000
      BONUS: 28
    - AMOUNT: 70000
      BONUS: 40
  PACK-LABEL: "<shard> &#B34BFF&l%amount%"
  # Goes behind PACK-LABEL
  BONUS-LABEL: "&#B34BFF  +%bonus%% Bonus"
  PACK-TOOLTIP: "&7Click to buy"
  STORE-LABEL: "Visit the Store"
  CELL-WIDTH: 150
```

</details>

---

## Section: `LINK-SCREEN`

/store and /website. The address comes from the lines in SOCIAL of the messages.

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LINK-SCREEN.TITLE` | `string` | Any text | `Open this page?` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `LINK-SCREEN.EXTERNAL-TITLE` | `string` | Any text | `Open this page?` | External title. |
| `LINK-SCREEN.ADDRESS` | `string` | Any text | `&#55AAFF&n%url%` | Address. |
| `LINK-SCREEN.COLUMNS` | `integer` | Any integer | `2` | Columns. |
| `LINK-SCREEN.CELL-WIDTH` | `integer` | Any integer | `150` | Cell width. |
| `LINK-SCREEN.DECLINE-LABEL` | `string` | Any text | `&cNot Now` | Decline label. |
| `LINK-SCREEN.ACCEPT-LABEL` | `string` | Any text | `&#00FC00Open` | Accept label. |

<details>
<summary>Default <code>LINK-SCREEN</code> block as shipped</summary>

```yaml
# /store and /website. The address comes from the lines in SOCIAL of the messages.
LINK-SCREEN:
  TITLE: "Open this page?"
  EXTERNAL-TITLE: "Open this page?"
  ADDRESS: "&#55AAFF&n%url%"
  COLUMNS: 2
  CELL-WIDTH: 150
  DECLINE-LABEL: "&cNot Now"
  ACCEPT-LABEL: "&#00FC00Open"
```

</details>

---

## Amethyst give flow

`/amethysttool` and `/shardtool` with no arguments open this stack when `SCREENS.AMETHYST` is on.

| Screen | What it is |
| :--- | :--- |
| `AMETHYST-TYPE-SCREEN` | One button per tool. Label is `%icon% %name%`; tooltip is that tool's lore. |
| `AMETHYST-PLAYER-SCREEN` | Every known player, online first. Button label is the 2D skin head plus nick. Lore is `PLAYER-ONLINE` or `PLAYER-OFFLINE` with `{time}` as `d`/`h`/`m`. |
| `AMETHYST-PLAYER-LOOKUP-SCREEN` | Name filter for the player list. |
| `AMETHYST-DURATION-SCREEN` | Preset buttons labelled `1h`, `5h`, `10h`, `1d`, `5d` (not `3600`) plus Custom. |
| `AMETHYST-DURATION-TYPED-SCREEN` | Text input. Accepts `1h`, `5d`, `1d 5h`, or seconds. |

Offline grants are written to `plugins/UltimateDonutSmp2/amethyst-pending.yml` and given on join, with the same `RECEIVED` chat as an online grant.

```yaml
AMETHYST-DURATION-SCREEN:
  TITLE: "Duration for %target%"
  COLUMNS: 2
  DURATIONS:
    - {LABEL: 1h, SECONDS: 3600}
    - {LABEL: 5h, SECONDS: 18000}
    - {LABEL: 10h, SECONDS: 36000}
    - {LABEL: 1d, SECONDS: 86400}
    - {LABEL: 5d, SECONDS: 432000}
    - {LABEL: Something Else, ACTION: custom}
```

---

Defaults above match the file shipped in the jar.
