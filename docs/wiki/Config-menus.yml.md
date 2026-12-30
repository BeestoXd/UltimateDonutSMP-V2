# `menus.yml`

The layout file for every chest-style GUI in the plugin — roughly forty menus, from the
settings screen to the leaderboards, bounty board, profile viewer and confirmation
dialogs. Each menu section defines its title, size and the items placed in it, with slot
numbers counted from `0` in the top-left.

Text here is localized. If you only want to translate a menu, edit `MENUS` in
`languages/<locale>.yml` instead — that overlay is applied on top of this file, so your
layout survives a plugin update while the wording stays translated.

`GLOBAL` holds the shared filler, navigation and close-button definitions that individual
menus inherit, so a change there is felt everywhere. Note also that the plugin will reset a
menu layout it recognises as a stale pre-update version, so keep a copy of heavy
customisations.

| | |
| :--- | :--- |
| **On disk** | `plugins/UltimateDonutSmp2/menus.yml` |
| **Commands** | `/menu`, `/settings`, `/rules`, `/ranks`, `/stats`, `/leaderboard`, and most GUI commands |
| **Player-facing text** | `MENUS` in `languages/<locale>.yml`. A text you change in this file wins over it |
| **Reload** | `/ultimatedonutsmp2 reload` |

## Sections in this file

| Section | Type | Contents |
| :--- | :--- | :--- |
| [`GLOBAL`](#section-global) | section | 2 keys |
| [`TEAM-SCREENS`](#section-team-screens) | section | 5 keys |
| [`MEDIA-RANK-MENU`](#section-media-rank-menu) | section | 3 keys |
| [`RANK-STORE-MENU`](#section-rank-store-menu) | section | 3 keys |
| [`PLAYER-STATS-MENU`](#section-player-stats-menu) | section | 4 keys |
| [`PREFERENCES-MENU`](#section-preferences-menu) | section | 3 keys |
| [`TOP-PLAYERS-MENU`](#section-top-players-menu) | section | 5 keys |
| [`SELL-PROGRESS-MENU`](#section-sell-progress-menu) | section | 9 keys |
| [`SELL-CHEST-MENU`](#section-sell-chest-menu) | section | 4 keys |
| [`PRICE-LIST-MENU`](#section-price-list-menu) | section | 8 keys |
| [`TPA-PROMPT-MENU`](#section-tpa-prompt-menu) | section | 4 keys |
| [`BOUNTY-BOARD-MENU`](#section-bounty-board-menu) | section | 9 keys |
| [`BOUNTY-PROMPT-MENU`](#section-bounty-prompt-menu) | section | 5 keys |
| [`SALES-LOG-MENU`](#section-sales-log-menu) | section | 4 keys |
| [`CHECKOUT-MENU`](#section-checkout-menu) | section | 6 keys |
| [`KEYS-MENU`](#section-keys-menu) | section | 4 keys |
| [`PAY-PROMPT-MENU`](#section-pay-prompt-menu) | section | 6 keys |
| [`SELLALL-CONFIRM-MENU`](#section-sellall-confirm-menu) | section | 6 keys |
| [`SELL-SHULKERS-CONFIRM-MENU`](#section-sell-shulkers-confirm-menu) | section | 6 keys |
| [`GUIDE-MENU`](#section-guide-menu) | section | 3 keys |
| [`RULE-PAGES-MENU`](#section-rule-pages-menu) | section | 3 keys |
| [`AFK-PICKER-MENU`](#section-afk-picker-menu) | section | 4 keys |
| [`SPAWN-PICKER-MENU`](#section-spawn-picker-menu) | section | 4 keys |
| [`PROFILE-VIEWER-MENU`](#section-profile-viewer-menu) | section | 3 keys |
| [`PROFILE-VIEWER-HOMES-MENU`](#section-profile-viewer-homes-menu) | section | 9 keys |
| [`PUNISHMENT-HISTORY-MENU`](#section-punishment-history-menu) | section | 6 keys |
| [`PUNISHMENTS-LIST-MENU`](#section-punishments-list-menu) | section | 8 keys |
| [`STATS-WIPE-MENU`](#section-stats-wipe-menu) | section | 6 keys |
| [`STATS-WIPE-CONFIRM-MENU`](#section-stats-wipe-confirm-menu) | section | 5 keys |
| [`SERVERS-MENU`](#section-servers-menu) | section | 6 keys |
| [`SPAWNER-MENUS`](#section-spawner-menus) | section | 6 keys |
| [`VOICE-CHAT-CONSENT-MENU`](#section-voice-chat-consent-menu) | section | 5 keys |
| [`DIALOG-CHEST`](#section-dialog-chest) | section | 6 keys |

---

## Section: `GLOBAL`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `GLOBAL.ESC-BACK-TO-MENU` | `boolean` | `true`, `false` | `true` | On/off for esc back to menu. |

### `GLOBAL.PAGING`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `GLOBAL.PAGING.MATERIAL` | `string` | Any text | `ARROW` | Bukkit `Material` name for the icon. |
| `GLOBAL.PAGING.FORWARD-BUTTON` | `string` | Any text | `&aNext` | Forward button. |
| `GLOBAL.PAGING.RETURN-BUTTON` | `string` | Any text | `&aBack` | Return button. |
| `GLOBAL.PAGING.START-BUTTON` | `string` | Any text | `&aFirst page` | Start button. |
| `GLOBAL.PAGING.END-BUTTON` | `string` | Any text | `&aLast page` | End button. |
| `GLOBAL.PAGING.FORWARD-LORE` | `list` | A list of values | _list of 1 item_ | The forward lore list. |
| `GLOBAL.PAGING.RETURN-LORE` | `list` | A list of values | _list of 1 item_ | The return lore list. |
| `GLOBAL.PAGING.START-LORE` | `list` | A list of values | _list of 1 item_ | The start lore list. |
| `GLOBAL.PAGING.END-LORE` | `list` | A list of values | _list of 1 item_ | The end lore list. |

<details>
<summary>Default contents of <code>GLOBAL.PAGING.FORWARD-LORE</code> (1 item)</summary>

```yaml
FORWARD-LORE:
  - '&fOne page forward'
```

</details>

<details>
<summary>Default contents of <code>GLOBAL.PAGING.RETURN-LORE</code> (1 item)</summary>

```yaml
RETURN-LORE:
  - '&fOne page back'
```

</details>

<details>
<summary>Default contents of <code>GLOBAL.PAGING.START-LORE</code> (1 item)</summary>

```yaml
START-LORE:
  - '&fBack to page one'
```

</details>

<details>
<summary>Default contents of <code>GLOBAL.PAGING.END-LORE</code> (1 item)</summary>

```yaml
END-LORE:
  - '&fStraight to the end'
```

</details>

<details>
<summary>Default <code>GLOBAL</code> block as shipped</summary>

```yaml
# The chest menus.
#
# On Paper and Folia some screens are dialogs, and dialog.yml is the file for them: /settings instead
# of PREFERENCES-MENU, /leaderboard instead of TOP-PLAYERS-MENU, and /pay instead of PAY-PROMPT-MENU.
# These three sections are used on Spigot and while the dialog is switched off under SCREENS in
# dialog.yml. DIALOG-CHEST at the end is for the screens that only exist as dialogs.
GLOBAL:
  ESC-BACK-TO-MENU: true
  PAGING:
    MATERIAL: ARROW
    FORWARD-BUTTON: '&aNext'
    RETURN-BUTTON: '&aBack'
    START-BUTTON: '&aFirst page'
    END-BUTTON: '&aLast page'
    FORWARD-LORE:
    - '&fOne page forward'
    RETURN-LORE:
    - '&fOne page back'
    START-LORE:
    - '&fBack to page one'
    END-LORE:
    - '&fStraight to the end'
```

</details>

---

## Section: `TEAM-SCREENS`

### Entry schema (5 entries)

Each entry under `TEAM-SCREENS` is keyed by a name you choose, and every entry accepts the same options:

### Shipped entries

| Entry key | `TITLE` |
| :--- | :--- |
| `TEAM` | `&8Team` |
| `TEAM-INFO` | `&8Team {team_name}` |
| `MEMBER-RIGHTS` | `&8Rights of {player}` |
| `REMOVE-PROMPT` | `&8Remove {player}?` |
| `DISBAND-PROMPT` | `&8Disband this team?` |

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SIZE` | `integer` | Any integer | Required | Chest size. Must be a multiple of 9 between 9 and 54. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `PLACEHOLDER` | `boolean` | `true`, `false` | Optional (3/5) | On/off for placeholder. |
| `DECLINE-BUTTON` | `section` | — | Optional (2/5) | Options for decline button, listed below. |
| `ACCEPT-BUTTON` | `section` | — | Optional (2/5) | Options for accept button, listed below. |
| `ENTRIES-PER-PAGE` | `integer` | Any integer | Optional (2/5) | Entries per page. |
| `PLAYER-HEAD` | `section` | — | Optional (2/5) | Options for player head, listed below. |
| `FRIENDLY-FIRE-BUTTON` | `section` | — | Optional (2/5) | Options for friendly fire button, listed below. |
| `RETURN-BUTTON` | `section` | — | Optional (1/5) | Options for return button, listed below. |
| `SET-HOME-BUTTON` | `section` | — | Optional (1/5) | Options for set home button, listed below. |
| `HOME-BUTTON` | `section` | — | Optional (1/5) | Options for home button, listed below. |
| `REMOVE-BUTTON` | `section` | — | Optional (1/5) | Options for remove button, listed below. |
| `MANAGE-MEMBERS-BUTTON` | `section` | — | Optional (1/5) | Options for manage members button, listed below. |
| `MESSAGES` | `section` | — | Optional (1/5) | Options for messages, listed below. |
| `PAGE-BUTTON` | `section` | — | Optional (1/5) | Options for page button, listed below. |
| `FILLER-MATERIAL` | `string` | Any text | Optional (1/5) | Filler material. |
| `RELOAD-BUTTON` | `section` | — | Optional (1/5) | Options for reload button, listed below. |
| `FIND-BUTTON` | `section` | — | Optional (1/5) | Options for find button, listed below. |
| `ORDER-BUTTON` | `section` | — | Optional (1/5) | Options for order button, listed below. |
| `SUMMARY-BUTTON` | `section` | — | Optional (1/5) | Options for summary button, listed below. |
| `CHAT-BUTTON` | `section` | — | Optional (1/5) | Options for chat button, listed below. |
| `USE-HOME-BUTTON` | `section` | — | Optional (1/5) | Options for use home button, listed below. |

#### `TEAM-SCREENS.<entry>.DECLINE-BUTTON`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |

#### `TEAM-SCREENS.<entry>.ACCEPT-BUTTON`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |

#### `TEAM-SCREENS.<entry>.PLAYER-HEAD`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `OFFLINE-DOT` | `string` | Any text | Required | Offline dot. |
| `ONLINE-DOT` | `string` | Any text | Required | Online dot. |
| `LEADER-LORE` | `string` | Any text | Optional (1/2) | Leader lore. |
| `LORE` | `string` | Any text | Optional (1/2) | Tooltip lines under the item name. |

#### `TEAM-SCREENS.<entry>.FRIENDLY-FIRE-BUTTON`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE` | `string` | Any text | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `STATE-OFF` | `string` | Any text | Required | State off. |
| `STATE-ON` | `string` | Any text | Required | State on. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |

#### `TEAM-SCREENS.<entry>.RETURN-BUTTON`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |

#### `TEAM-SCREENS.<entry>.SET-HOME-BUTTON`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `STATE-OFF` | `string` | Any text | Required | State off. |
| `STATE-ON` | `string` | Any text | Required | State on. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |

#### `TEAM-SCREENS.<entry>.HOME-BUTTON`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE-WITH-HOME` | `string` | Any text | Required | Lore with home. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `LORE-WITHOUT-HOME` | `string` | Any text | Required | Lore without home. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |

#### `TEAM-SCREENS.<entry>.REMOVE-BUTTON`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |

#### `TEAM-SCREENS.<entry>.MANAGE-MEMBERS-BUTTON`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `STATE-OFF` | `string` | Any text | Required | State off. |
| `STATE-ON` | `string` | Any text | Required | State on. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |

#### `TEAM-SCREENS.<entry>.MESSAGES`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SELF-EDIT-BLOCKED` | `string` | Any text | Required | Self edit blocked. |
| `NO-PERMISSION` | `string` | Any text | Required | Permission node. Leave empty to allow everyone. |
| `NOT-A-MEMBER` | `string` | Any text | Required | Not a member. |

#### `TEAM-SCREENS.<entry>.PAGE-BUTTON`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |

#### `TEAM-SCREENS.<entry>.RELOAD-BUTTON`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |

#### `TEAM-SCREENS.<entry>.FIND-BUTTON`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |

#### `TEAM-SCREENS.<entry>.ORDER-BUTTON`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `ACTIVE-MARK` | `string` | Any text | Required | Active mark. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `SYMBOL` | `string` | Any text | Required | Symbol. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `INACTIVE-MARK` | `string` | Any text | Required | Inactive mark. |

#### `TEAM-SCREENS.<entry>.SUMMARY-BUTTON`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `STATE-OFF` | `string` | Any text | Required | State off. |
| `STATE-ON` | `string` | Any text | Required | State on. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |

#### `TEAM-SCREENS.<entry>.CHAT-BUTTON`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `STATE-OFF` | `string` | Any text | Required | State off. |
| `STATE-ON` | `string` | Any text | Required | State on. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |

#### `TEAM-SCREENS.<entry>.USE-HOME-BUTTON`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `STATE-OFF` | `string` | Any text | Required | State off. |
| `STATE-ON` | `string` | Any text | Required | State on. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |

<details>
<summary>Default <code>TEAM-SCREENS</code> block as shipped</summary>

```yaml
TEAM-SCREENS:
  ROSTER:
    TITLE: '&8Team'
    SIZE: 54
    ENTRIES-PER-PAGE: 45
    PLAYER-HEAD:
      ONLINE-DOT: "&a■"
      OFFLINE-DOT: "&4■"
      LORE: '&fSet what this member may do'
    FIND-BUTTON:
      TITLE: '&#6BF18DSearch'
      MATERIAL: OAK_SIGN
      SLOT: 45
      LORE:
      - '&fFind a member by name'
    ORDER-BUTTON:
      TITLE: '&aSort'
      MATERIAL: HOPPER
      SLOT: 46
      ACTIVE-MARK: '&a'
      INACTIVE-MARK: '&f'
      BULLET: "▪"
    RELOAD-BUTTON:
      TITLE: '&#6BF18DTeam {team_name}'
      MATERIAL: IRON_HELMET
      SLOT: 49
      LORE:
      - '&fLoad the list again'
      - '&7Room for {max_members} members'
    TEAM-HOME-BUTTON:
      TITLE: '&#6BF18DTeam Home'
      MATERIAL: WHITE_BANNER
      SLOT: 52
      LORE-WITH-HOME: '&fTravel to the team home'
      LORE-WITHOUT-HOME: '&fNo team home yet, set one with /home'
    FRIENDLY-FIRE-BUTTON:
      TITLE: '&#6BF18DPVP'
      MATERIAL: IRON_SWORD
      SLOT: 53
      STATE-ON: '&a&lON'
      STATE-OFF: '&c&lOFF'
      LORE: '&fNow: {state}'
    MESSAGES:
      NOT-A-MEMBER: '&cYou don''t belong to this team.'
      NO-PERMISSION: '&cYour team role does not allow that.'
      SELF-EDIT-BLOCKED: '&cYour own rights can''t be changed here.'
  TEAM-INFO:
    TITLE: '&8Team {team_name}'
# ... section continues, see the file on disk for the full block
```

</details>

---

## Section: `MEDIA-RANK-MENU`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `MEDIA-RANK-MENU.TITLE` | `string` | Any text | `&8Media Rank` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `MEDIA-RANK-MENU.SIZE` | `integer` | Any integer | `27` | Chest size. Must be a multiple of 9 between 9 and 54. |
| `MEDIA-RANK-MENU.FILLER-MATERIAL` | `string` | Any text | `BLACK_STAINED_GLASS_PANE` | Bukkit `Material` name for background filler panes. Set to `AIR` to leave slots empty. |

### `MEDIA-RANK-MENU.REQUIREMENTS-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `MEDIA-RANK-MENU.REQUIREMENTS-BUTTON.DISPLAY-NAME` | `string` | Any text | `&eApply for the Media Rank` | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `MEDIA-RANK-MENU.REQUIREMENTS-BUTTON.MATERIAL` | `string` | Any text | `PINK_DYE` | Bukkit `Material` name for the icon. |
| `MEDIA-RANK-MENU.REQUIREMENTS-BUTTON.SLOT` | `integer` | Any integer | `13` | Inventory slot, `0` is the top-left cell. |
| `MEDIA-RANK-MENU.REQUIREMENTS-BUTTON.LORE` | `list` | A list of values | _list of 12 items_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>MEDIA-RANK-MENU.REQUIREMENTS-BUTTON.LORE</code> (12 items)</summary>

```yaml
LORE:
  - '&eYou qualify with one of these:'
  - '&e• &f20 viewers on average while you are live'
  - '&e• &fA YouTube video that 3,000 people watched'
  - '&e• &fA TikTok that reached 20,000 people'
  - '&e• &fA Short with 30,000 plays'
  - ''
  - '&eGood to know:'
  - '&8• &7The server address has to be visible'
  - '&8• &7Only videos from this season count'
  - '&8• &7Open a ticket on our Discord to apply'
  - '&8• &7You keep the rank for 60 days'
  - ''
```

</details>

<details>
<summary>Default <code>MEDIA-RANK-MENU</code> block as shipped</summary>

```yaml
MEDIA-RANK-MENU:
  TITLE: '&8Media Rank'
  SIZE: 27
  REQUIREMENTS-BUTTON:
    DISPLAY-NAME: '&eApply for the Media Rank'
    MATERIAL: PINK_DYE
    SLOT: 13
    LORE:
    - '&eYou qualify with one of these:'
    - '&e• &f20 viewers on average while you are live'
    - '&e• &fA YouTube video that 3,000 people watched'
    - '&e• &fA TikTok that reached 20,000 people'
    - '&e• &fA Short with 30,000 plays'
    - ''
    - '&eGood to know:'
    - '&8• &7The server address has to be visible'
    - '&8• &7Only videos from this season count'
    - '&8• &7Open a ticket on our Discord to apply'
    - '&8• &7You keep the rank for 60 days'
    - ''
```

</details>

---

## Section: `RANK-STORE-MENU`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `RANK-STORE-MENU.TITLE` | `string` | Any text | `&8Ranks` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `RANK-STORE-MENU.SIZE` | `integer` | Any integer | `27` | Chest size. Must be a multiple of 9 between 9 and 54. |

### `RANK-STORE-MENU.BUTTONS`

Every button takes an optional HEAD-TEXTURE, used when its MATERIAL is PLAYER_HEAD. It accepts a skin url or a base64 texture value. Uncomment the line inside a button to give that rank its own head; leaving it commented renders a plain player head.

#### `RANK-STORE-MENU.BUTTONS.DEFAULT`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `RANK-STORE-MENU.BUTTONS.DEFAULT.MATERIAL` | `string` | Any text | `PLAYER_HEAD` | Bukkit `Material` name for the icon. |
| `RANK-STORE-MENU.BUTTONS.DEFAULT.SLOT` | `integer` | Any integer | `11` | Inventory slot, `0` is the top-left cell. |
| `RANK-STORE-MENU.BUTTONS.DEFAULT.DISPLAY-NAME` | `string` | Any text | `&fDefault` | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `RANK-STORE-MENU.BUTTONS.DEFAULT.LORE` | `list` | A list of values | _list of 3 items_ | Tooltip lines under the item name. |
| `RANK-STORE-MENU.BUTTONS.DEFAULT.COMMAND` | `string` | Any text | `''` | HEAD-TEXTURE: 'https://textures.minecraft.net/texture/&lt;texture id&gt;' |

<details>
<summary>Default contents of <code>RANK-STORE-MENU.BUTTONS.DEFAULT.LORE</code> (3 items)</summary>

```yaml
LORE:
  - '&f3 &7homes'
  - '&f18 &7auction listings'
  - '&f18 &7orders'
```

</details>

#### `RANK-STORE-MENU.BUTTONS.DONUT_PLUS`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `RANK-STORE-MENU.BUTTONS.DONUT_PLUS.MATERIAL` | `string` | Any text | `PLAYER_HEAD` | Bukkit `Material` name for the icon. |
| `RANK-STORE-MENU.BUTTONS.DONUT_PLUS.SLOT` | `integer` | Any integer | `13` | Inventory slot, `0` is the top-left cell. |
| `RANK-STORE-MENU.BUTTONS.DONUT_PLUS.DISPLAY-NAME` | `string` | Any text | `&fDonut&#00A4FC+` | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `RANK-STORE-MENU.BUTTONS.DONUT_PLUS.LORE` | `list` | A list of values | _list of 3 items_ | Tooltip lines under the item name. |
| `RANK-STORE-MENU.BUTTONS.DONUT_PLUS.COMMAND` | `string` | Any text | `''` | HEAD-TEXTURE: 'https://textures.minecraft.net/texture/&lt;texture id&gt;' |

<details>
<summary>Default contents of <code>RANK-STORE-MENU.BUTTONS.DONUT_PLUS.LORE</code> (3 items)</summary>

```yaml
LORE:
  - '&f9 &7homes'
  - '&f45 &7auction listings'
  - '&f45 &7orders'
```

</details>

#### `RANK-STORE-MENU.BUTTONS.DONUT_PLUS_PLUS`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `RANK-STORE-MENU.BUTTONS.DONUT_PLUS_PLUS.MATERIAL` | `string` | Any text | `PLAYER_HEAD` | Bukkit `Material` name for the icon. |
| `RANK-STORE-MENU.BUTTONS.DONUT_PLUS_PLUS.SLOT` | `integer` | Any integer | `14` | Inventory slot, `0` is the top-left cell. |
| `RANK-STORE-MENU.BUTTONS.DONUT_PLUS_PLUS.DISPLAY-NAME` | `string` | Any text | `&fDonut&#00A4FC++` | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `RANK-STORE-MENU.BUTTONS.DONUT_PLUS_PLUS.LORE` | `list` | A list of values | _list of 3 items_ | Tooltip lines under the item name. |
| `RANK-STORE-MENU.BUTTONS.DONUT_PLUS_PLUS.COMMAND` | `string` | Any text | `''` | HEAD-TEXTURE: 'https://textures.minecraft.net/texture/&lt;texture id&gt;' |

<details>
<summary>Default contents of <code>RANK-STORE-MENU.BUTTONS.DONUT_PLUS_PLUS.LORE</code> (3 items)</summary>

```yaml
LORE:
  - '&f27 &7homes'
  - '&f90 &7auction listings'
  - '&f90 &7orders'
```

</details>

#### `RANK-STORE-MENU.BUTTONS.DONUT_PLUS_PLUS_PLUS`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `RANK-STORE-MENU.BUTTONS.DONUT_PLUS_PLUS_PLUS.MATERIAL` | `string` | Any text | `PLAYER_HEAD` | Bukkit `Material` name for the icon. |
| `RANK-STORE-MENU.BUTTONS.DONUT_PLUS_PLUS_PLUS.SLOT` | `integer` | Any integer | `15` | Inventory slot, `0` is the top-left cell. |
| `RANK-STORE-MENU.BUTTONS.DONUT_PLUS_PLUS_PLUS.DISPLAY-NAME` | `string` | Any text | `&fDonut&#00A4FC+++` | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `RANK-STORE-MENU.BUTTONS.DONUT_PLUS_PLUS_PLUS.LORE` | `list` | A list of values | _list of 3 items_ | Tooltip lines under the item name. |
| `RANK-STORE-MENU.BUTTONS.DONUT_PLUS_PLUS_PLUS.COMMAND` | `string` | Any text | `''` | HEAD-TEXTURE: 'https://textures.minecraft.net/texture/&lt;texture id&gt;' |

<details>
<summary>Default contents of <code>RANK-STORE-MENU.BUTTONS.DONUT_PLUS_PLUS_PLUS.LORE</code> (3 items)</summary>

```yaml
LORE:
  - '&f90 &7homes'
  - '&f90 &7auction listings'
  - '&f90 &7orders'
```

</details>

<details>
<summary>Default <code>RANK-STORE-MENU</code> block as shipped</summary>

```yaml
RANK-STORE-MENU:
  TITLE: '&8Ranks'
  SIZE: 27
  # Every button takes an optional HEAD-TEXTURE, used when its MATERIAL is PLAYER_HEAD. It accepts a
  # skin url or a base64 texture value. Uncomment the line inside a button to give that rank its own
  # head; leaving it commented renders a plain player head.
  BUTTONS:
    DEFAULT:
      MATERIAL: PLAYER_HEAD
      SLOT: 11
      DISPLAY-NAME: '&fDefault'
      LORE:
      - '&f3 &7homes'
      - '&f18 &7auction listings'
      - '&f18 &7orders'
      # HEAD-TEXTURE: 'https://textures.minecraft.net/texture/<texture id>'
      COMMAND: ''
    DONUT_PLUS:
      MATERIAL: PLAYER_HEAD
      SLOT: 13
      DISPLAY-NAME: '&fDonut&#00A4FC+'
      LORE:
      - '&f9 &7homes'
      - '&f45 &7auction listings'
      - '&f45 &7orders'
      # HEAD-TEXTURE: 'https://textures.minecraft.net/texture/<texture id>'
      COMMAND: ''
    DONUT_PLUS_PLUS:
      MATERIAL: PLAYER_HEAD
      SLOT: 14
      DISPLAY-NAME: '&fDonut&#00A4FC++'
      LORE:
      - '&f27 &7homes'
      - '&f90 &7auction listings'
      - '&f90 &7orders'
      # HEAD-TEXTURE: 'https://textures.minecraft.net/texture/<texture id>'
      COMMAND: ''
    DONUT_PLUS_PLUS_PLUS:
      MATERIAL: PLAYER_HEAD
      SLOT: 15
      DISPLAY-NAME: '&fDonut&#00A4FC+++'
      LORE:
      - '&f90 &7homes'
      - '&f90 &7auction listings'
      - '&f90 &7orders'
      # HEAD-TEXTURE: 'https://textures.minecraft.net/texture/<texture id>'
      COMMAND: ''
```

</details>

---

## Section: `PLAYER-STATS-MENU`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PLAYER-STATS-MENU.TITLE` | `string` | Any text | `&8Stats of {username}` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `PLAYER-STATS-MENU.SIZE` | `integer` | Any integer | `36` | Chest size. Must be a multiple of 9 between 9 and 54. |

### `PLAYER-STATS-MENU.BUTTONS`

A FOLLOWERS button can be added as well. Other extra keys are ignored.

#### Entry schema (8 entries)

Each entry under `PLAYER-STATS-MENU.BUTTONS` is keyed by a name you choose, and every entry accepts the same options:

#### Shipped entries

| Entry key | `DISPLAY-NAME` | `MATERIAL` | `SLOT` |
| :--- | :--- | :--- | :--- |
| `MONEY` | `&#00FC88Money` | `EMERALD` | `10` |
| `SHARDS` | `&#00FC88Shards` | `AMETHYST_SHARD` | `11` |
| `KILLS` | `&#00FC88Kills` | `DIAMOND_SWORD` | `12` |
| `DEATHS` | `&#00FC88Deaths` | `SKELETON_SKULL` | `13` |
| `PLAYTIME` | `&#00FC88Playtime` | `CLOCK` | `14` |
| `PLACED` | `&#00FC88Placed Blocks` | `STONE` | `15` |
| `MINED` | `&#00FC88Mined Blocks` | `COBBLESTONE` | `16` |
| `MOB_KILLS` | `&#00FC88Mob Kills` | `ZOMBIE_HEAD` | `19` |

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `DISPLAY-NAME` | `string` | Any text | Required | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |

### `PLAYER-STATS-MENU.CLOSE-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PLAYER-STATS-MENU.CLOSE-BUTTON.MATERIAL` | `string` | Any text | `RED_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `PLAYER-STATS-MENU.CLOSE-BUTTON.SLOT` | `integer` | Any integer | `27` | Inventory slot, `0` is the top-left cell. |
| `PLAYER-STATS-MENU.CLOSE-BUTTON.DISPLAY-NAME` | `string` | Any text | `&cBack` | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `PLAYER-STATS-MENU.CLOSE-BUTTON.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>PLAYER-STATS-MENU.CLOSE-BUTTON.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&fGo back'
```

</details>

<details>
<summary>Default <code>PLAYER-STATS-MENU</code> block as shipped</summary>

```yaml
PLAYER-STATS-MENU:
  TITLE: '&8Stats of {username}'
  SIZE: 36
  # A FOLLOWERS button can be added as well. Other extra keys are ignored.
  BUTTONS:
    MONEY:
      DISPLAY-NAME: '&#00FC88Money'
      MATERIAL: EMERALD
      SLOT: 10
      LORE:
      - '&7{value}'
    SHARDS:
      DISPLAY-NAME: '&#00FC88Shards'
      MATERIAL: AMETHYST_SHARD
      SLOT: 11
      LORE:
      - '&7{value}'
    KILLS:
      DISPLAY-NAME: '&#00FC88Kills'
      MATERIAL: DIAMOND_SWORD
      SLOT: 12
      LORE:
      - '&7{value}'
    DEATHS:
      DISPLAY-NAME: '&#00FC88Deaths'
      MATERIAL: SKELETON_SKULL
      SLOT: 13
      LORE:
      - '&7{value}'
    PLAYTIME:
      DISPLAY-NAME: '&#00FC88Playtime'
      MATERIAL: CLOCK
      SLOT: 14
      LORE:
      - '&7{value}'
    PLACED:
      DISPLAY-NAME: '&#00FC88Placed Blocks'
      MATERIAL: STONE
      SLOT: 15
      LORE:
      - '&7{value}'
    MINED:
      DISPLAY-NAME: '&#00FC88Mined Blocks'
      MATERIAL: COBBLESTONE
      SLOT: 16
      LORE:
      - '&7{value}'
    MOB_KILLS:
# ... section continues, see the file on disk for the full block
```

</details>

---

## Section: `PREFERENCES-MENU`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PREFERENCES-MENU.TITLE` | `string` | Any text | `&8Settings` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `PREFERENCES-MENU.SIZE` | `integer` | Any integer | `54` | Chest size. Must be a multiple of 9 between 9 and 54. |

### `PREFERENCES-MENU.BUTTONS`

#### Entry schema (52 entries)

Each entry under `PREFERENCES-MENU.BUTTONS` is keyed by a name you choose, and every entry accepts the same options:

#### Shipped entries

| Entry key | `DISPLAY-NAME` | `MATERIAL` | `SLOT` |
| :--- | :--- | :--- | :--- |
| `PUBLIC_CHAT` | `&#6BF18DPublic Chat` | `OAK_SIGN` | `0` |
| `PRIVATE_MESSAGES` | `&#6BF18DPrivate Messages` | `DARK_OAK_SIGN` | `1` |
| `SERVER_BROADCASTS` | `&#6BF18DServer Broadcasts` | `WARPED_SIGN` | `2` |
| `ACTIONBAR_NOTICES` | `&#6BF18DHotbar Messages` | `CRIMSON_SIGN` | `3` |
| `DEATH_NOTICES` | `&#6BF18DDeath Notices` | `SPRUCE_SIGN` | `4` |
| `ADVANCEMENT_MESSAGES` | `&#6BF18DAdvancement Messages` | `BIRCH_SIGN` | `5` |
| `JOIN_QUIT_NOTICES` | `&#6BF18DArrivals and Departures` | `JUNGLE_SIGN` | `6` |
| `TEAM_CHAT_VISIBILITY` | `&#6BF18DTeam Chat Visibility` | `MANGROVE_SIGN` | `7` |
| `PAYMENT_NOTICES` | `&#6BF18DPayment Notices` | `GOLD_NUGGET` | `9` |
| `TELEPORT_ALERTS` | `&#6BF18DTeleport Notices` | `ENDER_PEARL` | `10` |
| `BOUNTY_NOTICES` | `&#6BF18DBounty Notices` | `BAMBOO_SIGN` | `11` |
| `AUCTION_NOTIFICATIONS` | `&#6BF18DAuction Notices` | `ACACIA_SIGN` | `12` |
| `ORDER_NOTIFICATIONS` | `&#6BF18DOrder Notices` | `MAP` | `13` |
| `NOTIFICATION_SOUNDS` | `&#6BF18DNotification Sounds` | `NOTE_BLOCK` | `14` |
| `FOLLOW_ALERT_SETTINGS` | `&#6BF18DNew Follower Notices` | `PLAYER_HEAD` | `15` |
| `KEY_ALL_NOTIFICATIONS` | `&#6BF18DKey All Notifications` | `TRIPWIRE_HOOK` | `16` |
| `RTP_COORDINATES` | `&#6BF18DRTP Coordinates` | `COMPASS` | `17` |
| `CRYSTAL_SPEED` | `&#6BF18DFast Crystals` | `END_CRYSTAL` | `18` |
| `EXPLOSION_PARTICLES` | `&#6BF18DExplosion Particles` | `TNT` | `19` |
| `EXPLOSION_SOUNDS` | `&#6BF18DExplosion Sounds` | `GOAT_HORN` | `20` |
| `COMBAT_TIMER` | `&#6BF18DCombat Timer` | `DIAMOND_SWORD` | `21` |
| `DISPLAY_DONUT_PLUS` | `&#6BF18DDisplay Donut+` | `FEATHER` | `22` |
| `MONEY_NAMETAGS` | `&#6BF18DMoney Nametags` | `NAME_TAG` | `23` |
| `PRICE_TAGS` | `&#6BF18DPrice Tags` | `DIAMOND` | `24` |
| `TPA_PROMPTS` | `&#6BF18DAsk Before Tpa` | `COMPASS` | `25` |
| `ACCEPT_TPA` | `&#6BF18DTpa Requests` | `ENDER_PEARL` | `27` |
| `ACCEPT_TPAHERE` | `&#6BF18DTpahere Invites` | `ENDER_EYE` | `28` |
| `ACCEPT_PAYMENTS` | `&#6BF18DPayments` | `EMERALD` | `29` |
| `RANDOMIZED_COORDS` | `&#6BF18DRandomized Coords` | `NETHERITE_INGOT` | `30` |
| `DUEL_REQUESTS` | `&#6BF18DDuel Requests` | `IRON_SWORD` | `31` |
| `PAY_PROMPTS` | `&#6BF18DAsk Before Paying` | `PAPER` | `32` |
| `SHULKER_SALE_PROMPTS` | `&#6BF18DAsk Before Selling Shulkers` | `SHULKER_BOX` | `44` |
| `AUTO_CONFIRM_TPAS` | `&#6BF18DAuto-Confirm Tpas` | `CLOCK` | `33` |
| `ACCEPT_TEAM_INVITES` | `&#6BF18DTeam Invites` | `SHIELD` | `34` |
| `DUEL_MUSIC` | `&#6BF18DDuel Music` | `JUKEBOX` | `35` |
| `SHOW_SCOREBOARD` | `&#6BF18DShow Scoreboard` | `LECTERN` | `36` |
| `SHOW_MONEY` | `&#6BF18DShow Money` | `GOLD_INGOT` | `37` |
| `SHOW_SHARDS` | `&#6BF18DShow Shards` | `AMETHYST_SHARD` | `38` |
| `SHOW_KILLS` | `&#6BF18DShow Kills` | `IRON_SWORD` | `39` |
| `SHOW_DEATHS` | `&#6BF18DShow Deaths` | `SKELETON_SKULL` | `40` |
| `SHOW_PLAYTIME` | `&#6BF18DShow Playtime` | `CLOCK` | `41` |
| `ENTITY_SWEEP_NOTICES` | `&#6BF18DEntity Sweep Notices` | `HOPPER` | `42` |
| `SCOREBOARD_STYLE` | `&#6BF18DScoreboard Style` | `PAINTING` | `43` |
| `QUICK_AUCTION_PURCHASE` | `&#6BF18DQuick Auction Purchase` | `GOLD_INGOT` | `45` |
| `QUICK_AUCTION_SELL` | `&#6BF18DQuick Auction Sell` | `GOLD_BLOCK` | `46` |
| `MOB_FREE_ZONE` | `&#6BF18DNo Mobs Nearby` | `ZOMBIE_HEAD` | `47` |
| `PHANTOM_FREE_ZONE` | `&#6BF18DNo Phantoms Nearby` | `PHANTOM_MEMBRANE` | `48` |
| `NIGHT_VISION` | `&#6BF18DNight Vision` | `GOLDEN_CARROT` | `49` |
| `REMOVE_PEARLS_ON_DEATH` | `&#6BF18DRemove Pearls on Death` | `PAPER` | `50` |
| `HIDE_ALL_PLAYERS` | `&#6BF18DHide All Players` | `PLAYER_HEAD` | `51` |
| `TOTEM_EFFECTS` | `&#6BF18DTotem Effects` | `TOTEM_OF_UNDYING` | `52` |
| `QUIET_SPAWN` | `&#6BF18DQuiet Spawn Teleportation` | `RESPAWN_ANCHOR` | `53` |

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `DISPLAY-NAME` | `string` | Any text | Required | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `DEFAULT` | `boolean` | `true`, `false` | Optional (1/52) | On/off for default. |
| `ENABLED` | `boolean` | `true`, `false` | Optional (1/52) | ENABLED: false takes the setting away, and DEFAULT is what everybody has then |

<details>
<summary>Default <code>PREFERENCES-MENU</code> block as shipped</summary>

```yaml
PREFERENCES-MENU:
  TITLE: '&8Settings'
  SIZE: 54
  BUTTONS:
    # Buttons are grouped a row at a time: chat and messages on the first row,
    # alerts on the second, gameplay and display on the third, who may reach you on
    # the fourth, the scoreboard on the fifth, and the world around you on the last.
    # Every setting below accepts two optional keys:
    #   DEFAULT: <value>  Starting value for players who never touched the setting.
    #                     On/off buttons take true or false. The privacy buttons
    #                     (PRIVATE_MESSAGES, ACCEPT_TPA, ACCEPT_TPAHERE, ACCEPT_PAYMENTS)
    #                     take ANYONE, FRIENDS_FOLLOWED or OFF. DEATH_NOTICES,
    #                     JOIN_QUIT_NOTICES and ADVANCEMENT_MESSAGES take OFF or
    #                     FRIENDS_FOLLOWED (true/false also work as shortcuts).
    #   ENABLED: false    Removes the option from /settings and pins every player to the
    #                     DEFAULT above. Use this instead of deleting the block - deleted
    #                     blocks are restored from the bundled defaults on the next start.
    # Example, hide advancement messages and keep them off for everyone:
    # ADVANCEMENT_MESSAGES:
    #   DEFAULT: OFF
    #   ENABLED: false
    # Custom redirect buttons can also be added here:
    # EXTERNAL_FLY:
    #   DISPLAY-NAME: '&bFlight Mode'
    #   MATERIAL: FEATHER
    #   SLOT: 25
    #   COMMAND: '[player] /fly'
    #   STATUS-PLACEHOLDER: '%cmi_user_flying%'
    #   LORE:
    #   - '&7Toggle flight via external plugin'
    #   - '&fNow: {status}'
    # Row 1 - chat and messages
    PUBLIC_CHAT:
      DISPLAY-NAME: '&#6BF18DPublic Chat'
      MATERIAL: OAK_SIGN
      SLOT: 0
      LORE:
      - '&7Receive public chat messages'
      - '&fNow: {status}'
    PRIVATE_MESSAGES:
      DISPLAY-NAME: '&#6BF18DPrivate Messages'
      MATERIAL: DARK_OAK_SIGN
      SLOT: 1
      LORE:
      - '&7Private messages privacy settings'
      - '&fNow: {status}'
    SERVER_BROADCASTS:
      DISPLAY-NAME: '&#6BF18DServer Broadcasts'
# ... section continues, see the file on disk for the full block
```

</details>

---

## Section: `TOP-PLAYERS-MENU`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `TOP-PLAYERS-MENU.TITLE` | `string` | Any text | `&8Leaderboards` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `TOP-PLAYERS-MENU.SIZE` | `integer` | Any integer | `36` | Chest size. Must be a multiple of 9 between 9 and 54. |

### `TOP-PLAYERS-MENU.TYPE-RANKING`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `TOP-PLAYERS-MENU.TYPE-RANKING.TITLE` | `string` | Any text | `&8{type}` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `TOP-PLAYERS-MENU.TYPE-RANKING.SIZE` | `integer` | Any integer | `54` | Chest size. Must be a multiple of 9 between 9 and 54. |

#### `TOP-PLAYERS-MENU.TYPE-RANKING.BUTTON`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `TOP-PLAYERS-MENU.TYPE-RANKING.BUTTON.MATERIAL` | `string` | Any text | `PLAYER_HEAD` | Bukkit `Material` name for the icon. |
| `TOP-PLAYERS-MENU.TYPE-RANKING.BUTTON.DISPLAY-NAME` | `string` | Any text | `&#6BF18D{player}` | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `TOP-PLAYERS-MENU.TYPE-RANKING.BUTTON.LORE` | `string` | Any text | `&f{type}: &7{value} &#6BF18D(#{position})` | Tooltip lines under the item name. |

#### `TOP-PLAYERS-MENU.TYPE-RANKING.EMPTY-BUTTON`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `TOP-PLAYERS-MENU.TYPE-RANKING.EMPTY-BUTTON.TITLE` | `string` | Any text | `&cNo leaderboard data` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `TOP-PLAYERS-MENU.TYPE-RANKING.EMPTY-BUTTON.MATERIAL` | `string` | Any text | `BARRIER` | Bukkit `Material` name for the icon. |
| `TOP-PLAYERS-MENU.TYPE-RANKING.EMPTY-BUTTON.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>TOP-PLAYERS-MENU.TYPE-RANKING.EMPTY-BUTTON.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&7No players have data in this category yet.'
```

</details>

#### `TOP-PLAYERS-MENU.TYPE-RANKING.RETURN-BUTTON`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `TOP-PLAYERS-MENU.TYPE-RANKING.RETURN-BUTTON.TITLE` | `string` | Any text | `&cBack` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `TOP-PLAYERS-MENU.TYPE-RANKING.RETURN-BUTTON.MATERIAL` | `string` | Any text | `RED_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `TOP-PLAYERS-MENU.TYPE-RANKING.RETURN-BUTTON.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>TOP-PLAYERS-MENU.TYPE-RANKING.RETURN-BUTTON.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&7Return to leaderboard menu.'
```

</details>

#### `TOP-PLAYERS-MENU.TYPE-RANKING.PAGE-BUTTON`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `TOP-PLAYERS-MENU.TYPE-RANKING.PAGE-BUTTON.TITLE` | `string` | Any text | `&6{type}` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `TOP-PLAYERS-MENU.TYPE-RANKING.PAGE-BUTTON.LORE` | `list` | A list of values | _list of 2 items_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>TOP-PLAYERS-MENU.TYPE-RANKING.PAGE-BUTTON.LORE</code> (2 items)</summary>

```yaml
LORE:
  - '&7Page: &f{page}'
  - '&7Entries shown: &f{shown}'
```

</details>

#### `TOP-PLAYERS-MENU.TYPE-RANKING.OWN-RANK-BUTTON`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `TOP-PLAYERS-MENU.TYPE-RANKING.OWN-RANK-BUTTON.TITLE` | `string` | Any text | `&eYour rank` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `TOP-PLAYERS-MENU.TYPE-RANKING.OWN-RANK-BUTTON.LORE` | `list` | A list of values | _list of 3 items_ | Tooltip lines under the item name. |
| `TOP-PLAYERS-MENU.TYPE-RANKING.OWN-RANK-BUTTON.NO-RANK-LORE` | `list` | A list of values | _list of 1 item_ | The no rank lore list. |

<details>
<summary>Default contents of <code>TOP-PLAYERS-MENU.TYPE-RANKING.OWN-RANK-BUTTON.LORE</code> (3 items)</summary>

```yaml
LORE:
  - '&7Player: &f{player}'
  - '&7Position: &f#{position}'
  - '&7Value: &f{value}'
```

</details>

<details>
<summary>Default contents of <code>TOP-PLAYERS-MENU.TYPE-RANKING.OWN-RANK-BUTTON.NO-RANK-LORE</code> (1 item)</summary>

```yaml
NO-RANK-LORE:
  - '&7No data available for this category.'
```

</details>

### `TOP-PLAYERS-MENU.TYPE-LABELS`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `TOP-PLAYERS-MENU.TYPE-LABELS.money` | `string` | Any text | `Money` | Money. |
| `TOP-PLAYERS-MENU.TYPE-LABELS.moneySpent` | `string` | Any text | `Money Spent` | Moneyspent. |
| `TOP-PLAYERS-MENU.TYPE-LABELS.moneyMade` | `string` | Any text | `Money Earned` | Moneymade. |
| `TOP-PLAYERS-MENU.TYPE-LABELS.kills` | `string` | Any text | `Kills` | Kills. |
| `TOP-PLAYERS-MENU.TYPE-LABELS.deaths` | `string` | Any text | `Deaths` | Deaths. |
| `TOP-PLAYERS-MENU.TYPE-LABELS.playtime` | `string` | Any text | `Playtime` | Playtime. |
| `TOP-PLAYERS-MENU.TYPE-LABELS.blocksPlaced` | `string` | Any text | `Blocks Placed` | Blocksplaced. |
| `TOP-PLAYERS-MENU.TYPE-LABELS.blocksBroken` | `string` | Any text | `Blocks Mined` | Blocksbroken. |
| `TOP-PLAYERS-MENU.TYPE-LABELS.mobsKilled` | `string` | Any text | `Mob Kills` | Mobskilled. |
| `TOP-PLAYERS-MENU.TYPE-LABELS.killStreak` | `string` | Any text | `Kill Streak` | Killstreak. |
| `TOP-PLAYERS-MENU.TYPE-LABELS.highestKillStreak` | `string` | Any text | `Best Streak Ever` | Highestkillstreak. |
| `TOP-PLAYERS-MENU.TYPE-LABELS.shards` | `string` | Any text | `Shards` | Shards. |
| `TOP-PLAYERS-MENU.TYPE-LABELS.bounties` | `string` | Any text | `Bounties` | Bounties. |
| `TOP-PLAYERS-MENU.TYPE-LABELS.followers` | `string` | Any text | `Followers` | Followers. |

### `TOP-PLAYERS-MENU.BUTTONS`

#### Entry schema (14 entries)

Each entry under `TOP-PLAYERS-MENU.BUTTONS` is keyed by a name you choose, and every entry accepts the same options:

#### Shipped entries

| Entry key | `DISPLAY-NAME` | `TYPE` | `MATERIAL` |
| :--- | :--- | :--- | :--- |
| `MONEY` | `&#6BF18DRichest Players` | `money` | `EMERALD` |
| `SHARDS` | `&#6BF18DShard Collectors` | `shards` | `AMETHYST_SHARD` |
| `KILLS` | `&#6BF18DTop Fighters` | `kills` | `DIAMOND_SWORD` |
| `DEATHS` | `&#6BF18DMost Deaths` | `deaths` | `SKELETON_SKULL` |
| `PLAYTIME` | `&#6BF18DMost Active` | `playtime` | `CLOCK` |
| `PLACED` | `&#6BF18DTop Builders` | `blocksPlaced` | `STONE` |
| `MINED` | `&#6BF18DTop Miners` | `blocksBroken` | `COBBLESTONE` |
| `MOB_KILLS` | `&#6BF18DTop Mob Hunters` | `mobsKilled` | `ZOMBIE_HEAD` |
| `STREAK` | `&#6BF18DCurrent Streaks` | `killStreak` | `DIAMOND_AXE` |
| `BEST_STREAK` | `&#6BF18DRecord Streaks` | `highestKillStreak` | `NETHERITE_SWORD` |
| `SPENT` | `&#6BF18DBiggest Spenders` | `moneySpent` | `GOLD_NUGGET` |
| `EARNED` | `&#6BF18DTop Sellers` | `moneyMade` | `IRON_NUGGET` |
| `BOUNTIES` | `&#6BF18DMost Wanted` | `bounties` | `WITHER_SKELETON_SKULL` |
| `FOLLOWERS` | `&#6BF18DMost Followed` | `followers` | `PLAYER_HEAD` |

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `DISPLAY-NAME` | `string` | Any text | Required | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `TYPE` | `string` | Any text | Required | Which option this section uses. |

<details>
<summary>Default <code>TOP-PLAYERS-MENU</code> block as shipped</summary>

```yaml
TOP-PLAYERS-MENU:
  TITLE: '&8Leaderboards'
  SIZE: 36
  TYPE-RANKING:
    TITLE: '&8{type}'
    SIZE: 54
    BUTTON:
      MATERIAL: PLAYER_HEAD
      DISPLAY-NAME: '&#6BF18D{player}'
      LORE: '&f{type}: &7{value} &#6BF18D(#{position})'
    EMPTY-BUTTON:
      TITLE: '&cNo leaderboard data'
      MATERIAL: BARRIER
      LORE:
      - '&7No players have data in this category yet.'
    RETURN-BUTTON:
      TITLE: '&cBack'
      MATERIAL: RED_STAINED_GLASS_PANE
      LORE:
      - '&7Return to leaderboard menu.'
    PAGE-BUTTON:
      TITLE: '&6{type}'
      LORE:
      - '&7Page: &f{page}'
      - '&7Entries shown: &f{shown}'
    OWN-RANK-BUTTON:
      TITLE: '&eYour rank'
      LORE:
      - '&7Player: &f{player}'
      - '&7Position: &f#{position}'
      - '&7Value: &f{value}'
      NO-RANK-LORE:
      - '&7No data available for this category.'
  TYPE-LABELS:
    money: Money
    moneySpent: Money Spent
    moneyMade: Money Earned
    kills: Kills
    deaths: Deaths
    playtime: Playtime
    blocksPlaced: Blocks Placed
    blocksBroken: Blocks Mined
    mobsKilled: Mob Kills
    killStreak: Kill Streak
    highestKillStreak: 'Best Streak Ever'
    shards: Shards
    bounties: Bounties
    followers: Followers
# ... section continues, see the file on disk for the full block
```

</details>

---

## Section: `SELL-PROGRESS-MENU`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SELL-PROGRESS-MENU.ENABLED` | `boolean` | `true`, `false` | `true` | When `true`, sell category multipliers scale payouts from progress milestones. When `false`, all sell and spawner payouts use base worth (`1.0x`), milestone progress is paused, and `/sellmulti` commands report multipliers disabled. |
| `SELL-PROGRESS-MENU.BAR` | `string` | Any text | `■` | Bar. |
| `SELL-PROGRESS-MENU.LEVEL` | `list` | A list of values | _list of 14 items_ | The level list. |

<details>
<summary>Default contents of <code>SELL-PROGRESS-MENU.LEVEL</code> (14 items)</summary>

```yaml
LEVEL:
  - 20000
  - 75000
  - 200000
  - 500000
  - 1200000
  - 3000000
  - 7000000
  - 16000000
  - 36000000
  - 80000000
  - 170000000
  - 350000000
  - 700000000
  - 1400000000
```

</details>

### `SELL-PROGRESS-MENU.TITLE`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SELL-PROGRESS-MENU.TITLE.CROPS` | `string` | Any text | `&8Crop Sales` | Crops. |
| `SELL-PROGRESS-MENU.TITLE.ORES` | `string` | Any text | `&8Ore Sales` | Ores. |
| `SELL-PROGRESS-MENU.TITLE.MOBS` | `string` | Any text | `&8Mob Drop Sales` | Mobs. |
| `SELL-PROGRESS-MENU.TITLE.NATURAL` | `string` | Any text | `&8Nature Sales` | Natural. |
| `SELL-PROGRESS-MENU.TITLE.GEAR` | `string` | Any text | `&8Gear Sales` | Gear. |
| `SELL-PROGRESS-MENU.TITLE.FISH` | `string` | Any text | `&8Fish Sales` | Fish. |
| `SELL-PROGRESS-MENU.TITLE.BOOK` | `string` | Any text | `&8Book Sales` | Book. |
| `SELL-PROGRESS-MENU.TITLE.POTIONS` | `string` | Any text | `&8Potion Sales` | Potions. |
| `SELL-PROGRESS-MENU.TITLE.BLOCKS` | `string` | Any text | `&8Block Sales` | Blocks. |

### `SELL-PROGRESS-MENU.TYPE-ICON`

#### `SELL-PROGRESS-MENU.TYPE-ICON.TITLE`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SELL-PROGRESS-MENU.TYPE-ICON.TITLE.CROPS` | `string` | Any text | `&#6BF18DCrops` | Crops. |
| `SELL-PROGRESS-MENU.TYPE-ICON.TITLE.ORES` | `string` | Any text | `&#6BF18DOres` | Ores. |
| `SELL-PROGRESS-MENU.TYPE-ICON.TITLE.MOBS` | `string` | Any text | `&#6BF18DMob Drops` | Mobs. |
| `SELL-PROGRESS-MENU.TYPE-ICON.TITLE.NATURAL` | `string` | Any text | `&#6BF18DNature` | Natural. |
| `SELL-PROGRESS-MENU.TYPE-ICON.TITLE.GEAR` | `string` | Any text | `&#6BF18DGear` | Armor and tools. |
| `SELL-PROGRESS-MENU.TYPE-ICON.TITLE.FISH` | `string` | Any text | `&#6BF18DFish` | Fish. |
| `SELL-PROGRESS-MENU.TYPE-ICON.TITLE.BOOK` | `string` | Any text | `&#6BF18DBooks` | Book. |
| `SELL-PROGRESS-MENU.TYPE-ICON.TITLE.POTIONS` | `string` | Any text | `&#6BF18DPotions` | Potions. |
| `SELL-PROGRESS-MENU.TYPE-ICON.TITLE.BLOCKS` | `string` | Any text | `&#6BF18DBlocks` | Blocks. |

#### `SELL-PROGRESS-MENU.TYPE-ICON.LORE`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SELL-PROGRESS-MENU.TYPE-ICON.LORE.CROPS` | `list` | A list of values | _list of 4 items_ | The crops list. |
| `SELL-PROGRESS-MENU.TYPE-ICON.LORE.ORES` | `list` | A list of values | _list of 4 items_ | The ores list. |
| `SELL-PROGRESS-MENU.TYPE-ICON.LORE.MOBS` | `list` | A list of values | _list of 4 items_ | The mobs list. |
| `SELL-PROGRESS-MENU.TYPE-ICON.LORE.NATURAL` | `list` | A list of values | _list of 4 items_ | The natural list. |
| `SELL-PROGRESS-MENU.TYPE-ICON.LORE.GEAR` | `list` | A list of values | _list of 4 items_ | The armor and tools list. |
| `SELL-PROGRESS-MENU.TYPE-ICON.LORE.FISH` | `list` | A list of values | _list of 4 items_ | The fish list. |
| `SELL-PROGRESS-MENU.TYPE-ICON.LORE.BOOK` | `list` | A list of values | _list of 4 items_ | The book list. |
| `SELL-PROGRESS-MENU.TYPE-ICON.LORE.POTIONS` | `list` | A list of values | _list of 4 items_ | The potions list. |
| `SELL-PROGRESS-MENU.TYPE-ICON.LORE.BLOCKS` | `list` | A list of values | _list of 4 items_ | The blocks list. |

<details>
<summary>Default contents of <code>SELL-PROGRESS-MENU.TYPE-ICON.LORE.CROPS</code> (4 items)</summary>

```yaml
CROPS:
  - '&7Everything you harvest and sell'
  - '&7raises what you earn in this category.'
  - ''
  - '&e► Click to view items in this category'
```

</details>

<details>
<summary>Default contents of <code>SELL-PROGRESS-MENU.TYPE-ICON.LORE.ORES</code> (4 items)</summary>

```yaml
ORES:
  - '&7Everything you mine and sell'
  - '&7raises what you earn in this category.'
  - ''
  - '&e► Click to view items in this category'
```

</details>

<details>
<summary>Default contents of <code>SELL-PROGRESS-MENU.TYPE-ICON.LORE.MOBS</code> (4 items)</summary>

```yaml
MOBS:
  - '&7Every mob drop you sell'
  - '&7raises what you earn in this category.'
  - ''
  - '&e► Click to view items in this category'
```

</details>

<details>
<summary>Default contents of <code>SELL-PROGRESS-MENU.TYPE-ICON.LORE.NATURAL</code> (4 items)</summary>

```yaml
NATURAL:
  - '&7Every log, plant and flower you sell'
  - '&7raises what you earn in this category.'
  - ''
  - '&e► Click to view items in this category'
```

</details>

<details>
<summary>Default contents of <code>SELL-PROGRESS-MENU.TYPE-ICON.LORE.GEAR</code> (4 items)</summary>

```yaml
GEAR:
  - '&7Every piece of gear you sell'
  - '&7raises what you earn in this category.'
  - ''
  - '&e► Click to view items in this category'
```

</details>

<details>
<summary>Default contents of <code>SELL-PROGRESS-MENU.TYPE-ICON.LORE.FISH</code> (4 items)</summary>

```yaml
FISH:
  - '&7Every catch you sell'
  - '&7raises what you earn in this category.'
  - ''
  - '&e► Click to view items in this category'
```

</details>

<details>
<summary>Default contents of <code>SELL-PROGRESS-MENU.TYPE-ICON.LORE.BOOK</code> (4 items)</summary>

```yaml
BOOK:
  - '&7Every book you sell'
  - '&7raises what you earn in this category.'
  - ''
  - '&e► Click to view items in this category'
```

</details>

<details>
<summary>Default contents of <code>SELL-PROGRESS-MENU.TYPE-ICON.LORE.POTIONS</code> (4 items)</summary>

```yaml
POTIONS:
  - '&7Every potion you sell'
  - '&7raises what you earn in this category.'
  - ''
  - '&e► Click to view items in this category'
```

</details>

<details>
<summary>Default contents of <code>SELL-PROGRESS-MENU.TYPE-ICON.LORE.BLOCKS</code> (4 items)</summary>

```yaml
BLOCKS:
  - '&7Every block you sell'
  - '&7raises what you earn in this category.'
  - ''
  - '&e► Click to view items in this category'
```

</details>

#### `SELL-PROGRESS-MENU.TYPE-ICON.MATERIAL`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SELL-PROGRESS-MENU.TYPE-ICON.MATERIAL.CROPS` | `string` | Any text | `WHEAT` | Crops. |
| `SELL-PROGRESS-MENU.TYPE-ICON.MATERIAL.ORES` | `string` | Any text | `DIAMOND` | Ores. |
| `SELL-PROGRESS-MENU.TYPE-ICON.MATERIAL.MOBS` | `string` | Any text | `BONE` | Mobs. |
| `SELL-PROGRESS-MENU.TYPE-ICON.MATERIAL.NATURAL` | `string` | Any text | `OAK_LEAVES` | Natural. |
| `SELL-PROGRESS-MENU.TYPE-ICON.MATERIAL.GEAR` | `string` | Any text | `NETHERITE_HELMET` | Armor and tools. |
| `SELL-PROGRESS-MENU.TYPE-ICON.MATERIAL.FISH` | `string` | Any text | `TROPICAL_FISH` | Fish. |
| `SELL-PROGRESS-MENU.TYPE-ICON.MATERIAL.BOOK` | `string` | Any text | `BOOK` | Book. |
| `SELL-PROGRESS-MENU.TYPE-ICON.MATERIAL.POTIONS` | `string` | Any text | `BREWING_STAND` | Potions. |
| `SELL-PROGRESS-MENU.TYPE-ICON.MATERIAL.BLOCKS` | `string` | Any text | `BRICK` | Blocks. |

### `SELL-PROGRESS-MENU.CURRENT-TIER-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SELL-PROGRESS-MENU.CURRENT-TIER-BUTTON.TITLE` | `string` | Any text | `&eIn Progress` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `SELL-PROGRESS-MENU.CURRENT-TIER-BUTTON.MATERIAL` | `string` | Any text | `YELLOW_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `SELL-PROGRESS-MENU.CURRENT-TIER-BUTTON.LORE` | `list` | A list of values | _list of 2 items_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>SELL-PROGRESS-MENU.CURRENT-TIER-BUTTON.LORE</code> (2 items)</summary>

```yaml
LORE:
  - '{porcentage_level} &f{next_multiplier} {porcentage}%'
  - '&7{current_earned}/{next_goal}'
```

</details>

### `SELL-PROGRESS-MENU.FINISHED-TIER-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SELL-PROGRESS-MENU.FINISHED-TIER-BUTTON.TITLE` | `string` | Any text | `&aReached` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `SELL-PROGRESS-MENU.FINISHED-TIER-BUTTON.MATERIAL` | `string` | Any text | `LIME_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `SELL-PROGRESS-MENU.FINISHED-TIER-BUTTON.LORE` | `list` | A list of values | _list of 2 items_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>SELL-PROGRESS-MENU.FINISHED-TIER-BUTTON.LORE</code> (2 items)</summary>

```yaml
LORE:
  - '{porcentage_level} &f{next_multiplier} {porcentage}%'
  - '&7{current_earned}/{next_goal}'
```

</details>

<details>
<summary>Default <code>SELL-PROGRESS-MENU</code> block as shipped</summary>

```yaml
SELL-PROGRESS-MENU:
  ENABLED: true
  BAR: "■"
  LEVEL:
  - 20000
  - 75000
  - 200000
  - 500000
  - 1200000
  - 3000000
  - 7000000
  - 16000000
  - 36000000
  - 80000000
  - 170000000
  - 350000000
  - 700000000
  - 1400000000
  TITLE:
    CROPS: '&8Crop Sales'
    ORES: '&8Ore Sales'
    MOBS: '&8Mob Drop Sales'
    NATURAL: '&8Nature Sales'
    GEAR: '&8Gear Sales'
    FISH: '&8Fish Sales'
    BOOK: '&8Book Sales'
    POTIONS: '&8Potion Sales'
    BLOCKS: '&8Block Sales'
  TYPE-ICON:
    TITLE:
      CROPS: '&#6BF18DCrops'
      ORES: '&#6BF18DOres'
      MOBS: '&#6BF18DMob Drops'
      NATURAL: '&#6BF18DNature'
      GEAR: '&#6BF18DGear'
      FISH: '&#6BF18DFish'
      BOOK: '&#6BF18DBooks'
      POTIONS: '&#6BF18DPotions'
      BLOCKS: '&#6BF18DBlocks'
    LORE:
      CROPS:
      - '&7Everything you harvest and sell'
      - '&7raises what you earn in this category.'
# ... section continues, see the file on disk for the full block
```

</details>

---

## Section: `SELL-CHEST-MENU`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SELL-CHEST-MENU.TITLE` | `string` | Any text | `&8Put in what you want to sell` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `SELL-CHEST-MENU.MODE` | `string` | `confirm`, `auto` | `confirm` | `confirm` waits for the sell button (or close with `SELL-ON-CLOSE`); `auto` hides `SELL-NOW-BUTTON`, opens all 54 slots, and sells sellable items as soon as they are placed, shift-clicked, or dragged in. |
| `SELL-CHEST-MENU.SELL-ON-CLOSE` | `boolean` | `true`, `false` | `false` | In `confirm` mode, also sells the grid when the menu closes; unsellable items are still returned. |

### `SELL-CHEST-MENU.SELL-NOW-BUTTON`

Used when `SELL-CHEST-MENU.MODE` is `confirm`. Items sit in the grid until the player clicks this button (or closes the menu with `SELL-ON-CLOSE: true`). Everything before `SLOT` is the sellable grid, so lowering `SLOT` shrinks the menu. Hidden in `auto` mode.

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SELL-CHEST-MENU.SELL-NOW-BUTTON.MATERIAL` | `string` | Any text | `LIME_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `SELL-CHEST-MENU.SELL-NOW-BUTTON.SLOT` | `integer` | Any integer | `53` | Inventory slot, `0` is the top-left cell. |
| `SELL-CHEST-MENU.SELL-NOW-BUTTON.TITLE` | `string` | Any text | `&7~&#00FC00$ &f{worth}` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `SELL-CHEST-MENU.SELL-NOW-BUTTON.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>SELL-CHEST-MENU.SELL-NOW-BUTTON.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&7Sell everything in here'
```

</details>

<details>
<summary>Default <code>SELL-CHEST-MENU</code> block as shipped</summary>

```yaml
SELL-CHEST-MENU:
  TITLE: '&8Put in what you want to sell'
  # Available options: confirm, auto
  # confirm: items sit in the grid until the player clicks the sell button, and closing the
  # menu hands them straight back (unless SELL-ON-CLOSE is true). Everything before SLOT is
  # the sellable grid, so lowering SLOT shrinks the menu.
  # auto: hides SELL-NOW-BUTTON so all 54 slots accept items, and sells sellable items right
  # away when placed, shift-clicked, or dragged into the menu. Unsellable items stay safe and
  # return to the player on close.
  MODE: confirm
  # Set SELL-ON-CLOSE to true to also sell the grid when the menu is closed in confirm mode;
  # items that can't be sold are still returned. Available options: true, false
  SELL-ON-CLOSE: false
  SELL-NOW-BUTTON:
    MATERIAL: 'LIME_STAINED_GLASS_PANE'
    SLOT: 53
    TITLE: '&7~&#00FC00$ &f{worth}'
    LORE:
    - '&7Sell everything in here'
```

</details>

---

## Section: `PRICE-LIST-MENU`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PRICE-LIST-MENU.FILLER-MATERIAL` | `string` | Any text | `AIR` | Filler material. |
| `PRICE-LIST-MENU.TITLE` | `string` | Any text | `&8What Items Are Worth (Page {page})` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `PRICE-LIST-MENU.FORMAT` | `string` | Any text | `&7Worth: &a${price}` | How the value is printed. Placeholders are listed on the feature page. |

### Entry schema (5 entries)

Each entry under `PRICE-LIST-MENU` is keyed by a name you choose, and every entry accepts the same options:

### Shipped entries

| Entry key | `TITLE` | `MATERIAL` |
| :--- | :--- | :--- |
| `PREVIOUS-PAGE-BUTTON` | `&fPrevious page` | `ARROW` |
| `ORDER-BUTTON` | `&fSort` | `CAULDRON` |
| `RELOAD-BUTTON` | `&fItem Prices` | `ANVIL` |
| `FILTER-BUTTON` | `&fFilter` | `HOPPER` |
| `NEXT-PAGE-BUTTON` | `&fNext page` | `ARROW` |

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `EVERYTHING` | `string` | Any text | Optional (1/5) | The choice without a filter, before the categories of filter.yml |
| `NAMES` | `section` | — | Optional (1/5) | Options for names, listed below. |

#### `PRICE-LIST-MENU.<entry>.NAMES`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CATEGORY` | `string` | Any text | Required | Category. |
| `NAME_A_TO_Z` | `string` | Any text | Required | Name a to z. |
| `PRICE_HIGH_TO_LOW` | `string` | Any text | Required | Price high to low. |
| `PRICE_LOW_TO_HIGH` | `string` | Any text | Required | Price low to high. |

<details>
<summary>Default <code>PRICE-LIST-MENU</code> block as shipped</summary>

```yaml
PRICE-LIST-MENU:
  FILLER-MATERIAL: AIR
  TITLE: '&8What Items Are Worth (Page {page})'
  FORMAT: '&7Worth: &a${price}'
  # Where the buttons are is in BROWSER.CONTROLS in worth.yml
  PREVIOUS-PAGE-BUTTON:
    TITLE: '&fPrevious page'
    MATERIAL: ARROW
    LORE:
    - '&o&7One page back'
  ORDER-BUTTON:
    TITLE: '&fSort'
    MATERIAL: CAULDRON
    # {choices} is one line for every way to sort, with the one in use in green
    LORE:
    - '{choices}'
    NAMES:
      PRICE_HIGH_TO_LOW: Highest price
      PRICE_LOW_TO_HIGH: Lowest price
      NAME_A_TO_Z: By name
      CATEGORY: By category
  RELOAD-BUTTON:
    TITLE: '&fItem Prices'
    MATERIAL: ANVIL
    LORE:
    - '&o&7Load the list again'
  FILTER-BUTTON:
    TITLE: '&fFilter'
    MATERIAL: HOPPER
    LORE:
    - '{choices}'
    # The choice without a filter, before the categories of filter.yml
    EVERYTHING: Everything
  NEXT-PAGE-BUTTON:
    TITLE: '&fNext page'
    MATERIAL: ARROW
    LORE:
    - '&o&7One page forward'
```

</details>

---

## Section: `TPA-PROMPT-MENU`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `TPA-PROMPT-MENU.TITLE` | `string` | Any text | `&8Accept this Tpa{here}?` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `TPA-PROMPT-MENU.SIZE` | `integer` | Any integer | `27` | Chest size. Must be a multiple of 9 between 9 and 54. |
| `TPA-PROMPT-MENU.FILLER-MATERIAL` | `string` | Any text | `GRAY_STAINED_GLASS_PANE` | Bukkit `Material` name for background filler panes. Set to `AIR` to leave slots empty. |

### `TPA-PROMPT-MENU.BUTTONS`

#### Entry schema (5 entries)

Each entry under `TPA-PROMPT-MENU.BUTTONS` is keyed by a name you choose, and every entry accepts the same options:

#### Shipped entries

| Entry key | `NAME` | `MATERIAL` |
| :--- | :--- | :--- |
| `CANCEL` | `&cCancel` | `RED_STAINED_GLASS_PANE` |
| `CONFIRM` | `&aConfirm` | `LIME_STAINED_GLASS_PANE` |
| `PLAYER` | `&#00FC00Player` | `PLAYER_HEAD` |
| `LOCATION` | `&#6BF18DLocation` | `GRASS_BLOCK` |
| `REGION` | `&#6BF18DRegion` | `FEATHER` |

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `NAME` | `string` | Any text | Required | Display name shown to players. |

<details>
<summary>Default <code>TPA-PROMPT-MENU</code> block as shipped</summary>

```yaml
TPA-PROMPT-MENU:
  TITLE: '&8Accept this Tpa{here}?'
  SIZE: 27
  BUTTONS:
    CANCEL:
      MATERIAL: RED_STAINED_GLASS_PANE
      NAME: '&cCancel'
      LORE:
      - '&fLeave everything as it is'
    CONFIRM:
      MATERIAL: LIME_STAINED_GLASS_PANE
      NAME: '&aConfirm'
      LORE:
      - '&fYes, go ahead'
    PLAYER:
      MATERIAL: PLAYER_HEAD
      NAME: '&#00FC00Player'
      LORE:
      - '&7{player}'
    LOCATION:
      NAME: '&#6BF18DLocation'
      MATERIAL: GRASS_BLOCK
      LORE:
      - '&7{world}'
    REGION:
      NAME: '&#6BF18DRegion'
      MATERIAL: FEATHER
      LORE:
      - '&7Connection: &#0069D6${ping}ms'
```

</details>

---

## Section: `BOUNTY-BOARD-MENU`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `BOUNTY-BOARD-MENU.TITLE` | `string` | Any text | `&8Bounties (Page {page})` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `BOUNTY-BOARD-MENU.SIZE` | `integer` | Any integer | `54` | Chest size. Must be a multiple of 9 between 9 and 54. |
| `BOUNTY-BOARD-MENU.ENTRIES-PER-PAGE` | `integer` | Any integer | `45` | Entries per page. |
| `BOUNTY-BOARD-MENU.FILLER-MATERIAL` | `string` | Bukkit `Material` | `LIGHT_GRAY_STAINED_GLASS_PANE` | Material rendered on `X` slots when `BOUNTY-BOARD-MENU.LAYOUT` is configured. |
| `BOUNTY-BOARD-MENU.LAYOUT` | `list` | Up to 6 nine-character row strings | `[]` | Optional letter-grid layout. `I` or `.` marks bounty head slots, `X` marks filler, and control letters (`P`, `S`, `R`, `F`, `N`, or each button's `SYMBOL`) place buttons. |

### Entry schema (6 entries)

Each entry under `BOUNTY-BOARD-MENU` is keyed by a name you choose, and every entry accepts the same options:

### Shipped entries

| Entry key | `NAME` | `MATERIAL` | `SLOT` |
| :--- | :--- | :--- | :--- |
| `TARGET-BUTTON` | `&#00fc88{player}` | `PLAYER_HEAD` | — |
| `PREVIOUS-PAGE-BUTTON` | `&fPrevious page` | `ARROW` | `45` |
| `ORDER-BUTTON` | `&fSort` | `HOPPER` | `48` |
| `RELOAD-BUTTON` | `&fBounties` | `SKELETON_SKULL` | `49` |
| `FIND-BUTTON` | `&fSearch` | `SPYGLASS` | `50` |
| `NEXT-PAGE-BUTTON` | `&fNext page` | `ARROW` | `53` |

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `NAME` | `string` | Any text | Required | Display name shown to players. |
| `LORE` | `list` | A list of values | Optional (5/6) | Tooltip lines under the item name. |
| `SLOT` | `integer` | Any integer | Optional (5/6) | Inventory slot, `0` is the top-left cell. |
| `LORE-AMOUNT` | `list` | A list of values | Optional (1/6) | The lore amount list. |
| `LORE-RECENT` | `list` | A list of values | Optional (1/6) | The lore recent list. |
| `SYMBOL` | `string` | Single character | Optional | Custom letter used for this button when `BOUNTY-BOARD-MENU.LAYOUT` is configured. |
| `COMMAND` | `string` | Command string | Optional | Runs a command instead of the built-in action when clicked. Supports `[player]` (default), `[console]`, `{player}`, and `%player%`. |

<details>
<summary>Default <code>BOUNTY-BOARD-MENU</code> block as shipped</summary>

```yaml
BOUNTY-BOARD-MENU:
  TITLE: '&8Bounties (Page {page})'
  SIZE: 54
  ENTRIES-PER-PAGE: 45
  TARGET-BUTTON:
    MATERIAL: PLAYER_HEAD
    NAME: '&#00fc88{player}'
    LORE:
    - '&fReward: &7${price}'
  PREVIOUS-PAGE-BUTTON:
    SLOT: 45
    MATERIAL: ARROW
    NAME: '&fPrevious page'
    LORE:
    - '&o&7One page back'
  ORDER-BUTTON:
    SLOT: 48
    MATERIAL: HOPPER
    NAME: '&fSort'
    LORE-AMOUNT:
    - '&fClick to sort (Amount)'
    LORE-RECENT:
    - '&fClick to sort (Recently Set)'
  RELOAD-BUTTON:
    SLOT: 49
    MATERIAL: SKELETON_SKULL
    NAME: '&fBounties'
    LORE:
    - '&fLoad the list again'
    - ''
    - '&7To put a price on somebody:'
    - '&7/bounty add [player] [amount]'
  FIND-BUTTON:
    SLOT: 50
    MATERIAL: SPYGLASS
    NAME: '&fSearch'
    LORE:
    - '&7Start a search'
  NEXT-PAGE-BUTTON:
    SLOT: 53
    MATERIAL: ARROW
    NAME: '&fNext page'
    LORE:
    - '&o&7One page forward'
```

</details>

---

## Section: `BOUNTY-PROMPT-MENU`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `BOUNTY-PROMPT-MENU.TITLE` | `string` | Any text | `&8Place this bounty?` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `BOUNTY-PROMPT-MENU.SIZE` | `integer` | Any integer | `27` | Chest size. Must be a multiple of 9 between 9 and 54. |

### `BOUNTY-PROMPT-MENU.DECLINE-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `BOUNTY-PROMPT-MENU.DECLINE-BUTTON.MATERIAL` | `string` | Any text | `RED_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `BOUNTY-PROMPT-MENU.DECLINE-BUTTON.NAME` | `string` | Any text | `&#FC0000Cancel` | Display name shown to players. |
| `BOUNTY-PROMPT-MENU.DECLINE-BUTTON.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>BOUNTY-PROMPT-MENU.DECLINE-BUTTON.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&7Keep your money'
```

</details>

### `BOUNTY-PROMPT-MENU.PLAYER-HEAD`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `BOUNTY-PROMPT-MENU.PLAYER-HEAD.MATERIAL` | `string` | Any text | `PLAYER_HEAD` | Bukkit `Material` name for the icon. |
| `BOUNTY-PROMPT-MENU.PLAYER-HEAD.NAME` | `string` | Any text | `&#00FC00{player}` | Display name shown to players. |
| `BOUNTY-PROMPT-MENU.PLAYER-HEAD.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>BOUNTY-PROMPT-MENU.PLAYER-HEAD.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&fThis bounty costs you &#00FC00{amount}'
```

</details>

### `BOUNTY-PROMPT-MENU.ACCEPT-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `BOUNTY-PROMPT-MENU.ACCEPT-BUTTON.MATERIAL` | `string` | Any text | `LIME_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `BOUNTY-PROMPT-MENU.ACCEPT-BUTTON.NAME` | `string` | Any text | `&#00FC00Confirm` | Display name shown to players. |
| `BOUNTY-PROMPT-MENU.ACCEPT-BUTTON.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>BOUNTY-PROMPT-MENU.ACCEPT-BUTTON.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&7Put {amount} on their head'
```

</details>

<details>
<summary>Default <code>BOUNTY-PROMPT-MENU</code> block as shipped</summary>

```yaml
BOUNTY-PROMPT-MENU:
  TITLE: '&8Place this bounty?'
  SIZE: 27
  DECLINE-BUTTON:
    MATERIAL: RED_STAINED_GLASS_PANE
    NAME: '&#FC0000Cancel'
    LORE:
    - '&7Keep your money'
  PLAYER-HEAD:
    MATERIAL: PLAYER_HEAD
    NAME: '&#00FC00{player}'
    LORE:
    - '&fThis bounty costs you &#00FC00{amount}'
  ACCEPT-BUTTON:
    MATERIAL: LIME_STAINED_GLASS_PANE
    NAME: '&#00FC00Confirm'
    LORE:
    - '&7Put {amount} on their head'
```

</details>

---

## Section: `SALES-LOG-MENU`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SALES-LOG-MENU.TITLE` | `string` | Any text | `&8Your Sales` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `SALES-LOG-MENU.SIZE` | `integer` | Any integer | `54` | Chest size. Must be a multiple of 9 between 9 and 54. |
| `SALES-LOG-MENU.FILLER-MATERIAL` | `string` | Any text | `GRAY_STAINED_GLASS_PANE` | Bukkit `Material` name for background filler panes. Set to `AIR` to leave slots empty. |
| `SALES-LOG-MENU.ENTRIES-PER-PAGE` | `integer` | Any integer | `45` | Entries per page. |

### `SALES-LOG-MENU.BUTTONS`

#### `SALES-LOG-MENU.BUTTONS.SORT`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SALES-LOG-MENU.BUTTONS.SORT.MATERIAL` | `string` | Any text | `ANVIL` | Bukkit `Material` name for the icon. |
| `SALES-LOG-MENU.BUTTONS.SORT.NAME` | `string` | Any text | `&aSort` | Display name shown to players. |
| `SALES-LOG-MENU.BUTTONS.SORT.LORE` | `list` | A list of values | _list of 3 items_ | Tooltip lines under the item name. |
| `SALES-LOG-MENU.BUTTONS.SORT.SLOT` | `integer` | Any integer | `49` | Inventory slot, `0` is the top-left cell. |

<details>
<summary>Default contents of <code>SALES-LOG-MENU.BUTTONS.SORT.LORE</code> (3 items)</summary>

```yaml
LORE:
  - '&fChange the order'
  - ''
  - '&7({sort_state})'
```

</details>

#### `SALES-LOG-MENU.BUTTONS.MATERIAL-ENTRY`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SALES-LOG-MENU.BUTTONS.MATERIAL-ENTRY.LORE` | `list` | A list of values | _list of 2 items_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>SALES-LOG-MENU.BUTTONS.MATERIAL-ENTRY.LORE</code> (2 items)</summary>

```yaml
LORE:
  - '&fEarned: &a{price}'
  - '&fSold: {amount}'
```

</details>

<details>
<summary>Default <code>SALES-LOG-MENU</code> block as shipped</summary>

```yaml
SALES-LOG-MENU:
  TITLE: '&8Your Sales'
  SIZE: 54
  ENTRIES-PER-PAGE: 45
  BUTTONS:
    SORT:
      MATERIAL: ANVIL
      NAME: '&aSort'
      LORE:
      - '&fChange the order'
      - ''
      - '&7({sort_state})'
      SLOT: 49
    MATERIAL-ENTRY:
      LORE:
      - '&fEarned: &a{price}'
      - '&fSold: {amount}'
```

</details>

---

## Section: `CHECKOUT-MENU`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CHECKOUT-MENU.TITLE` | `string` | Any text | `&8Checkout` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `CHECKOUT-MENU.SIZE` | `integer` | Any integer | `27` | Chest size. Must be a multiple of 9 between 9 and 54. |
| `CHECKOUT-MENU.FILLER-MATERIAL` | `string` | Any text | `AIR` | Bukkit `Material` name for background filler panes. Set to `AIR` to leave slots empty. |

### `CHECKOUT-MENU.BUTTONS`

#### `CHECKOUT-MENU.BUTTONS.MAIN`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CHECKOUT-MENU.BUTTONS.MAIN.SLOT` | `integer` | Any integer | `13` | Inventory slot, `0` is the top-left cell. |

##### `CHECKOUT-MENU.BUTTONS.MAIN.LORE`

###### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CHECKOUT-MENU.BUTTONS.MAIN.LORE.MONEY` | `string` | Any text | `&fCost: &a${price}` | Money. |
| `CHECKOUT-MENU.BUTTONS.MAIN.LORE.SHARD` | `string` | Any text | `&fCost: &#A303F9{price_formatted}` | Shard. |
| `CHECKOUT-MENU.BUTTONS.MAIN.LORE.DEFAULT` | `string` | Any text | `&fCost: &a${price}` | Default. |

#### `CHECKOUT-MENU.BUTTONS.CANCEL`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CHECKOUT-MENU.BUTTONS.CANCEL.SLOT` | `integer` | Any integer | `11` | Inventory slot, `0` is the top-left cell. |
| `CHECKOUT-MENU.BUTTONS.CANCEL.MATERIAL` | `string` | Any text | `RED_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `CHECKOUT-MENU.BUTTONS.CANCEL.NAME` | `string` | Any text | `&cCancel` | Display name shown to players. |
| `CHECKOUT-MENU.BUTTONS.CANCEL.LORE` | `string` | Any text | `&fLeave everything as it is` | Tooltip lines under the item name. |

#### `CHECKOUT-MENU.BUTTONS.CONFIRM`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CHECKOUT-MENU.BUTTONS.CONFIRM.SLOT` | `integer` | Any integer | `15` | Inventory slot, `0` is the top-left cell. |
| `CHECKOUT-MENU.BUTTONS.CONFIRM.MATERIAL` | `string` | Any text | `LIME_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `CHECKOUT-MENU.BUTTONS.CONFIRM.NAME` | `string` | Any text | `&aConfirm` | Display name shown to players. |
| `CHECKOUT-MENU.BUTTONS.CONFIRM.LORE` | `string` | Any text | `&fPay and take it` | Tooltip lines under the item name. |

#### `CHECKOUT-MENU.BUTTONS.AMOUNT-BUTTONS`

##### `CHECKOUT-MENU.BUTTONS.AMOUNT-BUTTONS.ADD`

###### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CHECKOUT-MENU.BUTTONS.AMOUNT-BUTTONS.ADD.MATERIAL` | `string` | Any text | `LIME_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |

###### `CHECKOUT-MENU.BUTTONS.AMOUNT-BUTTONS.ADD.PLUS-1`

###### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CHECKOUT-MENU.BUTTONS.AMOUNT-BUTTONS.ADD.PLUS-1.SLOT` | `integer` | Any integer | `24` | Inventory slot, `0` is the top-left cell. |
| `CHECKOUT-MENU.BUTTONS.AMOUNT-BUTTONS.ADD.PLUS-1.NAME` | `string` | Any text | `&a+1` | Display name shown to players. |
| `CHECKOUT-MENU.BUTTONS.AMOUNT-BUTTONS.ADD.PLUS-1.STEP` | `integer` | Any integer | `1` | Step. |

###### `CHECKOUT-MENU.BUTTONS.AMOUNT-BUTTONS.ADD.PLUS-10`

###### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CHECKOUT-MENU.BUTTONS.AMOUNT-BUTTONS.ADD.PLUS-10.SLOT` | `integer` | Any integer | `25` | Inventory slot, `0` is the top-left cell. |
| `CHECKOUT-MENU.BUTTONS.AMOUNT-BUTTONS.ADD.PLUS-10.NAME` | `string` | Any text | `&a+10` | Display name shown to players. |
| `CHECKOUT-MENU.BUTTONS.AMOUNT-BUTTONS.ADD.PLUS-10.STEP` | `integer` | Any integer | `10` | Step. |

###### `CHECKOUT-MENU.BUTTONS.AMOUNT-BUTTONS.ADD.FILL-64`

###### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CHECKOUT-MENU.BUTTONS.AMOUNT-BUTTONS.ADD.FILL-64.SLOT` | `integer` | Any integer | `26` | Inventory slot, `0` is the top-left cell. |
| `CHECKOUT-MENU.BUTTONS.AMOUNT-BUTTONS.ADD.FILL-64.NAME` | `string` | Any text | `&aFull Stack (64)` | Display name shown to players. |
| `CHECKOUT-MENU.BUTTONS.AMOUNT-BUTTONS.ADD.FILL-64.STEP` | `integer` | Any integer | `64` | Step. |

##### `CHECKOUT-MENU.BUTTONS.AMOUNT-BUTTONS.REMOVE`

###### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CHECKOUT-MENU.BUTTONS.AMOUNT-BUTTONS.REMOVE.MATERIAL` | `string` | Any text | `RED_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |

###### `CHECKOUT-MENU.BUTTONS.AMOUNT-BUTTONS.REMOVE.MINUS-1`

###### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CHECKOUT-MENU.BUTTONS.AMOUNT-BUTTONS.REMOVE.MINUS-1.SLOT` | `integer` | Any integer | `20` | Inventory slot, `0` is the top-left cell. |
| `CHECKOUT-MENU.BUTTONS.AMOUNT-BUTTONS.REMOVE.MINUS-1.NAME` | `string` | Any text | `&c-1` | Display name shown to players. |
| `CHECKOUT-MENU.BUTTONS.AMOUNT-BUTTONS.REMOVE.MINUS-1.STEP` | `integer` | Any integer | `1` | Step. |

###### `CHECKOUT-MENU.BUTTONS.AMOUNT-BUTTONS.REMOVE.MINUS-10`

###### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CHECKOUT-MENU.BUTTONS.AMOUNT-BUTTONS.REMOVE.MINUS-10.SLOT` | `integer` | Any integer | `19` | Inventory slot, `0` is the top-left cell. |
| `CHECKOUT-MENU.BUTTONS.AMOUNT-BUTTONS.REMOVE.MINUS-10.NAME` | `string` | Any text | `&c-10` | Display name shown to players. |
| `CHECKOUT-MENU.BUTTONS.AMOUNT-BUTTONS.REMOVE.MINUS-10.STEP` | `integer` | Any integer | `10` | Step. |

###### `CHECKOUT-MENU.BUTTONS.AMOUNT-BUTTONS.REMOVE.MINUS-64`

###### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CHECKOUT-MENU.BUTTONS.AMOUNT-BUTTONS.REMOVE.MINUS-64.SLOT` | `integer` | Any integer | `18` | Inventory slot, `0` is the top-left cell. |
| `CHECKOUT-MENU.BUTTONS.AMOUNT-BUTTONS.REMOVE.MINUS-64.NAME` | `string` | Any text | `&c-64` | Display name shown to players. |
| `CHECKOUT-MENU.BUTTONS.AMOUNT-BUTTONS.REMOVE.MINUS-64.STEP` | `integer` | Any integer | `64` | Step. |

### `CHECKOUT-MENU.AMOUNT-LIMITS`

#### `CHECKOUT-MENU.AMOUNT-LIMITS.TOTEM_OF_UNDYING`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CHECKOUT-MENU.AMOUNT-LIMITS.TOTEM_OF_UNDYING.MAXIMUM` | `integer` | Any integer | `1` | Maximum. |
| `CHECKOUT-MENU.AMOUNT-LIMITS.TOTEM_OF_UNDYING.MINIMUM` | `integer` | Any integer | `1` | Minimum. |
| `CHECKOUT-MENU.AMOUNT-LIMITS.TOTEM_OF_UNDYING.HIDE-AMOUNT-BUTTONS` | `boolean` | `true`, `false` | `true` | On/off for hide amount buttons. |

#### `CHECKOUT-MENU.AMOUNT-LIMITS.ENDER_PEARL`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CHECKOUT-MENU.AMOUNT-LIMITS.ENDER_PEARL.MAXIMUM` | `integer` | Any integer | `16` | Maximum. |
| `CHECKOUT-MENU.AMOUNT-LIMITS.ENDER_PEARL.MINIMUM` | `integer` | Any integer | `1` | Minimum. |

#### `CHECKOUT-MENU.AMOUNT-LIMITS.DEFAULT`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CHECKOUT-MENU.AMOUNT-LIMITS.DEFAULT.MAXIMUM` | `integer` | Any integer | `64` | Maximum. |
| `CHECKOUT-MENU.AMOUNT-LIMITS.DEFAULT.MINIMUM` | `integer` | Any integer | `1` | Minimum. |

### `CHECKOUT-MENU.MESSAGES`

#### `CHECKOUT-MENU.MESSAGES.SUCCESS`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CHECKOUT-MENU.MESSAGES.SUCCESS.MONEY` | `string` | Any text | `&7Yours: &e{Quantity} {item-name}&7, paid with &a${amount}` | Money. |
| `CHECKOUT-MENU.MESSAGES.SUCCESS.SHARDS` | `string` | Any text | `&7Yours: {item-name}&7, paid with &5{amount} shards` | Shards. |

#### `CHECKOUT-MENU.MESSAGES.ERROR`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CHECKOUT-MENU.MESSAGES.ERROR.MONEY-SHORT` | `string` | Any text | `&cYou can't afford that yet.` | Money short. |
| `CHECKOUT-MENU.MESSAGES.ERROR.SHARDS-SHORT` | `string` | Any text | `&cThat costs more shards than you have.` | Shards short. |
| `CHECKOUT-MENU.MESSAGES.ERROR.INVENTORY-FULL` | `string` | Any text | `&cMake some room in your inventory first.` | Inventory full. |

### `CHECKOUT-MENU.SOUNDS`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CHECKOUT-MENU.SOUNDS.SUCCESS` | `string` | Any text | `ENTITY_EXPERIENCE_ORB_PICKUP` | Success. |
| `CHECKOUT-MENU.SOUNDS.ERROR` | `string` | Any text | `ENTITY_VILLAGER_NO` | Error. |

<details>
<summary>Default <code>CHECKOUT-MENU</code> block as shipped</summary>

```yaml
CHECKOUT-MENU:
  TITLE: '&8Checkout'
  SIZE: 27
  BUTTONS:
    MAIN:
      SLOT: 13
      LORE:
        MONEY: '&fCost: &a${price}'
        SHARD: '&fCost: &#A303F9{price_formatted}'
        DEFAULT: '&fCost: &a${price}'
    CANCEL:
      SLOT: 11
      MATERIAL: RED_STAINED_GLASS_PANE
      NAME: '&cCancel'
      LORE: '&fLeave everything as it is'
    CONFIRM:
      SLOT: 15
      MATERIAL: LIME_STAINED_GLASS_PANE
      NAME: '&aConfirm'
      LORE: '&fPay and take it'
    AMOUNT-BUTTONS:
      ADD:
        MATERIAL: LIME_STAINED_GLASS_PANE
        PLUS-1:
          SLOT: 24
          NAME: '&a+1'
          STEP: 1
        PLUS-10:
          SLOT: 25
          NAME: '&a+10'
          STEP: 10
        FILL-64:
          SLOT: 26
          NAME: '&aFull Stack (64)'
          STEP: 64
      REMOVE:
        MATERIAL: RED_STAINED_GLASS_PANE
        MINUS-1:
          SLOT: 20
          NAME: '&c-1'
          STEP: 1
        MINUS-10:
          SLOT: 19
          NAME: '&c-10'
          STEP: 10
        MINUS-64:
          SLOT: 18
          NAME: '&c-64'
# ... section continues, see the file on disk for the full block
```

</details>

---

## Section: `KEYS-MENU`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `KEYS-MENU.TITLE` | `string` | Any text | `&8Your keys` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `KEYS-MENU.FILLER-MATERIAL` | `string` | Any text | `BLACK_STAINED_GLASS_PANE` | Filler material. |
| `KEYS-MENU.KEY-LORE` | `list` | A list of values | _list of 1 item_ | The key lore list. |

<details>
<summary>Default contents of <code>KEYS-MENU.KEY-LORE</code> (1 item)</summary>

```yaml
KEY-LORE:
  - '&7Keys: &f{keys}'
```

</details>

### `KEYS-MENU.EMPTY-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `KEYS-MENU.EMPTY-BUTTON.TITLE` | `string` | Any text | `&cNo crates` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `KEYS-MENU.EMPTY-BUTTON.MATERIAL` | `string` | Any text | `BARRIER` | Bukkit `Material` name for the icon. |
| `KEYS-MENU.EMPTY-BUTTON.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>KEYS-MENU.EMPTY-BUTTON.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&7No crate keys are available right now.'
```

</details>

<details>
<summary>Default <code>KEYS-MENU</code> block as shipped</summary>

```yaml
KEYS-MENU:
  TITLE: '&8Your keys'
  FILLER-MATERIAL: BLACK_STAINED_GLASS_PANE
  KEY-LORE:
  - '&7Keys: &f{keys}'
  EMPTY-BUTTON:
    TITLE: '&cNo crates'
    MATERIAL: BARRIER
    LORE:
    - '&7No crate keys are available right now.'
```

</details>

---

## Section: `PAY-PROMPT-MENU`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PAY-PROMPT-MENU.TITLE` | `string` | Any text | `&8Send this payment?` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `PAY-PROMPT-MENU.SIZE` | `integer` | Any integer | `27` | Chest size. Must be a multiple of 9 between 9 and 54. |

### `PAY-PROMPT-MENU.ACCEPT-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PAY-PROMPT-MENU.ACCEPT-BUTTON.TITLE` | `string` | Any text | `&#00FC00Confirm` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `PAY-PROMPT-MENU.ACCEPT-BUTTON.MATERIAL` | `string` | Any text | `LIME_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `PAY-PROMPT-MENU.ACCEPT-BUTTON.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>PAY-PROMPT-MENU.ACCEPT-BUTTON.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&7Send {amount} now'
```

</details>

### `PAY-PROMPT-MENU.DECLINE-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PAY-PROMPT-MENU.DECLINE-BUTTON.TITLE` | `string` | Any text | `&#FC0000Cancel` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `PAY-PROMPT-MENU.DECLINE-BUTTON.MATERIAL` | `string` | Any text | `RED_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `PAY-PROMPT-MENU.DECLINE-BUTTON.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>PAY-PROMPT-MENU.DECLINE-BUTTON.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&7Never mind'
```

</details>

### `PAY-PROMPT-MENU.PLAYER-HEAD`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PAY-PROMPT-MENU.PLAYER-HEAD.TITLE` | `string` | Any text | `&#00FC00{player}` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `PAY-PROMPT-MENU.PLAYER-HEAD.TAX-LORE` | `string` | Any text | `&7Tax ({percent}%): &f{tax}` | Only shown when PAYMENT-TAX-PERCENT in config.yml is above 0 |
| `PAY-PROMPT-MENU.PLAYER-HEAD.MATERIAL` | `string` | Any text | `PLAYER_HEAD` | Bukkit `Material` name for the icon. |

<details>
<summary>Default <code>PAY-PROMPT-MENU</code> block as shipped</summary>

```yaml
PAY-PROMPT-MENU:
  TITLE: '&8Send this payment?'
  SIZE: 27
  ACCEPT-BUTTON:
    TITLE: '&#00FC00Confirm'
    MATERIAL: LIME_STAINED_GLASS_PANE
    LORE:
    - '&7Send {amount} now'
  DECLINE-BUTTON:
    TITLE: '&#FC0000Cancel'
    MATERIAL: RED_STAINED_GLASS_PANE
    LORE:
    - '&7Never mind'
  PLAYER-HEAD:
    TITLE: '&#00FC00{player}'
    # Only shown when PAYMENT-TAX-PERCENT in config.yml is above 0
    TAX-LORE: '&7Tax ({percent}%): &f{tax}'
    MATERIAL: PLAYER_HEAD
```

</details>

---

## Section: `SELLALL-CONFIRM-MENU`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SELLALL-CONFIRM-MENU.TITLE` | `string` | Any text | `&8Confirm Sell All` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `SELLALL-CONFIRM-MENU.SIZE` | `integer` | Any integer | `27` | Chest size. Must be a multiple of 9 between 9 and 54. |
| `SELLALL-CONFIRM-MENU.FILLER-MATERIAL` | `string` | Any text | `GRAY_STAINED_GLASS_PANE` | Bukkit `Material` name for background filler panes. Set to `AIR` to leave slots empty. |

### `SELLALL-CONFIRM-MENU.ACCEPT-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SELLALL-CONFIRM-MENU.ACCEPT-BUTTON.TITLE` | `string` | Any text | `&#00FC00Confirm` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `SELLALL-CONFIRM-MENU.ACCEPT-BUTTON.MATERIAL` | `string` | Any text | `LIME_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `SELLALL-CONFIRM-MENU.ACCEPT-BUTTON.SLOT` | `integer` | Any integer | `15` | Inventory slot, `0` is the top-left cell. |
| `SELLALL-CONFIRM-MENU.ACCEPT-BUTTON.LORE` | `list` | A list of values | _list of 2 items_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>SELLALL-CONFIRM-MENU.ACCEPT-BUTTON.LORE</code> (2 items)</summary>

```yaml
LORE:
  - '&7Click to confirm to sell all'
  - '&7sellable items in your inventory.'
```

</details>

### `SELLALL-CONFIRM-MENU.DECLINE-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SELLALL-CONFIRM-MENU.DECLINE-BUTTON.TITLE` | `string` | Any text | `&#FC0000Cancel` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `SELLALL-CONFIRM-MENU.DECLINE-BUTTON.MATERIAL` | `string` | Any text | `RED_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `SELLALL-CONFIRM-MENU.DECLINE-BUTTON.SLOT` | `integer` | Any integer | `11` | Inventory slot, `0` is the top-left cell. |
| `SELLALL-CONFIRM-MENU.DECLINE-BUTTON.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>SELLALL-CONFIRM-MENU.DECLINE-BUTTON.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&7Never mind'
```

</details>

### `SELLALL-CONFIRM-MENU.INFO-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SELLALL-CONFIRM-MENU.INFO-BUTTON.TITLE` | `string` | Any text | `&#E69F00Sell All Items` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `SELLALL-CONFIRM-MENU.INFO-BUTTON.MATERIAL` | `string` | Any text | `CHEST` | Bukkit `Material` name for the icon. |
| `SELLALL-CONFIRM-MENU.INFO-BUTTON.SLOT` | `integer` | Any integer | `13` | Inventory slot, `0` is the top-left cell. |
| `SELLALL-CONFIRM-MENU.INFO-BUTTON.LORE` | `list` | A list of values | _list of 2 items_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>SELLALL-CONFIRM-MENU.INFO-BUTTON.LORE</code> (2 items)</summary>

```yaml
LORE:
  - '&7This will sell all sellable'
  - '&7items in your inventory.'
```

</details>

<details>
<summary>Default <code>SELLALL-CONFIRM-MENU</code> block as shipped</summary>

```yaml
SELLALL-CONFIRM-MENU:
  TITLE: '&8Confirm Sell All'
  SIZE: 27
  ACCEPT-BUTTON:
    TITLE: '&#00FC00Confirm'
    MATERIAL: LIME_STAINED_GLASS_PANE
    SLOT: 15
    LORE:
    - '&7Click to confirm to sell all'
    - '&7sellable items in your inventory.'
  DECLINE-BUTTON:
    TITLE: '&#FC0000Cancel'
    MATERIAL: RED_STAINED_GLASS_PANE
    SLOT: 11
    LORE:
    - '&7Never mind'
  INFO-BUTTON:
    TITLE: '&#E69F00Sell All Items'
    MATERIAL: CHEST
    SLOT: 13
    LORE:
    - '&7This will sell all sellable'
    - '&7items in your inventory.'
```

</details>

---

## Section: `SELL-SHULKERS-CONFIRM-MENU`

Asks before /sell and /sellhand sell what is in a shulker box, for players who have "Ask Before Selling Shulkers" on in /settings. {boxes}, {worth} and {worth_full} work in the texts.

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SELL-SHULKERS-CONFIRM-MENU.FILLER-MATERIAL` | `string` | Any text | `GRAY_STAINED_GLASS_PANE` | Filler material. |
| `SELL-SHULKERS-CONFIRM-MENU.TITLE` | `string` | Any text | `&8Sell what is in your shulkers?` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `SELL-SHULKERS-CONFIRM-MENU.SIZE` | `integer` | Any integer | `27` | Chest size. Must be a multiple of 9 between 9 and 54. |

### `SELL-SHULKERS-CONFIRM-MENU.ACCEPT-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SELL-SHULKERS-CONFIRM-MENU.ACCEPT-BUTTON.TITLE` | `string` | Any text | `&#00FC00Sell It` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `SELL-SHULKERS-CONFIRM-MENU.ACCEPT-BUTTON.MATERIAL` | `string` | Any text | `LIME_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `SELL-SHULKERS-CONFIRM-MENU.ACCEPT-BUTTON.SLOT` | `integer` | Any integer | `15` | Inventory slot, `0` is the top-left cell. |
| `SELL-SHULKERS-CONFIRM-MENU.ACCEPT-BUTTON.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>SELL-SHULKERS-CONFIRM-MENU.ACCEPT-BUTTON.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&7~&#00FC00$ &f{worth}'
```

</details>

### `SELL-SHULKERS-CONFIRM-MENU.DECLINE-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SELL-SHULKERS-CONFIRM-MENU.DECLINE-BUTTON.TITLE` | `string` | Any text | `&#FC0000Keep It` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `SELL-SHULKERS-CONFIRM-MENU.DECLINE-BUTTON.MATERIAL` | `string` | Any text | `RED_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `SELL-SHULKERS-CONFIRM-MENU.DECLINE-BUTTON.SLOT` | `integer` | Any integer | `11` | Inventory slot, `0` is the top-left cell. |
| `SELL-SHULKERS-CONFIRM-MENU.DECLINE-BUTTON.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>SELL-SHULKERS-CONFIRM-MENU.DECLINE-BUTTON.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&7The boxes are in your inventory'
```

</details>

### `SELL-SHULKERS-CONFIRM-MENU.INFO-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SELL-SHULKERS-CONFIRM-MENU.INFO-BUTTON.TITLE` | `string` | Any text | `&fShulker boxes: {boxes}` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `SELL-SHULKERS-CONFIRM-MENU.INFO-BUTTON.MATERIAL` | `string` | Any text | `SHULKER_BOX` | Bukkit `Material` name for the icon. |
| `SELL-SHULKERS-CONFIRM-MENU.INFO-BUTTON.SLOT` | `integer` | Any integer | `13` | Inventory slot, `0` is the top-left cell. |
| `SELL-SHULKERS-CONFIRM-MENU.INFO-BUTTON.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>SELL-SHULKERS-CONFIRM-MENU.INFO-BUTTON.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&7What nobody buys stays inside'
```

</details>

<details>
<summary>Default <code>SELL-SHULKERS-CONFIRM-MENU</code> block as shipped</summary>

```yaml
# Asks before /sell and /sellhand sell what is in a shulker box, for players who have "Ask Before
# Selling Shulkers" on in /settings. {boxes}, {worth} and {worth_full} work in the texts.
SELL-SHULKERS-CONFIRM-MENU:
  FILLER-MATERIAL: GRAY_STAINED_GLASS_PANE
  TITLE: '&8Sell what is in your shulkers?'
  SIZE: 27
  ACCEPT-BUTTON:
    TITLE: '&#00FC00Sell It'
    MATERIAL: LIME_STAINED_GLASS_PANE
    SLOT: 15
    LORE:
    - '&7~&#00FC00$ &f{worth}'
  DECLINE-BUTTON:
    TITLE: '&#FC0000Keep It'
    MATERIAL: RED_STAINED_GLASS_PANE
    SLOT: 11
    LORE:
    - '&7The boxes are in your inventory'
  INFO-BUTTON:
    TITLE: '&fShulker boxes: {boxes}'
    MATERIAL: SHULKER_BOX
    SLOT: 13
    LORE:
    - '&7What nobody buys stays inside'
```

</details>

---

## Section: `GUIDE-MENU`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `GUIDE-MENU.FILLER-MATERIAL` | `string` | Any text | `BLACK_STAINED_GLASS_PANE` | Filler material. |

### `GUIDE-MENU.NAVIGATION`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `GUIDE-MENU.NAVIGATION.BACK-SLOT` | `integer` | Any integer | `18` | Inventory slot, `0` is the top-left cell. |
| `GUIDE-MENU.NAVIGATION.PAGE-INFO-SLOT` | `integer` | Any integer | `22` | Inventory slot, `0` is the top-left cell. |
| `GUIDE-MENU.NAVIGATION.NEXT-SLOT` | `integer` | Any integer | `26` | Inventory slot, `0` is the top-left cell. |
| `GUIDE-MENU.NAVIGATION.PAGE-INFO-MATERIAL` | `string` | Any text | `BOOK` | Page info material. |
| `GUIDE-MENU.NAVIGATION.PAGE-INFO-NAME` | `string` | Any text | `&#00A4FCHelp Pages` | Page info name. |
| `GUIDE-MENU.NAVIGATION.PAGE-INFO-LORE` | `list` | A list of values | _list of 2 items_ | The page info lore list. |

<details>
<summary>Default contents of <code>GUIDE-MENU.NAVIGATION.PAGE-INFO-LORE</code> (2 items)</summary>

```yaml
PAGE-INFO-LORE:
  - '&7Page: &f{page}&7/&f{pages}'
  - '&7Click the arrows to keep reading.'
```

</details>

### `GUIDE-MENU.PAGES`

#### `GUIDE-MENU.PAGES.1`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `GUIDE-MENU.PAGES.1.TITLE` | `string` | Any text | `&8Server Guide` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `GUIDE-MENU.PAGES.1.SIZE` | `integer` | Any integer | `27` | Chest size. Must be a multiple of 9 between 9 and 54. |

##### `GUIDE-MENU.PAGES.1.BUTTONS`

###### Entry schema (7 entries)

Each entry under `GUIDE-MENU.PAGES.1.BUTTONS` is keyed by a name you choose, and every entry accepts the same options:

###### Shipped entries

| Entry key | `NAME` | `MATERIAL` | `SLOT` |
| :--- | :--- | :--- | :--- |
| `SERVER` | `&#00A4FCYour Server` | `LANTERN` | `10` |
| `ECONOMY` | `&#00A4FCEarning Money` | `GOLD_INGOT` | `11` |
| `RULES` | `&#00A4FCRules` | `KNOWLEDGE_BOOK` | `12` |
| `LEADERBOARDS` | `&#00A4FCTop Players` | `CLOCK` | `13` |
| `SHARDS` | `&#00A4FCShards` | `AMETHYST_SHARD` | `14` |
| `SETTINGS` | `&#00A4FCSettings` | `GRAY_DYE` | `15` |
| `RTP` | `&#00A4FCRandom Teleport` | `OAK_SAPLING` | `16` |

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `NAME` | `string` | Any text | Required | Display name shown to players. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `COMMAND` | `string` | Any text | Optional (5/7) | Console command, without a leading slash. Empty means none. |

#### `GUIDE-MENU.PAGES.2`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `GUIDE-MENU.PAGES.2.TITLE` | `string` | Any text | `&8Getting Started` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `GUIDE-MENU.PAGES.2.SIZE` | `integer` | Any integer | `27` | Chest size. Must be a multiple of 9 between 9 and 54. |

##### `GUIDE-MENU.PAGES.2.BUTTONS`

###### Entry schema (7 entries)

Each entry under `GUIDE-MENU.PAGES.2.BUTTONS` is keyed by a name you choose, and every entry accepts the same options:

###### Shipped entries

| Entry key | `NAME` | `MATERIAL` | `SLOT` |
| :--- | :--- | :--- | :--- |
| `START_HERE` | `&#00A4FCStart Here` | `BOOK` | `10` |
| `MONEY` | `&#00A4FCMake Money` | `GOLD_INGOT` | `11` |
| `HOMES` | `&#00A4FCHomes` | `RED_BED` | `12` |
| `TEAMS` | `&#00A4FCTeams` | `IRON_HELMET` | `13` |
| `COMBAT` | `&#00A4FCCombat Tips` | `DIAMOND_SWORD` | `14` |
| `SPAWN` | `&#00A4FCSpawn` | `COMPASS` | `15` |
| `RTP_GUIDE` | `&#00A4FCRTP Guide` | `OAK_SAPLING` | `16` |

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `NAME` | `string` | Any text | Required | Display name shown to players. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `COMMAND` | `string` | Any text | Optional (5/7) | Console command, without a leading slash. Empty means none. |
| `CLICK-MESSAGE` | `list` | A list of values | Optional (2/7) | The click message list. |

#### `GUIDE-MENU.PAGES.3`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `GUIDE-MENU.PAGES.3.TITLE` | `string` | Any text | `&8Useful Commands` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `GUIDE-MENU.PAGES.3.SIZE` | `integer` | Any integer | `27` | Chest size. Must be a multiple of 9 between 9 and 54. |

##### `GUIDE-MENU.PAGES.3.BUTTONS`

###### Entry schema (7 entries)

Each entry under `GUIDE-MENU.PAGES.3.BUTTONS` is keyed by a name you choose, and every entry accepts the same options:

###### Shipped entries

| Entry key | `NAME` | `MATERIAL` | `SLOT` |
| :--- | :--- | :--- | :--- |
| `SHOP` | `&#00A4FCShop` | `EMERALD` | `10` |
| `SELL` | `&#00A4FCSell` | `CHEST` | `11` |
| `TPA` | `&#00A4FCTeleport Requests` | `ENDER_PEARL` | `12` |
| `LEADERBOARDS_GUIDE` | `&#00A4FCTop Players` | `CLOCK` | `13` |
| `SETTINGS_GUIDE` | `&#00A4FCSettings` | `GRAY_DYE` | `14` |
| `RULES_GUIDE` | `&#00A4FCRules` | `KNOWLEDGE_BOOK` | `15` |
| `SOCIAL_GUIDE` | `&#00A4FCSocial & Media` | `PINK_DYE` | `16` |

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `NAME` | `string` | Any text | Required | Display name shown to players. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `COMMAND` | `string` | Any text | Optional (6/7) | Console command, without a leading slash. Empty means none. |
| `CLICK-MESSAGE` | `list` | A list of values | Optional (1/7) | The click message list. |

<details>
<summary>Default <code>GUIDE-MENU</code> block as shipped</summary>

```yaml
GUIDE-MENU:
  FILLER-MATERIAL: BLACK_STAINED_GLASS_PANE
  NAVIGATION:
    BACK-SLOT: 18
    PAGE-INFO-SLOT: 22
    NEXT-SLOT: 26
    PAGE-INFO-MATERIAL: BOOK
    PAGE-INFO-NAME: '&#00A4FCHelp Pages'
    PAGE-INFO-LORE:
    - '&7Page: &f{page}&7/&f{pages}'
    - '&7Click the arrows to keep reading.'
  PAGES:
    '1':
      TITLE: '&8Server Guide'
      SIZE: 27
      BUTTONS:
        SERVER:
          MATERIAL: LANTERN
          SLOT: 10
          NAME: '&#00A4FCYour Server'
          LORE:
          - '&fA survival world with its own economy.'
          - '&fSettle down and make your name.'
          - ''
          - '&7Fighting: &callowed'
          - '&7Difficulty: &chard'
          - '&7Items on death: &cdropped'
        ECONOMY:
          MATERIAL: GOLD_INGOT
          SLOT: 11
          NAME: '&#00A4FCEarning Money'
          LORE:
          - '&fTurn crops, ores and mob drops into money.'
          - '&fSpend it on gear, or on what others sell.'
          - ''
          - '&7Type &f/sell &7or &f/auctionhouse'
        RULES:
          MATERIAL: KNOWLEDGE_BOOK
          SLOT: 12
          NAME: '&#00A4FCRules'
          LORE:
          - '&fA short list that keeps things fair.'
          - '&fBreaking it can get you banned.'
          - ''
          - '&7Type &f/rules'
          COMMAND: rules
        LEADERBOARDS:
          MATERIAL: CLOCK
# ... section continues, see the file on disk for the full block
```

</details>

---

## Section: `RULE-PAGES-MENU`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `RULE-PAGES-MENU.TITLE` | `string` | Any text | `&8Rules` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `RULE-PAGES-MENU.SIZE` | `integer` | Any integer | `27` | Chest size. Must be a multiple of 9 between 9 and 54. |
| `RULE-PAGES-MENU.FILLER-MATERIAL` | `string` | Any text | `BLACK_STAINED_GLASS_PANE` | Bukkit `Material` name for background filler panes. Set to `AIR` to leave slots empty. |

### `RULE-PAGES-MENU.BUTTONS`

#### `RULE-PAGES-MENU.BUTTONS.RULE_1`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `RULE-PAGES-MENU.BUTTONS.RULE_1.MATERIAL` | `string` | Any text | `KNOWLEDGE_BOOK` | Bukkit `Material` name for the icon. |
| `RULE-PAGES-MENU.BUTTONS.RULE_1.SLOT` | `integer` | Any integer | `12` | Inventory slot, `0` is the top-left cell. |
| `RULE-PAGES-MENU.BUTTONS.RULE_1.NAME` | `string` | Any text | `&#00A4FCPlaying Fair` | Display name shown to players. |
| `RULE-PAGES-MENU.BUTTONS.RULE_1.LORE` | `list` | A list of values | _list of 8 items_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>RULE-PAGES-MENU.BUTTONS.RULE_1.LORE</code> (8 items)</summary>

```yaml
LORE:
  - '&#00A4FC● &fPlay without cheats or hacked clients'
  - '&#00A4FC● &fNo mods that show ores, players or health'
  - '&#00A4FC● &fNo macros and no auto-clickers'
  - '&#00A4FC● &fFound a bug? Report it, don''t use it'
  - '&#00A4FC● &fNo duplicated items'
  - '&#00A4FC● &fNo sales for real money'
  - '&#00A4FC● &fDon''t look up the world seed'
  - '&#00A4FC● &fOne person, one account'
```

</details>

#### `RULE-PAGES-MENU.BUTTONS.RULE_2`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `RULE-PAGES-MENU.BUTTONS.RULE_2.MATERIAL` | `string` | Any text | `KNOWLEDGE_BOOK` | Bukkit `Material` name for the icon. |
| `RULE-PAGES-MENU.BUTTONS.RULE_2.SLOT` | `integer` | Any integer | `14` | Inventory slot, `0` is the top-left cell. |
| `RULE-PAGES-MENU.BUTTONS.RULE_2.NAME` | `string` | Any text | `&#00A4FCGetting Along` | Display name shown to players. |
| `RULE-PAGES-MENU.BUTTONS.RULE_2.LORE` | `list` | A list of values | _list of 9 items_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>RULE-PAGES-MENU.BUTTONS.RULE_2.LORE</code> (9 items)</summary>

```yaml
LORE:
  - '&#00A4FC● &fBe kind, no insults and no hate'
  - '&#00A4FC● &fNo threats, not even as a joke'
  - '&#00A4FC● &fDon''t flood the chat'
  - '&#00A4FC● &fNo ads for other servers'
  - '&#00A4FC● &fKeep private details of others private'
  - '&#00A4FC● &fDon''t pose as staff'
  - '&#00A4FC● &fBanned? Appeal, don''t switch accounts'
  - '&#00A4FC● &fSaw a cheater? Tell us on Discord:'
  - '  &#F97603discord.gg/yourserver'
```

</details>

<details>
<summary>Default <code>RULE-PAGES-MENU</code> block as shipped</summary>

```yaml
RULE-PAGES-MENU:
  TITLE: '&8Rules'
  SIZE: 27
  BUTTONS:
    RULE_1:
      MATERIAL: KNOWLEDGE_BOOK
      SLOT: 12
      NAME: '&#00A4FCPlaying Fair'
      LORE:
      - "&#00A4FC● &fPlay without cheats or hacked clients"
      - "&#00A4FC● &fNo mods that show ores, players or health"
      - "&#00A4FC● &fNo macros and no auto-clickers"
      - "&#00A4FC● &fFound a bug? Report it, don't use it"
      - "&#00A4FC● &fNo duplicated items"
      - "&#00A4FC● &fNo sales for real money"
      - "&#00A4FC● &fDon't look up the world seed"
      - "&#00A4FC● &fOne person, one account"
    RULE_2:
      MATERIAL: KNOWLEDGE_BOOK
      SLOT: 14
      NAME: '&#00A4FCGetting Along'
      LORE:
      - "&#00A4FC● &fBe kind, no insults and no hate"
      - "&#00A4FC● &fNo threats, not even as a joke"
      - "&#00A4FC● &fDon't flood the chat"
      - "&#00A4FC● &fNo ads for other servers"
      - "&#00A4FC● &fKeep private details of others private"
      - "&#00A4FC● &fDon't pose as staff"
      - "&#00A4FC● &fBanned? Appeal, don't switch accounts"
      - "&#00A4FC● &fSaw a cheater? Tell us on Discord:"
      - '  &#F97603discord.gg/yourserver'
```

</details>

---

## Section: `AFK-PICKER-MENU`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `AFK-PICKER-MENU.TITLE` | `string` | Any text | `&8Pick an AFK Area` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `AFK-PICKER-MENU.SIZE` | `integer` | Any integer | `54` | Chest size. Must be a multiple of 9 between 9 and 54. |

### `AFK-PICKER-MENU.ANY-AREA-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `AFK-PICKER-MENU.ANY-AREA-BUTTON.SLOT` | `integer` | Any integer | `49` | Inventory slot, `0` is the top-left cell. |
| `AFK-PICKER-MENU.ANY-AREA-BUTTON.MATERIAL` | `string` | Any text | `AMETHYST_BLOCK` | Bukkit `Material` name for the icon. |
| `AFK-PICKER-MENU.ANY-AREA-BUTTON.DISPLAY-NAME` | `string` | Any text | `&#A303F9AFK` | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `AFK-PICKER-MENU.ANY-AREA-BUTTON.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>AFK-PICKER-MENU.ANY-AREA-BUTTON.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&fPicks any AFK area for you'
```

</details>

### `AFK-PICKER-MENU.AREAS`

#### `AFK-PICKER-MENU.AREAS.1`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `AFK-PICKER-MENU.AREAS.1.SLOT` | `integer` | Any integer | `0` | Inventory slot, `0` is the top-left cell. |
| `AFK-PICKER-MENU.AREAS.1.MATERIAL` | `string` | Any text | `ITEM_FRAME` | Bukkit `Material` name for the icon. |
| `AFK-PICKER-MENU.AREAS.1.DISPLAY-NAME` | `string` | Any text | `&#A303F9AFK #1` | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `AFK-PICKER-MENU.AREAS.1.LORE` | `list` | A list of values | _list of 3 items_ | Tooltip lines under the item name. |
| `AFK-PICKER-MENU.AREAS.1.CUBOID` | `string` | Any text | `afk1` | Cuboid. |
| `AFK-PICKER-MENU.AREAS.1.LOCATION` | `integer` | Any integer | `1` | Location. |

<details>
<summary>Default contents of <code>AFK-PICKER-MENU.AREAS.1.LORE</code> (3 items)</summary>

```yaml
LORE:
  - '&8{players}/200'
  - '&7Takes you to this'
  - '&7AFK area.'
```

</details>

#### `AFK-PICKER-MENU.AREAS.2`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `AFK-PICKER-MENU.AREAS.2.SLOT` | `integer` | Any integer | `1` | Inventory slot, `0` is the top-left cell. |
| `AFK-PICKER-MENU.AREAS.2.MATERIAL` | `string` | Any text | `ITEM_FRAME` | Bukkit `Material` name for the icon. |
| `AFK-PICKER-MENU.AREAS.2.DISPLAY-NAME` | `string` | Any text | `&#A303F9AFK #2` | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `AFK-PICKER-MENU.AREAS.2.LORE` | `list` | A list of values | _list of 3 items_ | Tooltip lines under the item name. |
| `AFK-PICKER-MENU.AREAS.2.CUBOID` | `string` | Any text | `afk2` | Cuboid. |
| `AFK-PICKER-MENU.AREAS.2.LOCATION` | `integer` | Any integer | `2` | Location. |

<details>
<summary>Default contents of <code>AFK-PICKER-MENU.AREAS.2.LORE</code> (3 items)</summary>

```yaml
LORE:
  - '&8{players}/200'
  - '&7Takes you to this'
  - '&7AFK area.'
```

</details>

<details>
<summary>Default <code>AFK-PICKER-MENU</code> block as shipped</summary>

```yaml
AFK-PICKER-MENU:
  TITLE: '&8Pick an AFK Area'
  SIZE: 54
  ANY-AREA-BUTTON:
    SLOT: 49
    MATERIAL: AMETHYST_BLOCK
    DISPLAY-NAME: '&#A303F9AFK'
    LORE:
    - '&fPicks any AFK area for you'
  AREAS:
    '1':
      SLOT: 0
      MATERIAL: ITEM_FRAME
      DISPLAY-NAME: '&#A303F9AFK #1'
      LORE:
      - '&8{players}/200'
      - '&7Takes you to this'
      - '&7AFK area.'
      CUBOID: afk1
      LOCATION: 1
    '2':
      SLOT: 1
      MATERIAL: ITEM_FRAME
      DISPLAY-NAME: '&#A303F9AFK #2'
      LORE:
      - '&8{players}/200'
      - '&7Takes you to this'
      - '&7AFK area.'
      CUBOID: afk2
      LOCATION: 2
```

</details>

---

## Section: `SPAWN-PICKER-MENU`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SPAWN-PICKER-MENU.TITLE` | `string` | Any text | `&8Pick a Spawn Area` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `SPAWN-PICKER-MENU.SIZE` | `integer` | Any integer | `54` | Chest size. Must be a multiple of 9 between 9 and 54. |

### `SPAWN-PICKER-MENU.ANY-AREA-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SPAWN-PICKER-MENU.ANY-AREA-BUTTON.SLOT` | `integer` | Any integer | `49` | Inventory slot, `0` is the top-left cell. |
| `SPAWN-PICKER-MENU.ANY-AREA-BUTTON.MATERIAL` | `string` | Any text | `LIGHT_BLUE_GLAZED_TERRACOTTA` | Bukkit `Material` name for the icon. |
| `SPAWN-PICKER-MENU.ANY-AREA-BUTTON.DISPLAY-NAME` | `string` | Any text | `&#00A4FCSpawn` | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `SPAWN-PICKER-MENU.ANY-AREA-BUTTON.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>SPAWN-PICKER-MENU.ANY-AREA-BUTTON.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&fPicks any spawn area for you'
```

</details>

### `SPAWN-PICKER-MENU.AREAS`

#### `SPAWN-PICKER-MENU.AREAS.1`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SPAWN-PICKER-MENU.AREAS.1.SLOT` | `integer` | Any integer | `0` | Inventory slot, `0` is the top-left cell. |
| `SPAWN-PICKER-MENU.AREAS.1.MATERIAL` | `string` | Any text | `ITEM_FRAME` | Bukkit `Material` name for the icon. |
| `SPAWN-PICKER-MENU.AREAS.1.DISPLAY-NAME` | `string` | Any text | `&#00A4FCSpawn #1` | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `SPAWN-PICKER-MENU.AREAS.1.LORE` | `list` | A list of values | _list of 3 items_ | Tooltip lines under the item name. |
| `SPAWN-PICKER-MENU.AREAS.1.CUBOID` | `string` | Any text | `spawn1` | Cuboid. |
| `SPAWN-PICKER-MENU.AREAS.1.LOCATION` | `integer` | Any integer | `1` | Location. |

<details>
<summary>Default contents of <code>SPAWN-PICKER-MENU.AREAS.1.LORE</code> (3 items)</summary>

```yaml
LORE:
  - '&8{players}/200'
  - '&7Takes you to this'
  - '&7spawn area.'
```

</details>

#### `SPAWN-PICKER-MENU.AREAS.2`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SPAWN-PICKER-MENU.AREAS.2.SLOT` | `integer` | Any integer | `1` | Inventory slot, `0` is the top-left cell. |
| `SPAWN-PICKER-MENU.AREAS.2.MATERIAL` | `string` | Any text | `ITEM_FRAME` | Bukkit `Material` name for the icon. |
| `SPAWN-PICKER-MENU.AREAS.2.DISPLAY-NAME` | `string` | Any text | `&#00A4FCSpawn #2` | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `SPAWN-PICKER-MENU.AREAS.2.LORE` | `list` | A list of values | _list of 3 items_ | Tooltip lines under the item name. |
| `SPAWN-PICKER-MENU.AREAS.2.CUBOID` | `string` | Any text | `spawn2` | Cuboid. |
| `SPAWN-PICKER-MENU.AREAS.2.LOCATION` | `integer` | Any integer | `2` | Location. |

<details>
<summary>Default contents of <code>SPAWN-PICKER-MENU.AREAS.2.LORE</code> (3 items)</summary>

```yaml
LORE:
  - '&8{players}/200'
  - '&7Takes you to this'
  - '&7spawn area.'
```

</details>

<details>
<summary>Default <code>SPAWN-PICKER-MENU</code> block as shipped</summary>

```yaml
SPAWN-PICKER-MENU:
  TITLE: '&8Pick a Spawn Area'
  SIZE: 54
  ANY-AREA-BUTTON:
    SLOT: 49
    MATERIAL: LIGHT_BLUE_GLAZED_TERRACOTTA
    DISPLAY-NAME: '&#00A4FCSpawn'
    LORE:
    - '&fPicks any spawn area for you'
  AREAS:
    '1':
      SLOT: 0
      MATERIAL: ITEM_FRAME
      DISPLAY-NAME: '&#00A4FCSpawn #1'
      LORE:
      - '&8{players}/200'
      - '&7Takes you to this'
      - '&7spawn area.'
      CUBOID: spawn1
      LOCATION: 1
    '2':
      SLOT: 1
      MATERIAL: ITEM_FRAME
      DISPLAY-NAME: '&#00A4FCSpawn #2'
      LORE:
      - '&8{players}/200'
      - '&7Takes you to this'
      - '&7spawn area.'
      CUBOID: spawn2
      LOCATION: 2
```

</details>

---

## Section: `PROFILE-VIEWER-MENU`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PROFILE-VIEWER-MENU.TITLE` | `string` | Any text | `&8Profile of {username}` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `PROFILE-VIEWER-MENU.SIZE` | `integer` | Any integer | `54` | Chest size. Must be a multiple of 9 between 9 and 54. |

### `PROFILE-VIEWER-MENU.BUTTONS`

#### Entry schema (5 entries)

Each entry under `PROFILE-VIEWER-MENU.BUTTONS` is keyed by a name you choose, and every entry accepts the same options:

#### Shipped entries

| Entry key | `DISPLAY-NAME` | `MATERIAL` | `SLOT` |
| :--- | :--- | :--- | :--- |
| `SUMMARY` | `&#6BF18D{username}` | `PLAYER_HEAD` | `4` |
| `HOMES` | `&#6BF18DHomes` | `RED_BED` | `40` |
| `CURRENT-LOCATION` | `&#6BF18DCurrent Location` | `COMPASS` | `41` |
| `PUNISHMENTS` | `&#6BF18DPunishments` | `IRON_BARS` | `42` |
| `REFRESH` | `&#6BF18DRefresh` | `CLOCK` | `49` |

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `DISPLAY-NAME` | `string` | Any text | Required | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `DISPLAY-NAME-OFFLINE` | `string` | Any text | Optional (1/5) | Display name offline. |
| `LORE-OFFLINE` | `list` | A list of values | Optional (1/5) | The lore offline list. |

<details>
<summary>Default <code>PROFILE-VIEWER-MENU</code> block as shipped</summary>

```yaml
PROFILE-VIEWER-MENU:
  TITLE: '&8Profile of {username}'
  SIZE: 54
  BUTTONS:
    SUMMARY:
      SLOT: 4
      MATERIAL: PLAYER_HEAD
      DISPLAY-NAME: '&#6BF18D{username}'
      LORE:
      - '&7Status: &f{status}'
      - '&7Team: &f{team}'
      - '&7Homes: &f{homes}'
      - '&7AFK: &f{afk}'
      - '&7Location: &f{world} ({x}, {y}, {z})'
    HOMES:
      SLOT: 40
      MATERIAL: RED_BED
      DISPLAY-NAME: '&#6BF18DHomes'
      LORE:
      - '&7View and navigate through this player''s homes'
      - '&7Homes saved: &f{homes}'
      - '&aShow the list'
    CURRENT-LOCATION:
      SLOT: 41
      MATERIAL: COMPASS
      DISPLAY-NAME: '&#6BF18DCurrent Location'
      DISPLAY-NAME-OFFLINE: '&cCurrent Location'
      LORE:
      - '&7{world} ({x}, {y}, {z})'
      - '&aTravel there'
      LORE-OFFLINE:
      - '&7This player is offline right now.'
    PUNISHMENTS:
      SLOT: 42
      MATERIAL: IRON_BARS
      DISPLAY-NAME: '&#6BF18DPunishments'
      LORE:
      - '&7View this player''s punishment history'
      - '&aShow the list'
    REFRESH:
      SLOT: 49
      MATERIAL: CLOCK
      DISPLAY-NAME: '&#6BF18DRefresh'
      LORE:
      - '&7Reload this player''s profile'
```

</details>

---

## Section: `PROFILE-VIEWER-HOMES-MENU`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PROFILE-VIEWER-HOMES-MENU.TITLE` | `string` | Any text | `&8{username}'s Homes` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `PROFILE-VIEWER-HOMES-MENU.SIZE` | `integer` | Any integer | `54` | Chest size. Must be a multiple of 9 between 9 and 54. |
| `PROFILE-VIEWER-HOMES-MENU.ENTRIES-PER-PAGE` | `integer` | Any integer | `45` | Entries per page. |

### Entry schema (6 entries)

Each entry under `PROFILE-VIEWER-HOMES-MENU` is keyed by a name you choose, and every entry accepts the same options:

### Shipped entries

| Entry key | `DISPLAY-NAME` | `MATERIAL` |
| :--- | :--- | :--- |
| `HOME-BUTTON` | `&b{name}` | `LIGHT_BLUE_BED` |
| `INVALID-HOME-BUTTON` | `&c{name}` | `BARRIER` |
| `EMPTY-BUTTON` | `&cNo Homes` | `BARRIER` |
| `RETURN-BUTTON` | `&cBack` | `RED_STAINED_GLASS_PANE` |
| `CLOSE-BUTTON` | `&cClose` | `RED_STAINED_GLASS_PANE` |
| `RELOAD-BUTTON` | `&#6BF18DRefresh` | `CLOCK` |

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `DISPLAY-NAME` | `string` | Any text | Required | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |

<details>
<summary>Default <code>PROFILE-VIEWER-HOMES-MENU</code> block as shipped</summary>

```yaml
PROFILE-VIEWER-HOMES-MENU:
  TITLE: '&8{username}''s Homes'
  SIZE: 54
  ENTRIES-PER-PAGE: 45
  HOME-BUTTON:
    MATERIAL: LIGHT_BLUE_BED
    DISPLAY-NAME: '&b{name}'
    LORE:
    - '&7World: &f{world}'
    - '&7X: &f{x} &7Y: &f{y} &7Z: &f{z}'
    - '&aTravel there'
  INVALID-HOME-BUTTON:
    MATERIAL: BARRIER
    DISPLAY-NAME: '&c{name}'
    LORE:
    - '&7This home points to an unavailable world.'
  EMPTY-BUTTON:
    MATERIAL: BARRIER
    DISPLAY-NAME: '&cNo Homes'
    LORE:
    - '&7This player has no homes saved.'
  RETURN-BUTTON:
    MATERIAL: RED_STAINED_GLASS_PANE
    DISPLAY-NAME: '&cBack'
    LORE:
    - '&7Return to the main profile viewer'
  CLOSE-BUTTON:
    MATERIAL: RED_STAINED_GLASS_PANE
    DISPLAY-NAME: '&cClose'
    LORE:
    - '&7Close this home list'
  RELOAD-BUTTON:
    MATERIAL: CLOCK
    DISPLAY-NAME: '&#6BF18DRefresh'
    LORE:
    - '&7Reload this player''s homes'
```

</details>

---

## Section: `PUNISHMENT-HISTORY-MENU`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PUNISHMENT-HISTORY-MENU.TITLE` | `string` | Any text | `&8Record of {player}` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `PUNISHMENT-HISTORY-MENU.SIZE` | `integer` | Any integer | `54` | Chest size. Must be a multiple of 9 between 9 and 54. |
| `PUNISHMENT-HISTORY-MENU.ENTRIES-PER-PAGE` | `integer` | Any integer | `45` | Entries per page. |

### `PUNISHMENT-HISTORY-MENU.BUTTONS`

#### `PUNISHMENT-HISTORY-MENU.BUTTONS.BACK`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PUNISHMENT-HISTORY-MENU.BUTTONS.BACK.MATERIAL` | `string` | Any text | `ARROW` | Bukkit `Material` name for the icon. |
| `PUNISHMENT-HISTORY-MENU.BUTTONS.BACK.DISPLAY-NAME` | `string` | Any text | `&cBack` | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `PUNISHMENT-HISTORY-MENU.BUTTONS.BACK.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>PUNISHMENT-HISTORY-MENU.BUTTONS.BACK.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&7Back to where you came from'
```

</details>

#### `PUNISHMENT-HISTORY-MENU.BUTTONS.FILTER-STATE`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PUNISHMENT-HISTORY-MENU.BUTTONS.FILTER-STATE.MATERIAL` | `string` | Any text | `HOPPER` | Bukkit `Material` name for the icon. |
| `PUNISHMENT-HISTORY-MENU.BUTTONS.FILTER-STATE.DISPLAY-NAME` | `string` | Any text | `&#6BF18DState Filter` | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `PUNISHMENT-HISTORY-MENU.BUTTONS.FILTER-STATE.LORE` | `list` | A list of values | _list of 2 items_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>PUNISHMENT-HISTORY-MENU.BUTTONS.FILTER-STATE.LORE</code> (2 items)</summary>

```yaml
LORE:
  - '&7Current: &f{state_filter}'
  - '&aNext option'
```

</details>

#### `PUNISHMENT-HISTORY-MENU.BUTTONS.FILTER-TYPE`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PUNISHMENT-HISTORY-MENU.BUTTONS.FILTER-TYPE.MATERIAL` | `string` | Any text | `BOOK` | Bukkit `Material` name for the icon. |
| `PUNISHMENT-HISTORY-MENU.BUTTONS.FILTER-TYPE.DISPLAY-NAME` | `string` | Any text | `&#6BF18DType Filter` | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `PUNISHMENT-HISTORY-MENU.BUTTONS.FILTER-TYPE.LORE` | `list` | A list of values | _list of 2 items_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>PUNISHMENT-HISTORY-MENU.BUTTONS.FILTER-TYPE.LORE</code> (2 items)</summary>

```yaml
LORE:
  - '&7Current: &f{type_filter}'
  - '&aNext option'
```

</details>

#### `PUNISHMENT-HISTORY-MENU.BUTTONS.REFRESH`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PUNISHMENT-HISTORY-MENU.BUTTONS.REFRESH.MATERIAL` | `string` | Any text | `CLOCK` | Bukkit `Material` name for the icon. |
| `PUNISHMENT-HISTORY-MENU.BUTTONS.REFRESH.DISPLAY-NAME` | `string` | Any text | `&#6BF18DRefresh` | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `PUNISHMENT-HISTORY-MENU.BUTTONS.REFRESH.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>PUNISHMENT-HISTORY-MENU.BUTTONS.REFRESH.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&7Reload this player''s punishment history'
```

</details>

### `PUNISHMENT-HISTORY-MENU.PUNISHMENT-ITEM`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PUNISHMENT-HISTORY-MENU.PUNISHMENT-ITEM.DISPLAY-NAME` | `string` | Any text | `{status_color}{type}` | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `PUNISHMENT-HISTORY-MENU.PUNISHMENT-ITEM.LORE` | `list` | A list of values | _list of 11 items_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>PUNISHMENT-HISTORY-MENU.PUNISHMENT-ITEM.LORE</code> (11 items)</summary>

```yaml
LORE:
  - '&7Reason: &f{reason}'
  - '&7Given by: &f{issuer}'
  - '&7Date: &f{issued_at}'
  - '&7Ends: &f{expires_at}'
  - '&7Status: {status_color}{status}'
  - '&7Lifted by: &f{removed_by}'
  - '&7Lifted because: &f{removal_reason}'
  - '&7Lifted on: &f{removed_at}'
  - '&7ID: &f#{id}'
  - ''
  - '&cShift-right-click to delete this record'
```

</details>

#### `PUNISHMENT-HISTORY-MENU.PUNISHMENT-ITEM.MATERIALS`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PUNISHMENT-HISTORY-MENU.PUNISHMENT-ITEM.MATERIALS.BAN` | `string` | Any text | `IRON_BARS` | Ban. |
| `PUNISHMENT-HISTORY-MENU.PUNISHMENT-ITEM.MATERIALS.MUTE` | `string` | Any text | `PAPER` | Mute. |
| `PUNISHMENT-HISTORY-MENU.PUNISHMENT-ITEM.MATERIALS.VOICE_MUTE` | `string` | Any text | `NOTE_BLOCK` | Voice mute. |
| `PUNISHMENT-HISTORY-MENU.PUNISHMENT-ITEM.MATERIALS.WARN` | `string` | Any text | `YELLOW_DYE` | Warn. |
| `PUNISHMENT-HISTORY-MENU.PUNISHMENT-ITEM.MATERIALS.KICK` | `string` | Any text | `LEATHER_BOOTS` | Kick. |
| `PUNISHMENT-HISTORY-MENU.PUNISHMENT-ITEM.MATERIALS.BLACKLIST` | `string` | Any text | `BARRIER` | Blacklist. |

### `PUNISHMENT-HISTORY-MENU.EMPTY-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PUNISHMENT-HISTORY-MENU.EMPTY-BUTTON.MATERIAL` | `string` | Any text | `BARRIER` | Bukkit `Material` name for the icon. |
| `PUNISHMENT-HISTORY-MENU.EMPTY-BUTTON.DISPLAY-NAME` | `string` | Any text | `&cA clean record` | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `PUNISHMENT-HISTORY-MENU.EMPTY-BUTTON.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>PUNISHMENT-HISTORY-MENU.EMPTY-BUTTON.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&7This player has no punishment records.'
```

</details>

<details>
<summary>Default <code>PUNISHMENT-HISTORY-MENU</code> block as shipped</summary>

```yaml
PUNISHMENT-HISTORY-MENU:
  TITLE: '&8Record of {player}'
  SIZE: 54
  ENTRIES-PER-PAGE: 45
  BUTTONS:
    BACK:
      MATERIAL: ARROW
      DISPLAY-NAME: '&cBack'
      LORE:
      - '&7Back to where you came from'
    FILTER-STATE:
      MATERIAL: HOPPER
      DISPLAY-NAME: '&#6BF18DState Filter'
      LORE:
      - '&7Current: &f{state_filter}'
      - '&aNext option'
    FILTER-TYPE:
      MATERIAL: BOOK
      DISPLAY-NAME: '&#6BF18DType Filter'
      LORE:
      - '&7Current: &f{type_filter}'
      - '&aNext option'
    REFRESH:
      MATERIAL: CLOCK
      DISPLAY-NAME: '&#6BF18DRefresh'
      LORE:
      - '&7Reload this player''s punishment history'
  PUNISHMENT-ITEM:
    MATERIALS:
      BAN: IRON_BARS
      MUTE: PAPER
      VOICE_MUTE: NOTE_BLOCK
      WARN: YELLOW_DYE
      KICK: LEATHER_BOOTS
      BLACKLIST: BARRIER
    DISPLAY-NAME: '{status_color}{type}'
    LORE:
    - '&7Reason: &f{reason}'
    - '&7Given by: &f{issuer}'
    - '&7Date: &f{issued_at}'
    - '&7Ends: &f{expires_at}'
    - '&7Status: {status_color}{status}'
    - '&7Lifted by: &f{removed_by}'
    - '&7Lifted because: &f{removal_reason}'
    - '&7Lifted on: &f{removed_at}'
    - '&7ID: &f#{id}'
    - ''
    - '&cShift-right-click to delete this record'
# ... section continues, see the file on disk for the full block
```

</details>

---

## Section: `PUNISHMENTS-LIST-MENU`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PUNISHMENTS-LIST-MENU.TITLE` | `string` | Any text | `&8All Punishments` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `PUNISHMENTS-LIST-MENU.SIZE` | `integer` | Any integer | `54` | Chest size. Must be a multiple of 9 between 9 and 54. |
| `PUNISHMENTS-LIST-MENU.ENTRIES-PER-PAGE` | `integer` | Any integer | `45` | Entries per page. |

### `PUNISHMENTS-LIST-MENU.BUTTONS`

#### Entry schema (6 entries)

Each entry under `PUNISHMENTS-LIST-MENU.BUTTONS` is keyed by a name you choose, and every entry accepts the same options:

#### Shipped entries

| Entry key | `DISPLAY-NAME` | `MATERIAL` |
| :--- | :--- | :--- |
| `BACK` | `&cClose` | `ARROW` |
| `FILTER-STATE` | `&#6BF18DState Filter` | `HOPPER` |
| `FILTER-TYPE` | `&#6BF18DType Filter` | `BOOK` |
| `SORT` | `&#6BF18DSort Order` | `COMPARATOR` |
| `SEARCH` | `&#6BF18DSearch` | `NAME_TAG` |
| `REFRESH` | `&#6BF18DRefresh` | `CLOCK` |

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `DISPLAY-NAME` | `string` | Any text | Required | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |

### `PUNISHMENTS-LIST-MENU.SEARCH-SIGN`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PUNISHMENTS-LIST-MENU.SEARCH-SIGN.INPUT-LINE` | `integer` | Any integer | `0` | Input line. |
| `PUNISHMENTS-LIST-MENU.SEARCH-SIGN.LINES` | `list` | A list of values | _list of 4 items_ | The lines list. |

<details>
<summary>Default contents of <code>PUNISHMENTS-LIST-MENU.SEARCH-SIGN.LINES</code> (4 items)</summary>

```yaml
LINES:
  - ''
  - '↑↑↑↑↑'
  - 'Player Name'
  - ''
```

</details>

### `PUNISHMENTS-LIST-MENU.PUNISHMENT-ITEM`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PUNISHMENTS-LIST-MENU.PUNISHMENT-ITEM.DISPLAY-NAME` | `string` | Any text | `{status_color}{player} &8- &f{type}` | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `PUNISHMENTS-LIST-MENU.PUNISHMENT-ITEM.LORE` | `list` | A list of values | _list of 9 items_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>PUNISHMENTS-LIST-MENU.PUNISHMENT-ITEM.LORE</code> (9 items)</summary>

```yaml
LORE:
  - '&7Reason: &f{reason}'
  - '&7Given by: &f{issuer}'
  - '&7Date: &f{issued_at}'
  - '&7Ends: &f{expires_at}'
  - '&7Status: {status_color}{status}'
  - '&7ID: &f#{id}'
  - ''
  - '&aLeft-click to view full history'
  - '&cShift-right-click to delete this record'
```

</details>

#### `PUNISHMENTS-LIST-MENU.PUNISHMENT-ITEM.MATERIALS`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PUNISHMENTS-LIST-MENU.PUNISHMENT-ITEM.MATERIALS.BAN` | `string` | Any text | `IRON_BARS` | Ban. |
| `PUNISHMENTS-LIST-MENU.PUNISHMENT-ITEM.MATERIALS.MUTE` | `string` | Any text | `PAPER` | Mute. |
| `PUNISHMENTS-LIST-MENU.PUNISHMENT-ITEM.MATERIALS.VOICE_MUTE` | `string` | Any text | `NOTE_BLOCK` | Voice mute. |
| `PUNISHMENTS-LIST-MENU.PUNISHMENT-ITEM.MATERIALS.WARN` | `string` | Any text | `YELLOW_DYE` | Warn. |
| `PUNISHMENTS-LIST-MENU.PUNISHMENT-ITEM.MATERIALS.KICK` | `string` | Any text | `LEATHER_BOOTS` | Kick. |
| `PUNISHMENTS-LIST-MENU.PUNISHMENT-ITEM.MATERIALS.BLACKLIST` | `string` | Any text | `BARRIER` | Blacklist. |

### `PUNISHMENTS-LIST-MENU.LOADING-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PUNISHMENTS-LIST-MENU.LOADING-BUTTON.MATERIAL` | `string` | Any text | `CLOCK` | Bukkit `Material` name for the icon. |
| `PUNISHMENTS-LIST-MENU.LOADING-BUTTON.DISPLAY-NAME` | `string` | Any text | `&eLoading Punishments` | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `PUNISHMENTS-LIST-MENU.LOADING-BUTTON.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>PUNISHMENTS-LIST-MENU.LOADING-BUTTON.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&7Reading the punishment table.'
```

</details>

### `PUNISHMENTS-LIST-MENU.EMPTY-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PUNISHMENTS-LIST-MENU.EMPTY-BUTTON.MATERIAL` | `string` | Any text | `BARRIER` | Bukkit `Material` name for the icon. |
| `PUNISHMENTS-LIST-MENU.EMPTY-BUTTON.DISPLAY-NAME` | `string` | Any text | `&cNo Punishments Found` | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `PUNISHMENTS-LIST-MENU.EMPTY-BUTTON.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>PUNISHMENTS-LIST-MENU.EMPTY-BUTTON.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&7No punishments match the current filters.'
```

</details>

<details>
<summary>Default <code>PUNISHMENTS-LIST-MENU</code> block as shipped</summary>

```yaml
PUNISHMENTS-LIST-MENU:
  TITLE: '&8All Punishments'
  SIZE: 54
  ENTRIES-PER-PAGE: 45
  BUTTONS:
    BACK:
      MATERIAL: ARROW
      DISPLAY-NAME: '&cClose'
      LORE:
      - '&7Close this menu'
    FILTER-STATE:
      MATERIAL: HOPPER
      DISPLAY-NAME: '&#6BF18DState Filter'
      LORE:
      - '&7Current: &f{state_filter}'
      - '&aNext option'
    FILTER-TYPE:
      MATERIAL: BOOK
      DISPLAY-NAME: '&#6BF18DType Filter'
      LORE:
      - '&7Current: &f{type_filter}'
      - '&aNext option'
    SORT:
      MATERIAL: COMPARATOR
      DISPLAY-NAME: '&#6BF18DSort Order'
      LORE:
      - '&7Current: &f{sort_order}'
      - '&aNext option'
    SEARCH:
      MATERIAL: NAME_TAG
      DISPLAY-NAME: '&#6BF18DSearch'
      LORE:
      - '&7Current: &f{search}'
      - '&aLeft-click to search a player'
      - '&cRight-click to clear'
    REFRESH:
      MATERIAL: CLOCK
      DISPLAY-NAME: '&#6BF18DRefresh'
      LORE:
      - '&7Reload the punishment list'
  SEARCH-SIGN:
    INPUT-LINE: 0
    LINES:
    - ''
    - '↑↑↑↑↑'
    - 'Player Name'
    - ''
  PUNISHMENT-ITEM:
# ... section continues, see the file on disk for the full block
```

</details>

---

## Section: `STATS-WIPE-MENU`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `STATS-WIPE-MENU.TITLE` | `string` | Any text | `&8Stats Wipe` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `STATS-WIPE-MENU.SIZE` | `integer` | Any integer | `27` | Chest size. Must be a multiple of 9 between 9 and 54. |
| `STATS-WIPE-MENU.FILL-GAPS` | `boolean` | `true`, `false` | `true` | On/off for fill gaps. |
| `STATS-WIPE-MENU.FILLER-MATERIAL` | `string` | Any text | `BLACK_STAINED_GLASS_PANE` | Filler material. |

### `STATS-WIPE-MENU.STATUS`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `STATS-WIPE-MENU.STATUS.SLOT` | `integer` | Any integer | `13` | Inventory slot, `0` is the top-left cell. |
| `STATS-WIPE-MENU.STATUS.MATERIAL` | `string` | Any text | `BARRIER` | Bukkit `Material` name for the icon. |
| `STATS-WIPE-MENU.STATUS.DISPLAY-NAME` | `string` | Any text | `&cWipe In Progress` | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `STATS-WIPE-MENU.STATUS.LORE` | `list` | A list of values | _list of 2 items_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>STATS-WIPE-MENU.STATUS.LORE</code> (2 items)</summary>

```yaml
LORE:
  - '&7Another wipe is currently running.'
  - '&7Wait for it to finish, then refresh.'
```

</details>

### `STATS-WIPE-MENU.BUTTONS`

#### Entry schema (9 entries)

Each entry under `STATS-WIPE-MENU.BUTTONS` is keyed by a name you choose, and every entry accepts the same options:

#### Shipped entries

| Entry key | `DISPLAY-NAME` | `MATERIAL` | `SLOT` |
| :--- | :--- | :--- | :--- |
| `PLAYER_STATS` | `&#6BF18DPlayer Stats` | `PAPER` | `10` |
| `TEAM_DOCUMENTS` | `&#6BF18DTeam Documents` | `LIGHT_BLUE_BANNER` | `11` |
| `HOME_DOCUMENTS` | `&#6BF18DHome Documents` | `RED_BED` | `12` |
| `BOUNTIES` | `&#6BF18DBounties` | `PLAYER_HEAD` | `14` |
| `SELL_DOCUMENTS` | `&#6BF18DSell Documents` | `CHEST` | `15` |
| `MONEY` | `&#6BF18DPlayer Money` | `GOLD_INGOT` | `9` |
| `SHARDS` | `&#6BF18DPlayer Shards` | `PRISMARINE_SHARD` | `16` |
| `REFRESH` | `&#6BF18DRefresh` | `CLOCK` | `22` |
| `CLOSE` | `&cClose` | `BARRIER` | `26` |

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `DISPLAY-NAME` | `string` | Any text | Required | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |

<details>
<summary>Default <code>STATS-WIPE-MENU</code> block as shipped</summary>

```yaml
STATS-WIPE-MENU:
  TITLE: '&8Stats Wipe'
  SIZE: 27
  FILL-GAPS: true
  FILLER-MATERIAL: BLACK_STAINED_GLASS_PANE
  STATUS:
    SLOT: 13
    MATERIAL: BARRIER
    DISPLAY-NAME: '&cWipe In Progress'
    LORE:
    - '&7Another wipe is currently running.'
    - '&7Wait for it to finish, then refresh.'
  BUTTONS:
    PLAYER_STATS:
      SLOT: 10
      MATERIAL: PAPER
      DISPLAY-NAME: '&#6BF18DPlayer Stats'
      LORE:
      - '&7Players with tracked stats: &f{count}'
      - '&cReset kills, deaths, playtime,'
      - '&cblocks, mobs, streaks, and money flow stats.'
    TEAM_DOCUMENTS:
      SLOT: 11
      MATERIAL: LIGHT_BLUE_BANNER
      DISPLAY-NAME: '&#6BF18DTeam Documents'
      LORE:
      - '&7Teams stored: &f{count}'
      - '&cDelete all teams and team members.'
    HOME_DOCUMENTS:
      SLOT: 12
      MATERIAL: RED_BED
      DISPLAY-NAME: '&#6BF18DHome Documents'
      LORE:
      - '&7Homes stored: &f{count}'
      - '&cDelete all saved player homes.'
    BOUNTIES:
      SLOT: 14
      MATERIAL: PLAYER_HEAD
      DISPLAY-NAME: '&#6BF18DBounties'
      LORE:
      - '&7Active bounties: &f{count}'
      - '&cDelete all active bounties.'
    SELL_DOCUMENTS:
      SLOT: 15
      MATERIAL: CHEST
      DISPLAY-NAME: '&#6BF18DSell Documents'
      LORE:
      - '&7Sell docs stored: &f{count}'
# ... section continues, see the file on disk for the full block
```

</details>

---

## Section: `STATS-WIPE-CONFIRM-MENU`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `STATS-WIPE-CONFIRM-MENU.TITLE` | `string` | Any text | `&8Reset {target}?` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `STATS-WIPE-CONFIRM-MENU.SIZE` | `integer` | Any integer | `27` | Chest size. Must be a multiple of 9 between 9 and 54. |
| `STATS-WIPE-CONFIRM-MENU.FILL-GAPS` | `boolean` | `true`, `false` | `true` | On/off for fill gaps. |
| `STATS-WIPE-CONFIRM-MENU.FILLER-MATERIAL` | `string` | Any text | `BLACK_STAINED_GLASS_PANE` | Filler material. |

### `STATS-WIPE-CONFIRM-MENU.BUTTONS`

#### `STATS-WIPE-CONFIRM-MENU.BUTTONS.TARGET`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `STATS-WIPE-CONFIRM-MENU.BUTTONS.TARGET.SLOT` | `integer` | Any integer | `13` | Inventory slot, `0` is the top-left cell. |
| `STATS-WIPE-CONFIRM-MENU.BUTTONS.TARGET.MATERIAL` | `string` | Any text | `PAPER` | Bukkit `Material` name for the icon. |
| `STATS-WIPE-CONFIRM-MENU.BUTTONS.TARGET.DISPLAY-NAME` | `string` | Any text | `&#6BF18D{target}` | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `STATS-WIPE-CONFIRM-MENU.BUTTONS.TARGET.LORE` | `list` | A list of values | _list of 3 items_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>STATS-WIPE-CONFIRM-MENU.BUTTONS.TARGET.LORE</code> (3 items)</summary>

```yaml
LORE:
  - '&7Affected records: &f{count}'
  - '&cThis action cannot be undone.'
  - '&7Click confirm only if you are sure.'
```

</details>

#### `STATS-WIPE-CONFIRM-MENU.BUTTONS.CANCEL`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `STATS-WIPE-CONFIRM-MENU.BUTTONS.CANCEL.SLOT` | `integer` | Any integer | `11` | Inventory slot, `0` is the top-left cell. |
| `STATS-WIPE-CONFIRM-MENU.BUTTONS.CANCEL.MATERIAL` | `string` | Any text | `RED_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `STATS-WIPE-CONFIRM-MENU.BUTTONS.CANCEL.DISPLAY-NAME` | `string` | Any text | `&cCancel` | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `STATS-WIPE-CONFIRM-MENU.BUTTONS.CANCEL.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>STATS-WIPE-CONFIRM-MENU.BUTTONS.CANCEL.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&7Return to the Stats Wipe menu.'
```

</details>

#### `STATS-WIPE-CONFIRM-MENU.BUTTONS.CONFIRM`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `STATS-WIPE-CONFIRM-MENU.BUTTONS.CONFIRM.SLOT` | `integer` | Any integer | `15` | Inventory slot, `0` is the top-left cell. |
| `STATS-WIPE-CONFIRM-MENU.BUTTONS.CONFIRM.MATERIAL` | `string` | Any text | `LIME_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `STATS-WIPE-CONFIRM-MENU.BUTTONS.CONFIRM.DISPLAY-NAME` | `string` | Any text | `&aConfirm` | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `STATS-WIPE-CONFIRM-MENU.BUTTONS.CONFIRM.LORE` | `list` | A list of values | _list of 2 items_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>STATS-WIPE-CONFIRM-MENU.BUTTONS.CONFIRM.LORE</code> (2 items)</summary>

```yaml
LORE:
  - '&7Run wipe for &f{target}&7.'
  - '&7Affected records: &f{count}'
```

</details>

<details>
<summary>Default <code>STATS-WIPE-CONFIRM-MENU</code> block as shipped</summary>

```yaml
STATS-WIPE-CONFIRM-MENU:
  TITLE: '&8Reset {target}?'
  SIZE: 27
  FILL-GAPS: true
  FILLER-MATERIAL: BLACK_STAINED_GLASS_PANE
  BUTTONS:
    TARGET:
      SLOT: 13
      MATERIAL: PAPER
      DISPLAY-NAME: '&#6BF18D{target}'
      LORE:
      - '&7Affected records: &f{count}'
      - '&cThis action cannot be undone.'
      - '&7Click confirm only if you are sure.'
    CANCEL:
      SLOT: 11
      MATERIAL: RED_STAINED_GLASS_PANE
      DISPLAY-NAME: '&cCancel'
      LORE:
      - '&7Return to the Stats Wipe menu.'
    CONFIRM:
      SLOT: 15
      MATERIAL: LIME_STAINED_GLASS_PANE
      DISPLAY-NAME: '&aConfirm'
      LORE:
      - '&7Run wipe for &f{target}&7.'
      - '&7Affected records: &f{count}'
```

</details>

---

## Section: `SERVERS-MENU`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SERVERS-MENU.TITLE` | `string` | Any text | `&8Our Servers` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `SERVERS-MENU.SIZE` | `integer` | Any integer | `27` | Chest size. Must be a multiple of 9 between 9 and 54. |
| `SERVERS-MENU.REFRESH-TICKS` | `integer` | Any integer | `40` | Refresh ticks. Ticks (20 = 1 second). |
| `SERVERS-MENU.FILLER-MATERIAL` | `string` | Any text | `BLACK_STAINED_GLASS_PANE` | Filler material. |

### `SERVERS-MENU.SERVER_STATUS`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SERVERS-MENU.SERVER_STATUS.TITLE` | `string` | Any text | `&8Our Servers` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `SERVERS-MENU.SERVER_STATUS.SERVER_NAME` | `string` | Any text | `&b%server%` | Server name. |
| `SERVERS-MENU.SERVER_STATUS.LORE` | `list` | A list of values | _list of 6 items_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>SERVERS-MENU.SERVER_STATUS.LORE</code> (6 items)</summary>

```yaml
LORE:
  - ''
  - '&7State: %status%'
  - '&7Players: &a%players%'
  - '&7Runs on: &f%software%'
  - '&7Performance: %performance%'
  - ''
```

</details>

#### `SERVERS-MENU.SERVER_STATUS.MATERIALS`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SERVERS-MENU.SERVER_STATUS.MATERIALS.ONLINE` | `string` | Any text | `LIME_CONCRETE` | Online. |
| `SERVERS-MENU.SERVER_STATUS.MATERIALS.OFFLINE` | `string` | Any text | `RED_CONCRETE` | Offline. |

### `SERVERS-MENU.SERVERS`

#### `SERVERS-MENU.SERVERS.crystal`

##### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SERVERS-MENU.SERVERS.crystal.SLOT` | `integer` | Any integer | `13` | Inventory slot, `0` is the top-left cell. |

<details>
<summary>Default <code>SERVERS-MENU</code> block as shipped</summary>

```yaml
SERVERS-MENU:
  TITLE: '&8Our Servers'
  SIZE: 27
  REFRESH-TICKS: 40
  FILLER-MATERIAL: BLACK_STAINED_GLASS_PANE
  SERVER_STATUS:
    TITLE: '&8Our Servers'
    SERVER_NAME: '&b%server%'
    LORE:
    - ''
    - '&7State: %status%'
    - '&7Players: &a%players%'
    - '&7Runs on: &f%software%'
    - '&7Performance: %performance%'
    - ''
    MATERIALS:
      ONLINE: LIME_CONCRETE
      OFFLINE: RED_CONCRETE
  SERVERS:
    crystal:
      SLOT: 13
```

</details>

---

## Section: `SPAWNER-MENUS`

### Entry schema (6 entries)

Each entry under `SPAWNER-MENUS` is keyed by a name you choose, and every entry accepts the same options:

### Shipped entries

| Entry key | `TITLE` |
| :--- | :--- |
| `MAIN-MENU` | `{type} Spawners` |
| `STORAGE-MENU` | `{type} Spawners` |
| `FILTER-MENU` | `&8{mob} Filter Settings` |
| `SELL-CONFIRM-MENU` | `Confirm Sell` |
| `PANEL-MENU` | `&8Spawners` |
| `WORLD-LIST-MENU` | `&8Spawners Panel` |

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SIZE` | `integer` | Any integer | Required | Chest size. Must be a multiple of 9 between 9 and 54. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `ITEM-META` | `section` | — | Optional (2/6) | Options for item meta, listed below. |
| `RETURN-BUTTON` | `section` | — | Optional (1/6) | Options for return button, listed below. |
| `DECLINE-BUTTON` | `section` | — | Optional (1/6) | Options for decline button, listed below. |
| `ACCEPT-BUTTON` | `section` | — | Optional (1/6) | Options for accept button, listed below. |
| `DISABLE-ALL-BUTTON` | `section` | — | Optional (1/6) | Options for disable all button, listed below. |
| `DROP-LOOT-BUTTON` | `section` | — | Optional (1/6) | Options for drop loot button, listed below. |
| `ENABLE-ALL-BUTTON` | `section` | — | Optional (1/6) | Options for enable all button, listed below. |
| `FILLER-MATERIAL` | `string` | Any text | Optional (1/6) | Filler material. |
| `INFO-ICON` | `section` | — | Optional (1/6) | Options for info icon, listed below. |
| `ITEMS-PER-PAGE` | `integer` | Any integer | Optional (1/6) | Items per page. |
| `MOB-HEAD-BUTTON` | `section` | — | Optional (1/6) | Options for mob head button, listed below. |
| `NEXT-PAGE-BUTTON` | `section` | — | Optional (1/6) | Options for next page button, listed below. |
| `PREVIOUS-PAGE-BUTTON` | `section` | — | Optional (1/6) | Options for previous page button, listed below. |
| `SELL-ALL-BUTTON` | `section` | — | Optional (1/6) | Options for sell all button, listed below. |

#### `SPAWNER-MENUS.<entry>.ITEM-META`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `FILTER-DISABLED` | `string` | Any text | Optional (1/2) | Filter disabled. |
| `FILTER-ENABLED` | `string` | Any text | Optional (1/2) | Filter enabled. |

#### `SPAWNER-MENUS.<entry>.RETURN-BUTTON`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |

#### `SPAWNER-MENUS.<entry>.DECLINE-BUTTON`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |

#### `SPAWNER-MENUS.<entry>.ACCEPT-BUTTON`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |

#### `SPAWNER-MENUS.<entry>.DISABLE-ALL-BUTTON`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |

#### `SPAWNER-MENUS.<entry>.DROP-LOOT-BUTTON`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |

#### `SPAWNER-MENUS.<entry>.ENABLE-ALL-BUTTON`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |

#### `SPAWNER-MENUS.<entry>.INFO-ICON`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |

#### `SPAWNER-MENUS.<entry>.MOB-HEAD-BUTTON`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `FILL-LORE` | `string` | Any text | Required | The last line of the head, below the loot |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |

#### `SPAWNER-MENUS.<entry>.NEXT-PAGE-BUTTON`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |

#### `SPAWNER-MENUS.<entry>.PREVIOUS-PAGE-BUTTON`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |

#### `SPAWNER-MENUS.<entry>.SELL-ALL-BUTTON`

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `LORE` | `list` | A list of values | Required | Tooltip lines under the item name. |
| `MATERIAL` | `string` | Any text | Required | Bukkit `Material` name for the icon. |
| `SLOT` | `integer` | Any integer | Required | Inventory slot, `0` is the top-left cell. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |

<details>
<summary>Default <code>SPAWNER-MENUS</code> block as shipped</summary>

```yaml
SPAWNER-MENUS:
  MAIN-MENU:
    TITLE: '{type} Spawners'
    SIZE: 54
    FILLER-MATERIAL: AIR
  STORAGE-MENU:
    TITLE: '{type} Spawners'
    SIZE: 54
    ITEMS-PER-PAGE: 45
    ITEM-META:
      TITLE: '&f{material}'
      LORE:
      - '&a$ &f{price}'
    SELL-ALL-BUTTON:
      SLOT: 48
      MATERIAL: GOLD_INGOT
      TITLE: '&fSell All'
      LORE:
      - '&7&oClick to sell all loot'
    MOB-HEAD-BUTTON:
      SLOT: 49
      TITLE: '&a{amount} {type} Spawner'
      # The last line of the head, below the loot
      FILL-LORE: '&a({percent}% filled)'
    DROP-LOOT-BUTTON:
      SLOT: 50
      MATERIAL: DROPPER
      TITLE: '&fDrop Loot'
      LORE:
      - '&7&oClick to drop all loot on the page'
    NEXT-PAGE-BUTTON:
      SLOT: 53
      MATERIAL: ARROW
      TITLE: '&fNext page'
      LORE:
      - '&7&oOne page forward'
    PREVIOUS-PAGE-BUTTON:
      SLOT: 45
      MATERIAL: ARROW
      TITLE: '&fPrevious page'
      LORE:
      - '&7&oOne page back'
  FILTER-MENU:
    TITLE: '&8{mob} Filter Settings'
    SIZE: 27
    ITEM-META:
      TITLE: '&b{material}'
      LORE:
# ... section continues, see the file on disk for the full block
```

</details>

---

## Section: `VOICE-CHAT-CONSENT-MENU`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `VOICE-CHAT-CONSENT-MENU.TITLE` | `string` | Any text | `&8Confirm Voice Chat` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `VOICE-CHAT-CONSENT-MENU.SIZE` | `integer` | Any integer | `27` | Chest size. Must be a multiple of 9 between 9 and 54. |

### `VOICE-CHAT-CONSENT-MENU.INFO-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `VOICE-CHAT-CONSENT-MENU.INFO-BUTTON.DISPLAY-NAME` | `string` | Any text | `&bVoice Chat Policy` | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `VOICE-CHAT-CONSENT-MENU.INFO-BUTTON.MATERIAL` | `string` | Any text | `JUKEBOX` | Bukkit `Material` name for the icon. |
| `VOICE-CHAT-CONSENT-MENU.INFO-BUTTON.SLOT` | `integer` | Any integer | `13` | Inventory slot, `0` is the top-left cell. |
| `VOICE-CHAT-CONSENT-MENU.INFO-BUTTON.LORE` | `list` | A list of values | _list of 12 items_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>VOICE-CHAT-CONSENT-MENU.INFO-BUTTON.LORE</code> (12 items)</summary>

```yaml
LORE:
  - '&7Your voice is recorded while you are'
  - '&7talking in a voice channel.'
  - ''
  - '&7Recordings are thrown away unless somebody'
  - '&7reports you. A reported recording is kept'
  - '&7as proof for a mute or a ban, and the'
  - '&7moderation team reviews it.'
  - ''
  - '&7You have to be 13 or older to talk.'
  - ''
  - '&7Changed your mind later? Run'
  - '&f/voicechatconsent revoke'
```

</details>

### `VOICE-CHAT-CONSENT-MENU.ACCEPT-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `VOICE-CHAT-CONSENT-MENU.ACCEPT-BUTTON.DISPLAY-NAME` | `string` | Any text | `&aConfirm` | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `VOICE-CHAT-CONSENT-MENU.ACCEPT-BUTTON.MATERIAL` | `string` | Any text | `LIME_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `VOICE-CHAT-CONSENT-MENU.ACCEPT-BUTTON.SLOT` | `integer` | Any integer | `11` | Inventory slot, `0` is the top-left cell. |
| `VOICE-CHAT-CONSENT-MENU.ACCEPT-BUTTON.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>VOICE-CHAT-CONSENT-MENU.ACCEPT-BUTTON.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&fClick to turn voice chat on'
```

</details>

### `VOICE-CHAT-CONSENT-MENU.DECLINE-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `VOICE-CHAT-CONSENT-MENU.DECLINE-BUTTON.DISPLAY-NAME` | `string` | Any text | `&cDecline` | Item name. Supports `&` colours and `&#RRGGBB` hex. |
| `VOICE-CHAT-CONSENT-MENU.DECLINE-BUTTON.MATERIAL` | `string` | Any text | `RED_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `VOICE-CHAT-CONSENT-MENU.DECLINE-BUTTON.SLOT` | `integer` | Any integer | `15` | Inventory slot, `0` is the top-left cell. |
| `VOICE-CHAT-CONSENT-MENU.DECLINE-BUTTON.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>VOICE-CHAT-CONSENT-MENU.DECLINE-BUTTON.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&fVoice chat will stay disabled'
```

</details>

<details>
<summary>Default <code>VOICE-CHAT-CONSENT-MENU</code> block as shipped</summary>

```yaml
VOICE-CHAT-CONSENT-MENU:
  TITLE: '&8Confirm Voice Chat'
  SIZE: 27
  INFO-BUTTON:
    DISPLAY-NAME: '&bVoice Chat Policy'
    MATERIAL: JUKEBOX
    SLOT: 13
    LORE:
    - '&7Your voice is recorded while you are'
    - '&7talking in a voice channel.'
    - ''
    - '&7Recordings are thrown away unless somebody'
    - '&7reports you. A reported recording is kept'
    - '&7as proof for a mute or a ban, and the'
    - '&7moderation team reviews it.'
    - ''
    - '&7You have to be 13 or older to talk.'
    - ''
    - '&7Changed your mind later? Run'
    - '&f/voicechatconsent revoke'
  ACCEPT-BUTTON:
    DISPLAY-NAME: '&aConfirm'
    MATERIAL: LIME_STAINED_GLASS_PANE
    SLOT: 11
    LORE:
    - '&fClick to turn voice chat on'
  DECLINE-BUTTON:
    DISPLAY-NAME: '&cDecline'
    MATERIAL: RED_STAINED_GLASS_PANE
    SLOT: 15
    LORE:
    - '&fVoice chat will stay disabled'
```

</details>

---

## Section: `CONFIRM-KILL-MENU`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CONFIRM-KILL-MENU.TITLE` | `string` | Any text | `&8Confirm kill` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `CONFIRM-KILL-MENU.SIZE` | `integer` | Any integer | `27` | Chest size. Must be a multiple of 9 between 9 and 54. |
| `CONFIRM-KILL-MENU.FILLER-MATERIAL` | `string` | Any text | `GRAY_STAINED_GLASS_PANE` | Filler material. |

### `CONFIRM-KILL-MENU.DECLINE-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CONFIRM-KILL-MENU.DECLINE-BUTTON.TITLE` | `string` | Any text | `&cCancel` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `CONFIRM-KILL-MENU.DECLINE-BUTTON.MATERIAL` | `string` | Any text | `RED_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `CONFIRM-KILL-MENU.DECLINE-BUTTON.SLOT` | `integer` | Any integer | `11` | Inventory slot, `0` is the top-left cell. |
| `CONFIRM-KILL-MENU.DECLINE-BUTTON.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>CONFIRM-KILL-MENU.DECLINE-BUTTON.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&7Click to cancel and live.'
```

</details>

### `CONFIRM-KILL-MENU.ACCEPT-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CONFIRM-KILL-MENU.ACCEPT-BUTTON.TITLE` | `string` | Any text | `&aConfirm` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `CONFIRM-KILL-MENU.ACCEPT-BUTTON.MATERIAL` | `string` | Any text | `LIME_STAINED_GLASS_PANE` | Bukkit `Material` name for the icon. |
| `CONFIRM-KILL-MENU.ACCEPT-BUTTON.SLOT` | `integer` | Any integer | `15` | Inventory slot, `0` is the top-left cell. |
| `CONFIRM-KILL-MENU.ACCEPT-BUTTON.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>CONFIRM-KILL-MENU.ACCEPT-BUTTON.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&7Yes, respawn me'
```

</details>

### `CONFIRM-KILL-MENU.SKULL-BUTTON`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `CONFIRM-KILL-MENU.SKULL-BUTTON.TITLE` | `string` | Any text | `&cKill your character` | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `CONFIRM-KILL-MENU.SKULL-BUTTON.MATERIAL` | `string` | Any text | `SKELETON_SKULL` | Bukkit `Material` name for the icon. |
| `CONFIRM-KILL-MENU.SKULL-BUTTON.SLOT` | `integer` | Any integer | `13` | Inventory slot, `0` is the top-left cell. |
| `CONFIRM-KILL-MENU.SKULL-BUTTON.LORE` | `list` | A list of values | _list of 1 item_ | Tooltip lines under the item name. |

<details>
<summary>Default contents of <code>CONFIRM-KILL-MENU.SKULL-BUTTON.LORE</code> (1 item)</summary>

```yaml
LORE:
  - '&7This will kill your character.'
```

</details>

<details>
<summary>Default <code>CONFIRM-KILL-MENU</code> block as shipped</summary>

```yaml
CONFIRM-KILL-MENU:
  TITLE: '&8Confirm kill'
  SIZE: 27
  FILLER-MATERIAL: GRAY_STAINED_GLASS_PANE
  DECLINE-BUTTON:
    TITLE: '&cCancel'
    MATERIAL: RED_STAINED_GLASS_PANE
    SLOT: 11
    LORE:
    - '&7Click to cancel and live.'
  ACCEPT-BUTTON:
    TITLE: '&aConfirm'
    MATERIAL: LIME_STAINED_GLASS_PANE
    SLOT: 15
    LORE:
    - '&7Yes, respawn me'
  SKULL-BUTTON:
    TITLE: '&cKill your character'
    MATERIAL: SKELETON_SKULL
    SLOT: 13
    LORE:
    - '&7This will kill your character.'
```

</details>

---

## Section: `DIALOG-CHEST`

Homes, friends, the main menu and the player lists of /pay and the statistics as a chest, on Spigot and while dialogs are switched off. The buttons and all texts are the ones in dialog.yml.

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `DIALOG-CHEST.FILLER-MATERIAL` | `string` | Any text | `GRAY_STAINED_GLASS_PANE` | Filler material. |
| `DIALOG-CHEST.INFO-MATERIAL` | `string` | Any text | `BOOK` | The item at the top when a screen has a description but no item of its own |
| `DIALOG-CHEST.LOCKED-MATERIAL` | `string` | Any text | `RED_STAINED_GLASS_PANE` | A slot without a function, like a home that needs a higher rank |
| `DIALOG-CHEST.BACK-MATERIAL` | `string` | Any text | `ARROW` | Back material. |
| `DIALOG-CHEST.OTHER-MATERIAL` | `string` | Any text | `PAPER` | A button that isn't listed below |

### `DIALOG-CHEST.ICONS`

The icon of a button, by its action or command in dialog.yml. teleport_home also covers teleport_home_1 and so on. Players show their head and homes the icon that was picked for them.

#### Values (47 entries)

| Key | Value | Key | Value | Key | Value |
| :--- | ---: | :--- | ---: | :--- | ---: |
| `homes` | `RED_BED` | `rtp` | `GRASS_BLOCK` | `ah` | `ANVIL` |
| `rtp_queue` | `CLOCK` | `shop` | `ENDER_CHEST` | `friends` | `PLAYER_HEAD` |
| `orders` | `BOOK` | `shardshop` | `AMETHYST_SHARD` | `sell` | `HOPPER` |
| `pay_menu` | `GOLD_INGOT` | `tpa` | `ENDER_EYE` | `stats_menu` | `DIAMOND_SWORD` |
| `leaderboards_menu` | `GOLD_BLOCK` | `settings` | `COMPARATOR` | `homes_page` | `CHEST` |
| `create_home_prompt` | `LIME_STAINED_GLASS_PANE` | `team_home` | `WHITE_BANNER` | `manage_home` | `ARROW` |
| `teleport_home` | `ENDER_PEARL` | `change_icon_prompt` | `ITEM_FRAME` | `search_home_icon` | `OAK_SIGN` |
| `default_home_icon` | `WHITE_BED` | `rename_home_prompt` | `NAME_TAG` | `delete_home_prompt` | `BARRIER` |
| `execute_delete_home` | `RED_STAINED_GLASS_PANE` | `friends_filter` | `HOPPER` | `friends_search_prompt` | `OAK_SIGN` |
| `friends_follow_prompt` | `LIME_DYE` | `friends_follow_add` | `LIME_DYE` | `friends_settings` | `COMPARATOR` |
| `friends_unfollow` | `RED_DYE` | `toggle_on` | `LIME_DYE` | `toggle_off` | `GRAY_DYE` |
| `pay_target` | `GOLD_INGOT` | `pay_add_prompt` | `OAK_SIGN` | `pay_amount` | `GOLD_NUGGET` |
| `pay_custom` | `OAK_SIGN` | `tpa_target` | `ENDER_EYE` | `tpa_add_prompt` | `OAK_SIGN` |
| `tpa_to` | `ENDER_PEARL` | `tpa_here` | `LEAD` | `stats_view` | `BOOK` |
| `stats_add_prompt` | `OAK_SIGN` | `accept` | `LIME_STAINED_GLASS_PANE` | `decline` | `RED_STAINED_GLASS_PANE` |
| `rtp_queue_accept` | `LIME_STAINED_GLASS_PANE` | `rtp_queue_deny` | `RED_STAINED_GLASS_PANE` |  |  |

<details>
<summary>Default <code>DIALOG-CHEST</code> block as shipped</summary>

```yaml
# Homes, friends, the main menu and the player lists of /pay and the statistics as a chest, on Spigot
# and while dialogs are switched off. The buttons and all texts are the ones in dialog.yml.
DIALOG-CHEST:
  FILLER-MATERIAL: GRAY_STAINED_GLASS_PANE
  # The item at the top when a screen has a description but no item of its own
  INFO-MATERIAL: BOOK
  # A slot without a function, like a home that needs a higher rank
  LOCKED-MATERIAL: RED_STAINED_GLASS_PANE
  BACK-MATERIAL: ARROW
  # A button that isn't listed below
  OTHER-MATERIAL: PAPER
  # The icon of a button, by its action or command in dialog.yml. teleport_home also covers
  # teleport_home_1 and so on. Players show their head and homes the icon that was picked for them.
  ICONS:
    # Main menu
    homes: RED_BED
    rtp: GRASS_BLOCK
    ah: ANVIL
    rtp_queue: CLOCK
    shop: ENDER_CHEST
    friends: PLAYER_HEAD
    orders: BOOK
    shardshop: AMETHYST_SHARD
    sell: HOPPER
    pay_menu: GOLD_INGOT
    tpa: ENDER_EYE
    stats_menu: DIAMOND_SWORD
    leaderboards_menu: GOLD_BLOCK
    settings: COMPARATOR
    # Homes
    homes_page: CHEST
    create_home_prompt: LIME_STAINED_GLASS_PANE
    team_home: WHITE_BANNER
    manage_home: ARROW
    teleport_home: ENDER_PEARL
    change_icon_prompt: ITEM_FRAME
    search_home_icon: OAK_SIGN
    default_home_icon: WHITE_BED
    rename_home_prompt: NAME_TAG
    delete_home_prompt: BARRIER
    execute_delete_home: RED_STAINED_GLASS_PANE
    # Friends
    friends_filter: HOPPER
    friends_search_prompt: OAK_SIGN
    friends_follow_prompt: LIME_DYE
    friends_follow_add: LIME_DYE
    friends_settings: COMPARATOR
    friends_unfollow: RED_DYE
# ... section continues, see the file on disk for the full block
```

</details>

---

Defaults above match the file shipped in the jar.
