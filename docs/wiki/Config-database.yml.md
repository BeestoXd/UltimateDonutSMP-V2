# `database.yml`

Chooses where player data is stored, and optionally connects the server to Redis.

`DATABASE.TYPE` picks one of three backends. `SQLITE` is the default and needs no setup —
everything lands in a single file under the plugin folder. `MYSQL` (MySQL or MariaDB) is the
one several servers can point at together; turn on [`NETWORK-SYNC`](#section-network-sync) as
well so their balances stay correct. `MONGODB` is supported as well, backed by a local cache
file so the server survives a brief outage. It is single-server only: every autosave rewrites
the whole MongoDB database from that cache.

`REDIS` is separate from your database choice and purely for cross-server messaging:
staff chat, network alerts, maintenance state, cross-server duels and order syncing all
ride on it. Leave `REDIS.ENABLED` off on a single server; nothing else depends on it.

| | |
| :--- | :--- |
| **On disk** | `plugins/UltimateDonutSmp2/database.yml` |
| **Commands** | `/ultimatedonutsmp2 reload` |
| **Player-facing text** | Not translated. Edit this file directly. |
| **Reload** | `/ultimatedonutsmp2 reload` |

## Sections in this file

| Section | Type | Contents |
| :--- | :--- | :--- |
| [`DATABASE`](#section-database) | section | 4 keys |
| [`REDIS`](#section-redis) | section | 13 keys |
| [`NETWORK-SYNC`](#section-network-sync) | section | 5 keys |

---

## Section: `DATABASE`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `DATABASE.TYPE` | `string` | Any text | `SQLITE` | Storage backend. `SQLITE` (default, zero setup), `MYSQL` (shared across a network), or `MONGODB`. |

### `DATABASE.SQLITE`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `DATABASE.SQLITE.FILE` | `string` | Any text | `data/data.db` | Path to the SQLite file, relative to the plugin folder. |

### `DATABASE.MYSQL`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `DATABASE.MYSQL.HOST` | `string` | Any text | `localhost` | Hostname or IP of the remote server. |
| `DATABASE.MYSQL.PORT` | `integer` | Any integer | `3306` | TCP port. |
| `DATABASE.MYSQL.DATABASE` | `string` | Any text | `ultimatedonutsmp2` | Database name. |
| `DATABASE.MYSQL.USERNAME` | `string` | Any text | `root` | Login username. |
| `DATABASE.MYSQL.PASSWORD` | `string` | Any text | `''` | Password. Leave empty if none is set. |
| `DATABASE.MYSQL.CREATE-DATABASE` | `boolean` | `true`, `false` | `true` | Issue `CREATE DATABASE IF NOT EXISTS` on connect. Requires a MySQL user with create rights. |
| `DATABASE.MYSQL.PARAMETERS` | `string` | Any text | `useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=…` | JDBC query string appended to the connection URL. |

### `DATABASE.MONGODB`

#### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `DATABASE.MONGODB.URI` | `string` | Any text | `mongodb://localhost:27017` | Connection URI. |
| `DATABASE.MONGODB.DATABASE` | `string` | Any text | `ultimatedonutsmp2` | Database name. |
| `DATABASE.MONGODB.CACHE-FILE` | `string` | Any text | `data/mongodb-cache.db` | Local cache used to keep serving reads while MongoDB is unreachable. |
| `DATABASE.MONGODB.SYNC-ON-AUTOSAVE` | `boolean` | `true`, `false` | `true` | Flush the local cache to MongoDB on every autosave rather than only on shutdown. |

<details>
<summary>Default <code>DATABASE</code> block as shipped</summary>

```yaml
# Configuration section for Database.
DATABASE:
  TYPE: SQLITE
  # Configuration section for Sqlite.
  SQLITE:
    # The text or value for File. Available options: Any valid string text
    FILE: data/data.db
  # Configuration section for Mysql.
  MYSQL:
    # The text or value for Host. Available options: Any valid string text
    HOST: localhost
    # The numerical value for Port. Available options: Any valid integer
    PORT: 3306
    # The text or value for Database. Available options: Any valid string text
    DATABASE: ultimatedonutsmp2
    # The text or value for Username. Available options: Any valid string text
    USERNAME: root
    # The text or value for Password. Available options: Any valid string text
    PASSWORD: ''
    # Determines whether Create Database is enabled or disabled. Available options: true, false
    CREATE-DATABASE: true
    # The text or value for Parameters. Available options: Any valid string text
    PARAMETERS: useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=utf8
  # Configuration section for Mongodb.
  MONGODB:
    # The text or value for Uri. Available options: Any valid string text
    URI: mongodb://localhost:27017
    # The text or value for Database. Available options: Any valid string text
    DATABASE: ultimatedonutsmp2
    # The text or value for Cache File. Available options: Any valid string text
    CACHE-FILE: data/mongodb-cache.db
    # Determines whether Sync On Autosave is enabled or disabled. Available options: true, false
    SYNC-ON-AUTOSAVE: true
```

</details>

---

## Section: `REDIS`

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `REDIS.ENABLED` | `boolean` | `true`, `false` | `false` | Enable Redis. Required for cross-server staff chat, alerts, maintenance sync, cross-server duels and order syncing. |
| `REDIS.HOST` | `string` | Any text | `localhost` | Hostname or IP of the remote server. |
| `REDIS.PORT` | `integer` | Any integer | `6379` | TCP port. |
| `REDIS.TIMEOUT` | `integer` | Any integer | `2000` | Timeout. |
| `REDIS.PASSWORD` | `string` | Any text | `''` | Password. Leave empty if none is set. |
| `REDIS.DATABASE` | `integer` | Any integer | `0` | Redis logical database index. Use a different index per network if several plugins share the server. |
| `REDIS.MAX-TOTAL` | `integer` | Any integer | `50` | Max total. |
| `REDIS.MAX-IDLE` | `integer` | Any integer | `10` | Max idle. |
| `REDIS.MIN-IDLE` | `integer` | Any integer | `5` | Min idle. |
| `REDIS.TEST-ON-BORROW` | `boolean` | `true`, `false` | `false` | On/off for test on borrow. |
| `REDIS.TEST-ON-RETURN` | `boolean` | `true`, `false` | `false` | On/off for test on return. |
| `REDIS.TEST-WHILE-IDLE` | `boolean` | `true`, `false` | `false` | On/off for test while idle. |
| `REDIS.RECONNECT-DELAY-MS` | `integer` | Any integer | `5000` | Delay before retrying a dropped Redis connection, in milliseconds. |

<details>
<summary>Default <code>REDIS</code> block as shipped</summary>

```yaml
# Configuration section for Redis.
REDIS:
  # Determines whether Enabled is enabled or disabled. Available options: true, false
  ENABLED: false
  # The text or value for Host. Available options: Any valid string text
  HOST: localhost
  # The numerical value for Port. Available options: Any valid integer
  PORT: 6379
  # The numerical value for Timeout. Available options: Any valid integer
  TIMEOUT: 2000
  # The text or value for Password. Available options: Any valid string text
  PASSWORD: ''
  # The numerical value for Database. Available options: Any valid integer
  DATABASE: 0
  # The numerical value for Max Total. Available options: Any valid integer
  MAX-TOTAL: 50
  # The numerical value for Max Idle. Available options: Any valid integer
  MAX-IDLE: 10
  # The numerical value for Min Idle. Available options: Any valid integer
  MIN-IDLE: 5
  # Determines whether Test On Borrow is enabled or disabled. Available options: true, false
  TEST-ON-BORROW: false
  # Determines whether Test On Return is enabled or disabled. Available options: true, false
  TEST-ON-RETURN: false
  # Determines whether Test While Idle is enabled or disabled. Available options: true, false
  TEST-WHILE-IDLE: false
  # The numerical value for Reconnect Delay Ms. Available options: Any valid integer
  RECONNECT-DELAY-MS: 5000
```

</details>

---

## Section: `NETWORK-SYNC`

The setup of a whole network, step by step: [Cross-server & proxy](Cross-Server-and-Proxy).

Runs several servers behind one proxy on one shared database. Each server needs the same
`MYSQL` database, the same Redis and its own `NETWORK.LOCAL_SERVER_ID` in
[network.yml](Config-network.yml), set to the name the proxy uses for that server.

With it on, a save writes the change to a player's money and shards instead of the total, so a
payment made on one server is never overwritten by another server saving the same player. The
server that changed a balance says so over Redis, and the server the player is on picks up the
new value straight away. Behind a proxy a player reaches the new server before the old one has
saved them, so the new server saves only their balance until the old one reports its save (or
`HANDOFF-WAIT-MS` runs out), then reads their data again. Switching servers is not delayed.

With `SQLITE` or `MONGODB`, or with `REDIS.ENABLED: false`, cross-server mode refuses to start.
The console says why, and the server keeps running on its own as before. If Redis is enabled but
doesn't answer, the server tries again every 10 seconds and turns cross-server mode on once it
does; in the meantime it already saves balances as changes, so it can't overwrite the others.
`/ultimatedonutsmp2 setup` shows the current state on its `cross-server` line.

Money, shards and the rest of the player row, the auction house, teams, bounties, crate keys,
follows and ignore lists are shared. A listing bought on one server disappears from the others
straight away, and a seller playing elsewhere still gets their payout and the sale message.
`/pay` and `/shardpay` find players on every server; the recipient's own payment settings apply.

`/msg` and `/r` reach players on every server as well, and a conversation carries on after either
side switches. The receiving server checks that player's ignore list and message settings.

`/tpa` and `/tpahere` work between servers too. Once accepted, the player who travels gets the usual
countdown, goes through the proxy and lands where the other player is standing at that moment.

Team chat reaches members on every server, and so do team invites, join notices and kicks.

Staff can use `/kick`, `/freeze`, `/report` and `/findplayer` on a player who is on another server; the
exempt permissions count there as well. `/friends` and `/alts` show who is online anywhere on the
network. A proxy set up to catch kicked players, like Velocity's
`failover-on-unexpected-server-disconnect`, moves them to its fallback server instead of
disconnecting them.
Bounties and crate keys are added and taken inside the database, so two servers raising the same
bounty both count and a bounty is only ever paid once.

Wipes cover the whole network. `/playerwipe` and `/playerunwipe` make the server holding that
player read their data back from the database, and `/ultimatedonutsmp2 statswipe` resets stats, teams, homes and
bounties on every server, not only the one that ran it.

Punishments reach players wherever they are. A ban or blacklist issued on one server kicks the
player from the server they're playing on, and a warn, mute or voice mute shows them its message
there.

A freeze holds on every server, and staff can lift it from any of them. `/hide` aliases follow the
player the same way. Staff mode belongs to the server it was turned on in: each one stores that
server's inventory and gives it back there.

Homes, warps and team homes are shared too, and each one remembers the server it was set on.
Using one from another server runs the usual countdown, sends the player to that server through
the proxy, and teleports them when they arrive. Warp names are shared across the network, so
two servers cannot each have their own warp with the same name.

Spawners, crates, cuboids, portals, duel arenas and FFA arenas belong to the server they were made
on, and each server loads only its own. Cuboid, portal and arena names must be unique across the network: a name another
server already uses is refused, with a console warning. Two servers also cannot bind crates, or
place managed spawners, at the same world name and coordinates.

Data saved before cross-server mode was turned on belongs to no server. Set
`LEGACY-DATA-OWNER: true` on the one server it came from and restart that server once; it claims
those rows and logs how many. Until then the other servers leave those spawners, crates, cuboids
and portals alone and say so in the console, and old homes and warps act as if they were on
whichever server the player is using.

Not shared yet: the chat line announcing a new bounty only reaches players on the server it came from. A server wipe still clears network-wide tables such as the auction
house and orders for every server, so run one only when the whole network is being wiped.

### Options

| Option path | Type | Accepted values | Default | What it does |
| :--- | :--- | :--- | :--- | :--- |
| `NETWORK-SYNC.ENABLED` | `boolean` | `true`, `false` | `false` | Turn cross-server mode on. Needs `DATABASE.TYPE: MYSQL` and `REDIS.ENABLED: true`. |
| `NETWORK-SYNC.CHANNEL` | `string` | Any text | `ultimatedonutsmp2:sync` | Redis channel the servers use to announce balance changes. Must match on every server. |
| `NETWORK-SYNC.KEY-PREFIX` | `string` | Any text | `ultimatedonutsmp2:` | Prefix for the Redis keys that record which server a player is on. Must match on every server. |
| `NETWORK-SYNC.HANDOFF-WAIT-MS` | `integer` | `0` to `30000` | `10000` | How long, in milliseconds, a server saves only the balance of a player who just switched in, waiting for the server they left to report its save. `0` turns this off. |
| `NETWORK-SYNC.LEGACY-DATA-OWNER` | `boolean` | `true`, `false` | `false` | On exactly one server: claim the spawners, crates, cuboids, portals, homes and warps saved before cross-server mode. Restart once, then turn it back off. |

<details>
<summary>Default <code>NETWORK-SYNC</code> block as shipped</summary>

```yaml
# Configuration section for Network Sync.
# Lets several servers behind one proxy share one database. Every server needs the same
# MYSQL database (MySQL or MariaDB) above, the same Redis, and its own NETWORK.LOCAL_SERVER_ID
# in network.yml, matching the proxy's name for it. SQLITE and MONGODB are refused: the
# console says why and the server keeps running on its own
NETWORK-SYNC:
  # Turn cross-server mode on. Available options: true, false
  ENABLED: false
  # Redis channel the servers use to tell each other that a balance changed
  # Available options: Any valid string text
  CHANNEL: ultimatedonutsmp2:sync
  # Prefix for the Redis keys that record which server a player is on
  # Available options: Any valid string text
  KEY-PREFIX: 'ultimatedonutsmp2:'
  # A player switching servers arrives before the server they left has saved them. For up to
  # this long, in milliseconds, the new server saves only their balance and waits for the old
  # one to report its save, then reads their data again. 0 turns this off. Available options:
  # 0 to 30000
  HANDOFF-WAIT-MS: 10000
  # Spawners, crates, cuboids, portals, homes and warps saved before cross-server mode belong
  # to no server. Set this to true on the one server they came from and restart it once: it
  # claims them, and the other servers leave them alone. Available options: true, false
  LEGACY-DATA-OWNER: false
```

</details>

---

Defaults above match the file shipped in the jar.
