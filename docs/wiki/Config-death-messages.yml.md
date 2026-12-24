# `death-messages.yml`

Replaces vanilla death messages with the plugin's own wording, keyed by damage cause.
Because the text is localized, translating these is usually better done under
`DEATH_MESSAGES` in `languages/<locale>.yml` than by editing this file directly.

Whether a player actually sees another player's death message is a per-player choice —
the `deathmessages` player setting can limit them to friends only, or turn them off.

Direct player-versus-player kills always format as `&c☠ <victim> was slain by <killer>`
in chat. The message keys defined here and in `languages/<locale>.yml` `DEATH_MESSAGES`
apply to environmental and mob deaths, with the `.PVP` sub-keys used when a non-player
damager or hostile projectile knocked or pushed the player into a hazard.


| | |
| :--- | :--- |
| **On disk** | `plugins/UltimateDonutSmp2/death-messages.yml` |
| **Player-facing text** | `DEATH_MESSAGES` in `languages/<locale>.yml`. A text you change in this file wins over it |
| **Reload** | `/ultimatedonutsmp2 reload` |

## Sections in this file

| Section | Type | Contents |
| :--- | :--- | :--- |
| [`MESSAGES`](#section-messages) | section | 22 keys |

---

## Section: `MESSAGES`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `MESSAGES.ENABLED` | `boolean` | `true`, `false` | `true` | Turns the `MESSAGES` section on or off. |
| `MESSAGES.PREFIX` | `string` | Any text | `&c☠ ` | Text prepended to every message from this feature. |
| `MESSAGES.BLOCK-EXPLOSION` | `string` | Any text | `{player} stood too close to the blast` | Block explosion. |
| `MESSAGES.CONTACT` | `string` | Any text | `{player} got too close to something sharp` | Contact. |
| `MESSAGES.ENTITY-ATTACK` | `string` | Any text | `{player} lost a fight against {killer}` | Entity attack. |
| `MESSAGES.FALLING-BLOCK` | `string` | Any text | `{player} did not look up in time` | Falling block. |
| `MESSAGES.LIGHTNING` | `string` | Any text | `{player} was picked out by a thunderstorm` | Lightning. |
| `MESSAGES.POISON` | `string` | Any text | `{player} did not survive the poison` | Poison. |
| `MESSAGES.STARVATION` | `string` | Any text | `{player} forgot to eat` | Starvation. |
| `MESSAGES.SUFFOCATION` | `string` | Any text | `{player} had no room left to breathe` | Suffocation. |
| `MESSAGES.SUICIDE` | `string` | Any text | `{player} chose to start over` | Suicide. |
| `MESSAGES.THORNS` | `string` | Any text | `{player} found out what thorns do` | Thorns. |
| `MESSAGES.WITHER` | `string` | Any text | `{player} crumbled to dust` | Wither. |
| `MESSAGES.DEFAULT` | `string` | Any text | `{player} did not make it` | Default. |

### Entry schema (8 entries)

Each entry under `MESSAGES` is keyed by a name you choose, and every entry accepts the same options:

### Shipped entries

| Entry key |  |
| :--- |  |
| `DROWNING` |  |
| `FALL` |  |
| `FIRE` |  |
| `FIRE-TICK` |  |
| `LAVA` |  |
| `PROJECTILE` |  |
| `VOID` |  |
| `ENTITY-EXPLOSION` |  |

| Key | Type | Accepted values | Required? | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `NORMAL` | `string` | Any text | Required | Normal. |
| `PVP` | `string` | Any text | Required | Pvp. |

<details>
<summary>Default <code>MESSAGES</code> block as shipped</summary>

```yaml
MESSAGES:
  # Determines whether Enabled is enabled or disabled. Available options: true, false
  ENABLED: true
  # The text or value for Prefix. Available options: Any valid string text
  PREFIX: '&c☠ '
  # The text or value for Block Explosion. Available options: Any valid string text
  BLOCK-EXPLOSION: '{player} stood too close to the blast'
  # The text or value for Contact. Available options: Any valid string text
  CONTACT: '{player} got too close to something sharp'
  # Configuration section for Drowning.
  DROWNING:
    # The text or value for Alone. Available options: Any valid string text
    ALONE: '{player} ran out of air'
    # The text or value for By Player. Available options: Any valid string text
    BY-PLAYER: '{player} ran out of air while {killer} gave chase'
  # The text or value for Entity Attack. Available options: Any valid string text
  ENTITY-ATTACK: '{player} lost a fight against {killer}'
  # Configuration section for Fall.
  FALL:
    # The text or value for Alone. Available options: Any valid string text
    ALONE: '{player} misjudged the drop'
    # The text or value for By Player. Available options: Any valid string text
    BY-PLAYER: '{player} was sent over the edge by {killer}'
  # The text or value for Falling Block. Available options: Any valid string text
  FALLING-BLOCK: '{player} did not look up in time'
  # Configuration section for Fire.
  FIRE:
    # The text or value for Alone. Available options: Any valid string text
    ALONE: '{player} stepped into the flames'
    # The text or value for By Player. Available options: Any valid string text
    BY-PLAYER: '{player} backed into the flames in front of {killer}'
  # Configuration section for Fire Tick.
  FIRE-TICK:
    # The text or value for Alone. Available options: Any valid string text
    ALONE: '{player} could not put out the fire'
    # The text or value for By Player. Available options: Any valid string text
    BY-PLAYER: '{player} was still burning when {killer} won'
  # Configuration section for Lava.
  LAVA:
    # The text or value for Alone. Available options: Any valid string text
    ALONE: '{player} went for a dip in lava'
    # The text or value for By Player. Available options: Any valid string text
    BY-PLAYER: '{player} chose lava over {killer}'
  # The text or value for Lightning. Available options: Any valid string text
  LIGHTNING: '{player} was picked out by a thunderstorm'
  # The text or value for Poison. Available options: Any valid string text
  POISON: '{player} did not survive the poison'
  # Configuration section for Projectile.
# ... section continues, see the file on disk for the full block
```

</details>

---

Defaults above match the file shipped in the jar.
