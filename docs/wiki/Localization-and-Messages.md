# Localization & Messages

All chat, menu, and dialog text lives in `plugins/UltimateDonutSmp2/languages/`.
Set `LANGUAGE.ACTIVE` in [config.yml](Config-config.yml).

**There is no `messages.yml`.** A leftover file from an old install is only a last-resort
fallback for `en_US`. New installs never create one. Edit `MESSAGES` in the language file.

---

## Choosing a language

```yaml
LANGUAGE:
  ACTIVE: en_US
  FALLBACK: en_US
  PER-PLAYER: true
```

`ACTIVE` is the file name without `.yml`. Missing keys fall back to `FALLBACK`, then to a
hardcoded default, then to `missing language key: <path>`.

Aliases work: `en`, `english`, `id`, `pt-BR`.

### Every player in their own language

With `PER-PLAYER: true` a player reads menus, dialogs, and messages in the language that is set in
their game, and a change there counts right away. Bedrock players have it too. New servers start with
it, on a server that was updated it is off.

- `de_at` and `de_ch` get `de_DE` if they have no file of their own. The same goes for every other language.
- A player whose language has no file gets `ACTIVE`, and so does the console.
- A text you changed in a YAML file or in the file of `ACTIVE` is what everybody sees. To translate it,
  change it in the files of the other languages as well.
- What is shown to all players in one place, for example a hologram, stays in `ACTIVE`.

## Bundled locales

| File | Language | Keys |
| :--- | :--- | ---: |
| `en_US.yml` | English (US) | 3,084 |
| `de_DE.yml` | Deutsch | 2,777 |
| `id_ID.yml` | Bahasa Indonesia | 2,775 |
| `es_ES.yml` | Español | 2,743 |
| `fr_FR.yml` | Français | 2,743 |
| `pt_BR.yml` | Português (Brasil) | 2,743 |
| `ru_RU.yml` | Русский | 2,743 |
| `zh_CN.yml` | 简体中文 | 2,743 |

`en_US` is the complete file. A text that is missing in another one comes from `FALLBACK`.

---

## What's in a language file

| Section | Keys | Holds |
| :--- | ---: | :--- |
| `MESSAGES` | 586 | Command and chat replies |
| `MENUS` | 494 | Chest GUI titles and lore |
| `CONFIG` | 492 | Overrides for text inside feature YAML |
| `BUILTIN` | 1,247 | Fixed texts of the code, found by a hash. Change values, never keys |
| `ORDERS` | 147 | Orders board |
| Other | 118 | Death messages, time units, Quick Buy, Bedrock forms, common, display, meta |

---

## Edit layout in YAML, wording in the language file

```
crates.yml   +  CONFIG.CRATES in languages/<locale>.yml   →  what players see
menus.yml    +  MENUS
```

A slot number or price stays in `crates.yml`. A button name goes in `CONFIG.CRATES`. If you changed
the text in `crates.yml` itself, that one is shown and the language file is not asked.

| Overlay | File |
| :--- | :--- |
| `MENUS` | [menus.yml](Config-menus.yml) |
| `DIALOG` | [dialog.yml](Config-dialog.yml) |
| `DEATH_MESSAGES` | [death-messages.yml](Config-death-messages.yml) |
| `CONFIG.SHOP` / `WORTH` / `RTP` / `CRATES` / `SPAWNERS` / `SPAWN_STASH` / `AMETHYST_TOOLS` / `AUCTION_HOUSE` / `ORDERS` / `DUELS` / `FFA` / `PVP` / `ENDER_CHEST` / `INVSEE` / `FREEZE` / `STAFF_MODE` / `NETWORK` / `SERVER_WIPE` / `HIDE` / `ENCHANTMENTS` | matching feature file |

Not overlaid (edit the file itself): `config.yml`, `database.yml`, `discord.yml`,
`scoreboard.yml`, `sounds.yml`, `filter.yml`, `anvil-moderation.yml`, `offenses.yml`.

### Texts without a name of their own

`BUILTIN` has the fixed texts that are written in the code and not in a YAML file, such as many answers
of admin commands. The key is a hash of the English text:

```yaml
BUILTIN:
  91fd29e3892cfec4f2d6: '&7Target is offline.'
```

Search for the text you see in the game, change the value, and run `/uds reload`. The key has to stay,
because the plugin finds the text by it. Many of these are still in English in the other languages.

---

## Formatting

`&a`, `&#RRGGBB`, and MiniMessage tags (`<red>`, `<#RRGGBB>`) can share a line.
`%economy_*%` and `{player}` / `{amount}` tokens work in language strings.

---

## Add a language

1. Copy `en_US.yml` to `languages/<your_locale>.yml`.
2. Set `META.NAME`. Translate values; leave key paths and `BUILTIN` hashes alone.
3. Set `LANGUAGE.ACTIVE` and keep `FALLBACK: en_US`.
4. `/uds reload`.

Custom files in `languages/` are not overwritten on update. Prefer a new file name over
editing `en_US.yml` in place.
