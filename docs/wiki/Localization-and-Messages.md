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
- What is shown to all players in one place, for example a hologram, stays in `ACTIVE`. So do items
  that the plugin hands out, such as spawners and amethyst tools: otherwise the ones of two players
  would not stack.

## Bundled locales

| File | Language | Keys |
| :--- | :--- | ---: |
| `en_US.yml` | English (US) | 3,859 |
| `de_DE.yml` | Deutsch | 3,817 |
| `id_ID.yml` | Bahasa Indonesia | 3,817 |
| `es_ES.yml` | Español | 3,814 |
| `fr_FR.yml` | Français | 3,814 |
| `pt_BR.yml` | Português (Brasil) | 3,812 |
| `ru_RU.yml` | Русский | 3,816 |
| `zh_CN.yml` | 简体中文 | 3,816 |

`en_US` is the complete file. A text that is missing in another one comes from `FALLBACK`. Nearly
everything players read is translated; what only staff and admins read is mostly still in English.

---

## What's in a language file

| Section | Keys | Holds |
| :--- | ---: | :--- |
| `MESSAGES` | 594 | Command and chat replies |
| `MENUS` | 532 | Chest GUI titles and lore |
| `CONFIG` | 493 | Overrides for text inside feature YAML |
| `BUILTIN` | 1,971 | Texts without a section of their own, found by a hash. Change values, never keys |
| `ORDERS` | 150 | Orders board |
| Other | 119 | Death messages, time units, Quick Buy, Bedrock forms, common, display, meta |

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

`BUILTIN` has the texts that no other section covers: fixed ones of the code, and the shipped texts of
`dialog.yml`, `config.yml`, `pvp.yml`, the guide and the rules in `menus.yml`, and most of `shop.yml`. The
key is a hash of the English text:

```yaml
BUILTIN:
  91fd29e3892cfec4f2d6: '&7Target is offline.'
```

Search for the text you see in the game, change the value, and run `/uds reload`. The key has to stay,
because the plugin finds the text by it. `{1}` and `{2}` stand for what the plugin puts in; they can
change places.

A text you change in its YAML file is what everybody sees, and its entry here is not used any more.

---

## After an update

New texts are added to your language files by themselves. An update can also bring better translations.
Those replace a text once, and only if it was never yours: it is still in English, or it is one that an
earlier version shipped. Everything you wrote stays, and so does what you change afterwards. The file
from before is in `language-backups/`.

`META.VERSION` is how the plugin knows which translations it has put in already. Leave it as it is.

---

## Formatting

`&a`, `&#RRGGBB`, and MiniMessage tags (`<red>`, `<#RRGGBB>`) can share a line.
`%economy_*%` and `{player}` / `{amount}` tokens work in language strings.
Write `\n` anywhere in a language value (single-quoted or double-quoted) to start a new line, or `\\n` to show a literal `\n`. In menu lore lists, `\n` splits into separate tooltip lines.

---

## Add a language

1. Copy `en_US.yml` to `languages/<your_locale>.yml`.
2. Set `META.NAME`. Translate values; leave key paths and `BUILTIN` hashes alone.
3. Set `LANGUAGE.ACTIVE` and keep `FALLBACK: en_US`.
4. `/uds reload`.

Custom files in `languages/` are not overwritten on update. Prefer a new file name over
editing `en_US.yml` in place.
