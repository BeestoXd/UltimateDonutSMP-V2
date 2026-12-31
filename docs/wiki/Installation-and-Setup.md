# Installation & Setup

1. Put ProtocolLib + PlaceholderAPI + this jar in `plugins/`.
2. Start the server once. Files appear under `plugins/UltimateDonutSmp2/`.
3. Stand at spawn and run `/setspawn`. Then pick storage (below) if you need MySQL or Redis.

Reload later with `/uds reload`. [config.yml](Config-config.yml) ·
[database.yml](Config-database.yml) · [network.yml](Config-network.yml)

---

## Requirements

| Requirement | Supported | Notes |
| :--- | :--- | :--- |
| **Minecraft** | `26.1.2` – `26.4.1` | Checked in `onEnable()`. Outside this range the plugin disables itself. Later 26.4.x hotfixes are accepted. |
| **Java client** | **1.21.6 or newer** | 1.21.5 and older cannot render Dialog API menus. Block them on the proxy or ViaVersion. See [Dialog API & older clients](Dialog-API-and-Older-Clients). |
| **Server** | Paper, Purpur, Pufferfish, Spigot, Folia | Folia uses the plugin's own scheduler abstraction; everything else uses Bukkit's. The newest Folia is for Minecraft 26.3. |
| **Proxy** | Velocity, BungeeCord | Optional. Minecraft 26.4.1 needs a current one, see [Servers behind a proxy](#servers-behind-a-proxy). |
| **Java** | Java 21+ | The plugin is compiled with `--release 21`. Use the JDK your Paper or Folia build requires. `/ultimatedonutsmp2 setup` reports the running Java version. |
| **Required plugins** | ProtocolLib, PlaceholderAPI | Both are hard dependencies. Missing either one disables UltimateDonutSMP V2. On Minecraft 26.4 and 26.4.1, use the ProtocolLib dev build (see below). |
| **Optional plugins** | Vault, LuckPerms, SkinsRestorer, Apollo, Floodgate, Geyser, Simple Voice Chat, WorldEdit or FAWE | See [Placeholders & Integrations](Placeholders-and-Integrations). |

Install ProtocolLib and PlaceholderAPI in `plugins/` **before** the first boot. The plugin does not
soft-fail and wait for them later.

### ProtocolLib on Minecraft 26.4

ProtocolLib 5.4.0, its latest release, can't read items on Minecraft 26.4 and 26.4.1. Players then don't
see what their items are worth, and a fake player from `/fakeplayer` misses the outer layer of its skin.
The rest works. The plugin says so once when it starts:

```
ProtocolLib 5.4.0 can't read items on Minecraft 26.4.1, so players don't see what their items are worth.
```

`/ultimatedonutsmp2 setup` shows it as well, in the `protocollib` line.

Install the dev build instead, until ProtocolLib publishes a release for 26.4. It comes as two files:

| Server | File | Tested on 26.4.1 |
| :--- | :--- | :--- |
| Paper, Purpur, Pufferfish, Folia | `ProtocolLib.jar` from the [dev build page](https://github.com/dmulloy2/ProtocolLib/releases/tag/dev-build) | `5.5.0-SNAPSHOT-239f6b4` |
| Spigot | `ProtocolLib-Spigot.jar` from [ProtocolLib's build server](https://ci.dmulloy2.net/job/ProtocolLib/) | build 781 |

Spigot can't load the other file and reports `Jar does not contain plugin.yml`. The line
`Version (MC: 26.4.1) has not yet been tested! Proceed with caution.` that ProtocolLib prints on Spigot
is harmless.

### Client version (Dialog API)

Menus use Mojang's native Dialog API, added in Java Edition **1.21.6**. A player on **1.21.5 or
older** (ViaVersion, ViaBackwards, or an old jar) sees broken, unusable screens. `/ah`, `/menu`,
`/homes`, `/pay`, and similar will not work for that player. This cannot be fixed in the plugin —
the old client has no dialog renderer.

The chest version of these screens is **server-wide**: it is used on Spigot, and with `ENABLED: false`
in [dialog.yml](Config-dialog.yml). It does not switch per player. Require 1.21.6+ and block older
protocol versions on Velocity, BungeeCord, or ViaVersion. Full detail:
[Dialog API & older clients](Dialog-API-and-Older-Clients).

### Bedrock (Geyser / Floodgate)

Bedrock players can join through Geyser, and the menus work for them. Install **Floodgate** too, or they get
chests and questions in chat where forms would be easier. Behind a proxy it has to be on the proxy and on
every server, with the same `key.pem`. Step by step: [Bedrock players](Bedrock-Players).

---

## Install

1. Use a [release build](https://github.com/BeestoXd/UltimateDonutSMP-V2/releases), or build the jar with JDK 25:
   ```bash
   mvn clean package
   ```
   The shaded artifact is `target/UltimateDonutSmp2-1.2.jar`.
2. Copy it into the server's `plugins/` folder, next to ProtocolLib and PlaceholderAPI.
3. Start the server. On first boot the plugin writes `plugins/UltimateDonutSmp2/` and extracts every
   bundled YAML file plus `languages/`.

A leftover `messages.yml` from an older install is read as a last-resort fallback for `en_US` only.
New installs never create one. Edit `languages/<locale>.yml` instead — see
[Localization & Messages](Localization-and-Messages).

---

## First things to set

Stand where you want the spawn hub and run:

```
/setspawn
```

That location is used by `/spawn`, by portals that target spawn, and — unless
`SETTINGS.USE-BED-SPAWN` is `true` in [config.yml](Config-config.yml) — by every death. Until you
set it, deaths fall back to vanilla respawn.

Then:

- Pick a language with `LANGUAGE.ACTIVE` in [config.yml](Config-config.yml). `LANGUAGE.PER-PLAYER` shows every
  player the language of their own game instead.
- Turn features on or off with `/ultimatedonutsmp2 features` or `FEATURES.<KEY>.ENABLED`.
- If this server is part of a network, fill in [database.yml](Config-database.yml) and
  [network.yml](Config-network.yml) before you open the doors.

`/ultimatedonutsmp2` is also `/uds` and `/udsmp`.

Coming from UltimateDonutSMP v1, leave `plugins/UltimateDonutSmp` in place and run
`/uds import v1` then `/uds import v1 confirm`. Details:
[Migrating from UltimateDonutSMP (v1)](FAQ#migrating-from-ultimatedonutsmp-v1).

---

## Storage (`database.yml`)

The keys are `DATABASE` and `REDIS`, not a `STORAGE` root. The shipped file looks like this:

```yaml
DATABASE:
  TYPE: SQLITE          # SQLITE, MYSQL or MONGODB
  SQLITE:
    FILE: data/data.db
  MYSQL:
    HOST: localhost
    PORT: 3306
    DATABASE: ultimatedonutsmp2
    USERNAME: root
    PASSWORD: ''
    CREATE-DATABASE: true
    PARAMETERS: useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=utf8
  MONGODB:
    URI: mongodb://localhost:27017
    DATABASE: ultimatedonutsmp2
    CACHE-FILE: data/mongodb-cache.db
    SYNC-ON-AUTOSAVE: true
```

**SQLite** is the default. The file lands at `plugins/UltimateDonutSmp2/data/data.db`, not at the
plugin root. Copy that path — not `database.db` — if you are moving a server.

**MySQL** (or MariaDB) is the one to use when several servers share one database.
`CREATE-DATABASE: true` issues `CREATE DATABASE IF NOT EXISTS` on connect. Pointing servers at
the same database is not enough on its own; see [Sharing balances across
servers](#sharing-balances-across-servers) below.

**MongoDB** keeps a local cache file so short outages do not take the server down. Set
`SYNC-ON-AUTOSAVE` if you want the cache flushed on every autosave rather than only on shutdown.

A full key-by-key breakdown is on [database.yml](Config-database.yml).

---

## Redis and a multi-server network

This part is a summary. The whole setup, step by step and with a test at the end, is on
[Cross-server & proxy](Cross-Server-and-Proxy).

Redis is configured in **`database.yml`**, not in `network.yml`:

```yaml
REDIS:
  ENABLED: true
  HOST: localhost
  PORT: 6379
  PASSWORD: ''
  DATABASE: 0
```

Leave `ENABLED` false on a single server. Nothing else depends on it.

[network.yml](Config-network.yml) then identifies **this** server and lists its siblings:

```yaml
NETWORK:
  ENABLED: true
  LOCAL_SERVER_ID: crystal
  LOCAL_DISPLAY_NAME: Crystal
```

`LOCAL_SERVER_ID` must match the name the proxy uses for this backend. Redis carries staff chat,
helpop, reports, maintenance state, cross-server duels and order sync. Player transfers use
BungeeCord plugin messaging, so the names must also match the proxy configuration.

### Servers behind a proxy

The plugin goes on the servers, not on the proxy. Players with Minecraft 26.4.1 can only join through a
proxy that knows this version:

| Proxy | Version for 26.4.1 | In the config of the proxy |
| :--- | :--- | :--- |
| Velocity | 4.4.1 or newer | `player-info-forwarding-mode = "MODERN"`. Leave `bungee-plugin-message-channel` on, transfers need it |
| BungeeCord | Build 2119 (17 December 2026) or newer | `ip_forward: true` |

Every server has to accept what the proxy forwards. Without it players can't join, or they get another
UUID and start from zero:

| Server | Behind Velocity with `MODERN` | Behind BungeeCord, or Velocity with `LEGACY` |
| :--- | :--- | :--- |
| Paper, Purpur | `proxies.velocity` in `config/paper-global.yml`: `enabled: true` and the `secret` from the `forwarding.secret` file of the proxy | From 26.4 on `proxies.bungee-cord.enabled: true` in the same file, before that `settings.bungeecord: true` in `spigot.yml` |
| Folia | The same as Paper | `settings.bungeecord: true` in `spigot.yml` |
| Spigot | Not possible, use `LEGACY` for the whole network | `settings.bungeecord: true` in `spigot.yml` |

Set `online-mode=false` in the `server.properties` of each server and keep their ports closed to the
outside, so that nobody can join past the proxy. If the proxy itself runs in offline mode, the
`online-mode` next to those keys in `paper-global.yml` has to be `false` too.

Folia 26.3 can be part of such a network. It needs ViaVersion to let 26.4.1 clients in.

### Sharing balances across servers

To let players keep one balance on every server, point all of them at the same MySQL database
and the same Redis, give each its own `LOCAL_SERVER_ID`, and turn on cross-server mode in
`database.yml`:

```yaml
NETWORK-SYNC:
  ENABLED: true
```

Each server then saves balance changes instead of overwriting the total, tells the others when a
balance moves, and reads a player's data again once the server they came from has saved them. Run `/ultimatedonutsmp2 setup` to check that it came up. If the database is SQLite or
MongoDB, or Redis is unreachable, the console says why and the server keeps running on its own.

Balances, the player row, the auction house, teams, bounties, crate keys, follows and ignore
lists are shared. Homes, warps and team homes are shared as well; using one that was set on
another server sends the player there through the proxy, so `LOCAL_SERVER_ID` has to match the
proxy's name for each server. Spawners, crates, cuboids and portals stay with the server they were
placed on.

Ender chests are shared as well. The servers don't need the same software for that: Paper, Purpur, Spigot
and Folia read the items the others saved. An item that a server can't read stays in the database.

Private messages, teleport requests, payments, team chat and staff commands reach players on every server.
Public chat stays on its own server unless you turn on `CHAT.NETWORK-CHAT` in
[config.yml](Config-config.yml) on each of them.

If the database already holds data from before, set `LEGACY-DATA-OWNER: true` under
`NETWORK-SYNC` on the one server that data came from, restart it once, then set it back to
`false`. Details are on [database.yml](Config-database.yml#section-network-sync).

---

## Folia

Folia is supported. All scheduling goes through `SpigotScheduler`, which routes work to Folia's
global, region, entity or async schedulers when those classes exist, and to Bukkit's scheduler
everywhere else. You do not configure this; it is detected from
`io.papermc.paper.threadedregions.RegionizedServer`.

Cuboids, portals, spawners, crystal placement and similar region-owned work run on the owning
region thread. Database work is already async.

---

## Reload versus restart

`/ultimatedonutsmp2 reload` (or `/uds reload`) reads all YAML files again. Switches count after a reload
too, such as the ones under `FEATURES` in [config.yml](Config-config.yml) and `ENABLED` in the other files.
A duel that is running when duels are switched off is played to the end.

You can edit the files while the server is running. Commands that save something, like `/setspawn`,
`/crate` or `/arena`, only change their own setting in the file. What you edited stays there and counts
after the next reload or restart.

If a file can't be read, the console names the file and the line, and the plugin goes on with the
last version that worked, after a restart with the shipped one. The file itself is not touched, so
correct it and reload again.

The one exception is the menu on the ESC screen and the G key, `PAUSE-SCREEN`, `QUICK-ACTIONS` and
`MAIN-SCREEN` in `dialog.yml`. The server only reads it while it starts, so run `/uds reload` and then
restart once.

---

## What an update does to your files

- **Settings you don't have yet are added**, with a copy of the old file in `config-backups/<timestamp>/`.
  They get the value that keeps your server as it was. A new server starts with a 2% tax on payments,
  for example, and yours with 0. These cases are listed in `updated-server-defaults.yml` in the jar.
- **Values you have are never changed.** An update does not turn on what you turned off.
- **The way you write a file doesn't matter.** Two or four spaces per level, names with or without
  quotes, lists on one line: new settings go to the right place. Nothing is added to a section that is
  written on one line, like `BUTTONS: {}`.
- **Entries you deleted stay deleted**, such as a button, a category or an item in a shop. The plugin
  remembers in `data/known-config-entries.txt` which entries it has given you. To get the shipped ones
  back, delete the whole list or section and reload.
- **A text you emptied (`''`) stays empty.**

---

## After install

| Task | Where |
| :--- | :--- |
| Toggle features | `/ultimatedonutsmp2 features` or `FEATURES` in [config.yml](Config-config.yml) |
| Set prices | [worth.yml](Config-worth.yml) |
| Set up crates | [Crates & Spawners](Crates-and-Spawners) |
| Set up duels / FFA / ranked arena | [Duels & Instanced FFA](Duels-and-FFA), [Ranked PvP Arena](Ranked-PvP-Arena) |
| Grant staff tools | [Staff & Security](Staff-and-Security), [Commands & Permissions](Commands-and-Permissions) |
| Wire placeholders | [Placeholders & Integrations](Placeholders-and-Integrations) |
