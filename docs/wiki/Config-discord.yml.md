# `discord.yml`

Sends punishment and staff events to Discord through incoming webhooks. There is no bot
and no JDA dependency — the plugin posts JSON over HTTPS, so all you need is a webhook URL
from a channel's integration settings.

Message templates accept `%player%`, `%uuid%`, `%staff%`, `%reason%`, `%duration%`,
`%date%`, `%id%`, `%server%`, `%scope%` and `%type%`. Leaving a webhook URL empty disables
that notification silently.

| | |
| :--- | :--- |
| **On disk** | `plugins/UltimateDonutSmp2/discord.yml` |
| **Player-facing text** | Not translated. Edit this file directly. |
| **Reload** | `/ultimatedonutsmp2 reload` |

## Sections in this file

| Section | Type | Contents |
| :--- | :--- | :--- |
| [`PUNISHMENT-LOG`](#section-punishment-log) | section | 6 keys |

---

## Section: `PUNISHMENT-LOG`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `PUNISHMENT-LOG.ENABLED` | `boolean` | `true`, `false` | `true` | Turns the `PUNISHMENT-LOG` section on or off. |
| `PUNISHMENT-LOG.URL` | `string` | Any text | `''` | Url. |
| `PUNISHMENT-LOG.HEAD-IMAGE-URL` | `string` | Any text | `https://visage.surgeplay.com/face/128/%uuid_no_dash%` | Head image url. |
| `PUNISHMENT-LOG.MODEL-IMAGE-URL` | `string` | Any text | `https://visage.surgeplay.com/full/384/%uuid_no_dash%` | Model image url. |
| `PUNISHMENT-LOG.BUST-IMAGE-URL` | `string` | Any text | `https://visage.surgeplay.com/bust/384/%uuid_no_dash%` | Bust image url. |

### `PUNISHMENT-LOG.EMBEDS`

#### Entry schema (5 entries)

Each entry under `PUNISHMENT-LOG.EMBEDS` is keyed by a name you choose, and every entry accepts the same options:

#### Shipped entries

| Entry key | `TITLE` |
| :--- | :--- |
| `BAN` | `%player% was banned` |
| `MUTE` | `%player% was muted` |
| `WARN` | `%player% was warned` |
| `KICK` | `%player% was kicked` |
| `BLACKLIST` | `%player% was blacklisted` |

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `AUTHOR-LINE` | `string` | Any text | Required | Author line. |
| `COLOR` | `string` | Any text | Required | Color. |
| `DESCRIPTION` | `string` | Any text | Required | Description. |
| `ENABLED` | `boolean` | `true`, `false` | Required | Turns the `BAN` section on or off. |
| `FOOTER` | `string` | Any text | Required | Footer. |
| `THUMBNAIL` | `string` | Any text | Required | Thumbnail. |
| `TITLE` | `string` | Any text | Required | Title text. Supports `&` colours and `&#RRGGBB` hex. |

<details>
<summary>Default <code>PUNISHMENT-LOG</code> block as shipped</summary>

```yaml
# Configuration section for Punishment Log.
PUNISHMENT-LOG:
  # Determines whether Enabled is enabled or disabled. Available options: true, false
  ENABLED: true
  # The text or value for Url. Available options: Any valid string text
  URL: ''
  # The text or value for Head Image Url. Available options: Any valid string text
  HEAD-IMAGE-URL: https://visage.surgeplay.com/face/128/%uuid_no_dash%
  # The text or value for Model Image Url. Available options: Any valid string text
  MODEL-IMAGE-URL: https://visage.surgeplay.com/full/384/%uuid_no_dash%
  # The text or value for Bust Image Url. Available options: Any valid string text
  BUST-IMAGE-URL: https://visage.surgeplay.com/bust/384/%uuid_no_dash%
  EMBEDS:
    # Configuration section for Ban.
    BAN:
      # Determines whether Enabled is enabled or disabled. Available options: true, false
      ENABLED: true
      TITLE: '%player% was banned'
      # The text or value for Color. Available options: Any valid string text
      COLOR: '#FF0000'
      # The text or value for Description. Available options: Any valid string text
      DESCRIPTION: |-
        **%staff%** banned **%player%**

        Why: ||%reason%||
        How long: %duration%
        When: %date%
        Case: `%id%`
      # The text or value for Thumbnail. Available options: Any valid string text
      THUMBNAIL: '%skin_bust%'
      # The text or value for Author Line. Available options: Any valid string text
      AUTHOR-LINE: Staff log
      # The text or value for Footer. Available options: Any valid string text
      FOOTER: 'Sent from the game server'
    # Configuration section for Mute.
    MUTE:
      # Determines whether Enabled is enabled or disabled. Available options: true, false
      ENABLED: true
      TITLE: '%player% was muted'
      # The text or value for Color. Available options: Any valid string text
      COLOR: '#FFFF00'
      # The text or value for Description. Available options: Any valid string text
      DESCRIPTION: |-
        **%staff%** muted **%player%**

        Why: ||%reason%||
        How long: %duration%
        When: %date%
# ... section continues, see the file on disk for the full block
```

</details>

---

Defaults above match the file shipped in the jar.
