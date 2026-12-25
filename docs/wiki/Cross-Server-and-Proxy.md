# Cross-server & proxy

Run several servers behind Velocity or BungeeCord and let players keep the same money, homes, auctions
and friends on all of them. This page goes through the whole setup once, from an empty network to a test
with two accounts.

Jump: [what you need](#what-you-need) · [proxy](#step-1-set-up-the-proxy) ·
[servers](#step-2-let-the-servers-accept-the-proxy) · [MySQL](#step-3-prepare-mysql) ·
[Redis](#step-4-prepare-redis) · [names](#step-5-give-every-server-its-name) ·
[switch it on](#step-6-switch-cross-server-mode-on) · [check](#step-7-check-that-it-works) ·
[old data](#servers-that-already-have-data) · [extras](#extras-you-can-switch-on) ·
[what is shared](#what-is-shared-and-what-isnt) · [problems](#when-something-doesnt-work)

---

## How it fits together

| Part | What it does |
| :--- | :--- |
| **Proxy** (Velocity or BungeeCord) | Players connect here, and it moves them between the servers |
| **MySQL or MariaDB** | Holds the data that all servers share |
| **Redis** | Tells the other servers right away that something changed, and carries messages between them |
| **This plugin** | Goes on every server. It does **not** go on the proxy |

A proxy alone already works: each server then keeps its own money, homes and auctions. The steps from
[MySQL](#step-3-prepare-mysql) on are what connects them.

## What you need

- Velocity or BungeeCord. For Minecraft 26.4.1 that means Velocity 4.4.1 or BungeeCord build 2119, or newer.
- One MySQL or MariaDB database that every server can reach. SQLite and MongoDB can't be shared.
- One Redis that every server can reach.
- Version 1.1 or newer of this plugin, the same one on every server, with ProtocolLib and PlaceholderAPI next to
  it. Version 1.0 can't share data between servers yet. As long as 1.1 isn't a full release, take the build with
  `-pre` in its name from the [releases page](https://github.com/BeestoXd/UltimateDonutSMP-V2/releases).

The servers don't have to run the same software. Paper, Purpur, Spigot and Folia can be mixed, with one
limit: Spigot can't use Velocity's `MODERN` forwarding.

The examples below use this network. Replace the names, addresses and passwords with your own.

| | Name | Address |
| :--- | :--- | :--- |
| Proxy | | `0.0.0.0:25565` |
| Lobby | `lobby` | `127.0.0.1:25566` |
| First survival server | `crystal` | `127.0.0.1:25567` |
| Second survival server | `amber` | `127.0.0.1:25568` |

---

## Step 1: Set up the proxy

Pick short names in lowercase for the servers now and keep them. You use the same names again in
[step 5](#step-5-give-every-server-its-name).

### Velocity

In `velocity.toml`:

```toml
bind = "0.0.0.0:25565"
online-mode = true
player-info-forwarding-mode = "MODERN"
forwarding-secret-file = "forwarding.secret"

[servers]
lobby = "127.0.0.1:25566"
crystal = "127.0.0.1:25567"
amber = "127.0.0.1:25568"
try = ["lobby"]

[advanced]
bungee-plugin-message-channel = true
```

`bungee-plugin-message-channel` has to stay `true`. The plugin uses that channel to move players, so
without it homes, warps and teleport requests on other servers go nowhere.

If one of your servers runs Spigot, use `player-info-forwarding-mode = "LEGACY"` for the whole network.

### BungeeCord

In `config.yml`:

```yaml
ip_forward: true
online_mode: true
listeners:
- host: 0.0.0.0:25565
  priorities:
  - lobby
servers:
  lobby:
    address: 127.0.0.1:25566
  crystal:
    address: 127.0.0.1:25567
  amber:
    address: 127.0.0.1:25568
```

Only the lines that matter here are shown. Leave the rest of the file as it is.

---

## Step 2: Let the servers accept the proxy

On **every** server, set this in `server.properties`:

```properties
online-mode=false
server-port=25567
```

The proxy checks the accounts, so the servers don't do it a second time. Each server gets its own port.

Then tell the server which proxy to trust:

| Server | Velocity with `MODERN` | BungeeCord, or Velocity with `LEGACY` |
| :--- | :--- | :--- |
| Paper, Purpur | `proxies.velocity` in `config/paper-global.yml` | From 26.4 on `proxies.bungee-cord.enabled: true` in `config/paper-global.yml`, before that `settings.bungeecord: true` in `spigot.yml` |
| Folia | The same as Paper | `settings.bungeecord: true` in `spigot.yml` |
| Spigot | Not possible | `settings.bungeecord: true` in `spigot.yml` |

For Velocity with `MODERN`, `config/paper-global.yml` looks like this. The secret is the text in the
`forwarding.secret` file of the proxy:

```yaml
proxies:
  velocity:
    enabled: true
    online-mode: true
    secret: 'the text from forwarding.secret'
```

`online-mode` in that file is about the **proxy**. Set it to `false` only if the proxy runs in offline mode.

> **Close the server ports to the outside.** With `online-mode=false`, anybody who reaches a server
> directly can join under any name, also yours. Only the port of the proxy may be open. If the servers are
> on other machines, allow just the address of the proxy in the firewall.

Start the proxy and the servers, join through the proxy, and switch with `/server crystal`. Go on once that
works.

---

## Step 3: Prepare MySQL

Create one database and one user for the network:

```sql
CREATE DATABASE ultimatedonutsmp2 CHARACTER SET utf8mb4;
CREATE USER 'uds'@'%' IDENTIFIED BY 'a-long-password';
GRANT ALL PRIVILEGES ON ultimatedonutsmp2.* TO 'uds'@'%';
```

Replace `%` with the address of your servers if you know it. The plugin creates its tables by itself.

Then enter it in `plugins/UltimateDonutSmp2/database.yml`, the same on **every** server:

```yaml
DATABASE:
  TYPE: MYSQL
  MYSQL:
    HOST: 127.0.0.1
    PORT: 3306
    DATABASE: ultimatedonutsmp2
    USERNAME: uds
    PASSWORD: 'a-long-password'
```

If your host gives you a finished database without the right to create others, set
`CREATE-DATABASE: false` as well.

## Step 4: Prepare Redis

Give Redis a password (`requirepass` in `redis.conf`) and don't open its port to the internet. In the same
`database.yml`, again the same on **every** server:

```yaml
REDIS:
  ENABLED: true
  HOST: 127.0.0.1
  PORT: 6379
  PASSWORD: 'another-long-password'
  DATABASE: 0
```

---

## Step 5: Give every server its name

This is the part that differs from server to server. In `plugins/UltimateDonutSmp2/network.yml` on `crystal`:

```yaml
NETWORK:
  ENABLED: true
  LOCAL_SERVER_ID: crystal
  LOCAL_DISPLAY_NAME: Crystal

NETWORK-STATUS:
  LOCAL-SERVER-ID: crystal
  LOCAL-DISPLAY-NAME: Crystal
```

On `amber` it says `amber` and `Amber`, on the lobby `lobby` and `Lobby`.

- `LOCAL_SERVER_ID` has to be the **name from the proxy**. The plugin asks the proxy to send players there.
- Every server needs a **different** one. `crystal` is the default, so a server you forgot has that name.
- **Don't change it later.** Homes, warps, spawners, crates, cuboids, portals and arenas are saved under this
  name, and a server with a new name doesn't load them.

---

## Step 6: Switch cross-server mode on

In `database.yml` on every server:

```yaml
NETWORK-SYNC:
  ENABLED: true
```

If one of the servers already has players and builds, read
[servers that already have data](#servers-that-already-have-data) first.

Now restart every server. A reload isn't enough here, because the connection to the database is made at
startup.

The lobby can take part as well. It should if you want [maintenance](#maintenance-with-a-lobby) to send
players back afterwards.

---

## Step 7: Check that it works

Every server writes this line to the console when it starts:

```
Cross-server mode is on as server 'crystal'. Player balances are shared through MySQL and kept in step over Redis channel 'ultimatedonutsmp2:sync'.
```

`/uds setup` shows the same in its `cross-server` line: `on as 'crystal', balances shared`. If it says
something else, the text is the reason, and [the table below](#when-something-doesnt-work) helps with it.

Then try it with two accounts, one on `crystal` and one on `amber`:

1. `/whereami` on both. The answer names the server.
2. `/pay <player> 100` from one to the other. The money arrives right away.
3. `/msg <player> hello`, and `/r` back.
4. `/tpa <player>`, then `/tpaccept`. The first player changes server and lands next to the second.
5. `/sethome test` on `crystal`, switch to `amber`, and run `/home test`. You end up back on `crystal`.

---

## Servers that already have data

**The old data is in MySQL already.** Spawners, crates, cuboids, portals, arenas, homes and warps from
before don't belong to any server yet. On the **one** server they came from, set this and restart it once:

```yaml
NETWORK-SYNC:
  ENABLED: true
  LEGACY-DATA-OWNER: true
```

The console says how many rows it claimed. Set `LEGACY-DATA-OWNER` back to `false` afterwards. The other
servers leave those rows alone and say so in their console until it's done.

**The old data is in SQLite or MongoDB.** The plugin doesn't copy it into MySQL. After the switch the servers
start with an empty database, while the old file stays where it is. If you want to keep the data, it has to be
moved with a database tool first. Make a backup and try it on a copy.

**Two servers have data of their own.** They can't be merged by the plugin. Decide which one the network
continues with.

---

## Extras you can switch on

### Public chat on all servers

Private messages, team chat and staff chat reach every server by themselves. Public chat doesn't, unless you
turn it on in [config.yml](Config-config.yml) on each server that should take part:

```yaml
CHAT:
  NETWORK-CHAT:
    ENABLED: true
    PREFIX: '&8[&7%server%&8] '
```

### Duels between servers

In [duels.yml](Config-duels.yml) on each server:

```yaml
CROSS_SERVER:
  ENABLED: true
```

Players who queue on different servers can then meet. One server hosts the fight and needs an arena for it, and
afterwards everybody goes back to their own server. With `ALLOWED_MATCH_SERVERS` you can choose the servers
that host, for example `['amber']`. An empty list means all of them.

### The `/servers` menu

`/servers` shows players, software and performance of each server. The other servers have to offer this
information first. On **every** server, in [network.yml](Config-network.yml):

```yaml
NETWORK-STATUS:
  ENDPOINT:
    ENABLED: true
    HOST: 127.0.0.1
    PORT: 8123
    TOKEN: 'one-secret-for-the-whole-network'
```

Servers on the same machine need different ports, for example `8123` and `8124`. If they are on different
machines, `HOST` is the address the others use to reach this one. Change the `TOKEN`, because everybody knows
the default.

Then list the network. This example is for `crystal`, which reads its own values directly and asks `amber`:

```yaml
NETWORK-STATUS:
  SERVERS:
    crystal:
      DISPLAY: Crystal
      SOURCE:
        TYPE: LOCAL
    amber:
      DISPLAY: Amber
      SOURCE:
        TYPE: HTTP
        URL: http://127.0.0.1:8124/status
```

The last step is a slot for each server in [menus.yml](Config-menus.yml):

```yaml
SERVERS-MENU:
  SERVERS:
    crystal:
      SLOT: 12
    amber:
      SLOT: 14
```

The names under `DISPLAY` are also the ones players see in chat, in `/whereami` and on homes of other servers.
The menu only shows the state of a server. To change server, players use the command of the proxy.

### Maintenance with a lobby

`/maintenance on` sends the players of that server to the lobby, and `/maintenance off` brings them back. In
`network.yml`:

```yaml
MAINTENANCE:
  USE_PROXY: true
  LOBBY_SERVER: lobby
```

For the way back, the lobby needs this plugin too, with the same database and Redis. The lobby is the one that
notices that the server is open again.

### Keys for everybody

`/crate keyall <crate> <amount> network` gives keys to the players on all servers. The crate needs the same id
in the `crates.yml` of each server. If one doesn't have it, the answer to the command says which.

### Bedrock players

Geyser belongs on the proxy only. Floodgate has to be on the proxy **and** on every server, with the same
`key.pem`. The steps are on [Bedrock players](Bedrock-Players#behind-velocity-or-bungeecord).

---

## What is shared and what isn't

| Shared by all servers | Stays on its server |
| :--- | :--- |
| Money, shards, stats, player settings | Inventory, XP, health and the position in the world |
| Homes, warps and team homes. Using one on another server takes you there | `/spawn` and the AFK area |
| Teams, team chat and invites | Spawners, crates, cuboids and portals |
| Auction House, Orders and bounties | Duel and FFA arenas |
| Crate keys and the Ender Chest | Staff mode, which gives back the inventory of the server it was used on |
| Friends, ignore lists and private messages | Public chat, until you [turn it on](#public-chat-on-all-servers) |
| Bans, mutes, warnings, freezes and `/hide` | The config files |

**Inventories need another plugin.** If players should carry their items from server to server, add a plugin
that syncs inventories. The Ender Chest of this plugin is shared without one.

**Config files aren't copied.** Prices, menus and limits come from the files of the server a player is on. If they
should be equal everywhere, copy the files, but not `network.yml` and not the spawn locations in `config.yml`.

**Ranks come from LuckPerms.** To have the same ranks everywhere, let LuckPerms use one shared database too.

**Names are used once.** A warp, cuboid, portal or arena needs a name that no other server of the network uses for
the same thing, so there can't be a warp called `shop` on two servers. Crates and managed spawners also can't stand
at the same coordinates on two servers when the worlds have the same name.

Staff can use `/kick`, `/freeze`, `/report` and `/findplayer` on players of other servers, and bans take effect
wherever the player is.

**A server wipe hits everybody.** `/serverwipe` also clears the shared tables such as the Auction House and
Orders. Run it only when the whole network starts over.

---

## When something doesn't work

| What you see | What to do |
| :--- | :--- |
| `DATABASE.TYPE is SQLITE, a file only this server can open` | Set `DATABASE.TYPE: MYSQL` on this server, see [step 3](#step-3-prepare-mysql). |
| `the MySQL connection failed at startup` | Check host, port, user and password, and whether the user may connect from this address. Then restart. |
| `REDIS.ENABLED is false` | Turn Redis on in `database.yml`, see [step 4](#step-4-prepare-redis). |
| `Redis is enabled but could not be reached` | Check host, port, password and firewall. The server tries again every 10 seconds, so there is no need to restart. |
| `NETWORK.LOCAL_SERVER_ID in network.yml is empty` | Enter the name from the proxy, then restart. |
| `belong to no server yet, so this server does not load them` | The rows are from before cross-server mode. See [servers that already have data](#servers-that-already-have-data). |
| Spawners or crates are gone after a change in `network.yml` | `LOCAL_SERVER_ID` was changed. Put the old name back and restart. |
| `/home` or `/tpa` counts down, but the player stays | The proxy doesn't know the name in `LOCAL_SERVER_ID`, or `bungee-plugin-message-channel` is off in `velocity.toml`. |
| `world '...' is not loaded on this server` | The world of that home or warp was renamed or isn't loaded on the server it belongs to. |
| Players start with nothing on the second server | They got another UUID there. The forwarding from [step 2](#step-2-let-the-servers-accept-the-proxy) is missing on that server or differs from the proxy. |
| Players can't join at all after the proxy setup | The secret in `paper-global.yml` isn't the one from `forwarding.secret`, or the proxy is too old for this Minecraft version. |
| A kicked player lands in the lobby and isn't disconnected | Velocity does that with `failover-on-unexpected-server-disconnect = true`. |
| `/servers` shows a server as offline | Open its `URL` on this machine. `error=unauthorized` means it can be reached and the `TOKEN` differs or is missing, which is normal in a browser. No answer means the port or `HOST` is wrong. |

All options are explained on [database.yml](Config-database.yml#section-network-sync),
[network.yml](Config-network.yml) and [duels.yml](Config-duels.yml#section-cross_server).
