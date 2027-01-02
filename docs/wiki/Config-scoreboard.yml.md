# `scoreboard.yml`

The sidebar scoreboard. Two layouts ship side by side — `LABELED`, which labels each
statistic, and `COMPACT`, which shows icons and values only — and players pick between them
in `/settings`, with the choice saved per player. Cycling past `COMPACT` hides the sidebar
entirely.

Lines accept `%economy_*%` placeholders (see [Placeholders & Integrations](Placeholders-and-Integrations))
plus a few tokens specific to this file: `{team}`, `{shard_booster}` and `{shard_cuboid}`
expand to their line or vanish when not applicable, and `{money_icon}`, `{shards_icon}` and
`{sb_icon:<glyph>}` handle the aligned icon column.

`<shard>` is the purple shard picture of the shard shop. `COMPACT` comes with it, and you can write it into a
line of any other layout too, for example in place of the `★` in `LABELED`. Bedrock players and everybody on
Spigot see the `SYMBOL` of `CURRENCY.SHARDS` in [config.yml](Config-config.yml) instead.

Leave `TITLE-FRAME-TICKS` at `20` unless the title itself is an animation. Statistics such
as ping and playtime do not need to refresh ten times a second, and this task runs for
every online player.

Comment at the top of the shipped file:

```text
UltimateDonutSMP2 - Scoreboard Configuration
```

| | |
| :--- | :--- |
| **On disk** | `plugins/UltimateDonutSmp2/scoreboard.yml` |
| **Player-facing text** | Not translated. Edit this file directly. |
| **Reload** | `/ultimatedonutsmp2 reload` |

## Sections in this file

| Section | Type | Contents |
| :--- | :--- | :--- |
| [`SCOREBOARD`](#section-scoreboard) | section | 12 keys |

---

## Section: `SCOREBOARD`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SCOREBOARD.ENABLED` | `boolean` | `true`, `false` | `true` | Enable or disable the animated sidebar scoreboard (true / false) |
| `SCOREBOARD.MODE` | `string` | Any text | `COMPACT` | Layout for players who never picked one in /settings: LABELED, COMPACT or SPRITE |
| `SCOREBOARD.TITLE-FRAME-TICKS` | `integer` | Any integer | `20` | Ticks between sidebar updates (20 ticks = 1 second). Keep this at 20 unless the title itself is an animation that must cycle faster; stats such as ping and playtime do not need to refresh ten times a second. |
| `SCOREBOARD.ALIGN-ICON-COLUMN` | `boolean` | `true`, `false` | `true` | Enable column alignment for icons on the left side of scoreboard lines (true / false) |
| `SCOREBOARD.ICON-COLUMN-WIDTH` | `integer` | Any integer | `10` | Column width in pixels for icon alignment padding |
| `SCOREBOARD.TITLE` | `list` | A list of values | _list of 1 item_ | Fallback used by both styles for anything they leave unset. |
| `SCOREBOARD.LINES` | `list` | A list of values | _list of 14 items_ | The lines list. |
| `SCOREBOARD.TEAM-LINE` | `string` | Any text | `&#00A4FC🪓 &7Team &f%economy_team%` | Team line. |
| `SCOREBOARD.BOOSTER-LINE` | `string` | Any text | `&#A303F9⚡ &7Booster ends in &f%economy_booster_countdown%` | Booster line. |
| `SCOREBOARD.CUBOID-LINE` | `string` | Any text | `&#A303F9⌛ &7Next shard &f%economy_shard_cuboid_display%` | Cuboid line. |

<details>
<summary>Default contents of <code>SCOREBOARD.TITLE</code> (1 item)</summary>

```yaml
TITLE:
  - '&#00A4FC&lYour Server'
```

</details>

<details>
<summary>Default contents of <code>SCOREBOARD.LINES</code> (14 items)</summary>

```yaml
LINES:
  - ''
  - '&#00FC00$ &7Balance &f%economy_nicestMoney%'
  - '&#A303F9★ &7Shards &f%economy_shards%'
  - '{team}'
  - ''
  - '&#FC0000🗡 &7Kills &f%economy_kills%'
  - '&#F97603☠ &7Deaths &f%economy_deaths%'
  - '&#FCE300⌚ &7Played &f%economy_playtime%'
  - ''
  - '&#00A4FC⌛ &7Next key-all &f%economy_keyall_countdown%'
  - '{shard_cuboid}'
  - '{shard_booster}'
  - ''
  - '&7Ping &#0069D6%economy_ping%ms'
```

</details>

### `SCOREBOARD.LABELED`

Labelled layout: your server name over one line per statistic. Give TITLE more than one line to animate it.

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SCOREBOARD.LABELED.TITLE` | `list` | A list of values | _list of 1 item_ | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `SCOREBOARD.LABELED.LINES` | `list` | A list of values | _list of 14 items_ | The lines list. |
| `SCOREBOARD.LABELED.TEAM-LINE` | `string` | Any text | `&#00A4FC🪓 &7Team &f%economy_team%` | Team line. |
| `SCOREBOARD.LABELED.BOOSTER-LINE` | `string` | Any text | `&#A303F9⚡ &7Booster ends in &f%economy_booster_countdown%` | Booster line. |
| `SCOREBOARD.LABELED.CUBOID-LINE` | `string` | Any text | `&#A303F9⌛ &7Next shard &f%economy_shard_cuboid_display%` | Cuboid line. |

<details>
<summary>Default contents of <code>SCOREBOARD.LABELED.TITLE</code> (1 item)</summary>

```yaml
TITLE:
  - '&#00A4FC&lYour Server'
```

</details>

<details>
<summary>Default contents of <code>SCOREBOARD.LABELED.LINES</code> (14 items)</summary>

```yaml
LINES:
  - ''
  - '&#00FC00$ &7Balance &f%economy_nicestMoney%'
  - '&#A303F9★ &7Shards &f%economy_nicestShards%'
  - '{team}'
  - ''
  - '&#FC0000🗡 &7Kills &f%economy_kills%'
  - '&#F97603☠ &7Deaths &f%economy_deaths%'
  - '&#FCE300⌚ &7Played &f%economy_playtime%'
  - ''
  - '&#00A4FC⌛ &7Next key-all &f%economy_keyall_countdown%'
  - '{shard_cuboid}'
  - '{shard_booster}'
  - ''
  - '&7Ping &#0069D6%economy_ping%ms'
```

</details>

### `SCOREBOARD.COMPACT`

Compact layout: the player's own name in the title, icons and values only.

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `SCOREBOARD.COMPACT.TITLE` | `list` | A list of values | _list of 1 item_ | Title text. Supports `&` colours and `&#RRGGBB` hex. |
| `SCOREBOARD.COMPACT.LINES` | `list` | A list of values | _list of 7 items_ | The lines list. |
| `SCOREBOARD.COMPACT.TEAM-LINE` | `string` | Any text | `&6Team: &f%economy_team%` | Team line. |
| `SCOREBOARD.COMPACT.BOOSTER-LINE` | `string` | Any text | `&e⚡ Booster: &f%economy_booster_countdown%` | Booster line. |
| `SCOREBOARD.COMPACT.CUBOID-LINE` | `string` | Any text | `&#A303F9⌛ &f%economy_shard_cuboid_display%` | Cuboid line. |

<details>
<summary>Default contents of <code>SCOREBOARD.COMPACT.TITLE</code> (1 item)</summary>

```yaml
TITLE:
  - '&f%economy_username%'
```

</details>

<details>
<summary>Default contents of <code>SCOREBOARD.COMPACT.LINES</code> (7 items)</summary>

```yaml
LINES:
  - '&#00FF00$ &f%economy_nicestMoney%'
  - '<shard> &f%economy_nicestShards%'
  - '&#FF0000🗡 &f%economy_kills%'
  - '&#FC7703☠ &f%economy_deaths%'
  - '&#FFE600⌚ &f%economy_playtime%  '
  - '{team}'
  - '{shard_booster}'
```

</details>

<details>
<summary>Default <code>SCOREBOARD</code> block as shipped</summary>

```yaml
SCOREBOARD:
  # Enable or disable the animated sidebar scoreboard (true / false)
  ENABLED: true

  # Layout for players who never picked one in /settings: LABELED, COMPACT or SPRITE
  MODE: COMPACT

  # Ticks between sidebar updates (20 ticks = 1 second). Keep this at 20 unless the title
  # itself is an animation that must cycle faster; stats such as ping and playtime do not
  # need to refresh ten times a second.
  TITLE-FRAME-TICKS: 20

  # Enable column alignment for icons on the left side of scoreboard lines (true / false)
  ALIGN-ICON-COLUMN: true

  # Column width in pixels for icon alignment padding
  ICON-COLUMN-WIDTH: 10

  # Players pick between the two layouts below in /settings > Scoreboard, and the choice is
  # saved per player. Cycling past COMPACT hides the sidebar entirely; the next press brings it
  # back on LABELED.
  #
  # A scoreboard.yml written before the split can leave LABELED and COMPACT out and keep using the
  # flat TITLE / LINES / TEAM-LINE / BOOSTER-LINE / CUBOID-LINE keys — both styles fall back to
  # them. Anything a style leaves unset falls back the same way.

  # Labelled layout: your server name over one line per statistic. Give TITLE more than one
  # line to animate it.
  LABELED:
    TITLE:
      - '&#00A4FC&lYour Server'
    LINES:
      - ''
      - '&#00FC00$ &7Balance &f%economy_nicestMoney%'
      - '&#A303F9★ &7Shards &f%economy_nicestShards%'
      - '{team}'
      - ''
      - '&#FC0000🗡 &7Kills &f%economy_kills%'
      - '&#F97603☠ &7Deaths &f%economy_deaths%'
      - '&#FCE300⌚ &7Played &f%economy_playtime%'
      - ''
      - '&#00A4FC⌛ &7Next key-all &f%economy_keyall_countdown%'
      - '{shard_cuboid}'
      - '{shard_booster}'
      - ''
      - '&7Ping &#0069D6%economy_ping%ms'
    TEAM-LINE: '&#00A4FC🪓 &7Team &f%economy_team%'
    BOOSTER-LINE: '&#A303F9⚡ &7Booster ends in &f%economy_booster_countdown%'
# ... section continues, see the file on disk for the full block
```

</details>

---

Defaults above match the file shipped in the jar.
