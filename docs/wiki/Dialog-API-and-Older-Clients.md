# Dialog API and older Minecraft clients

Players on **Minecraft 1.21.5 or older** cannot use UltimateDonutSMP V2 menus correctly.
This is a Minecraft client limitation, not a plugin bug, and it cannot be patched in
UltimateDonutSMP V2.

**Require Java clients 1.21.6 or newer.** Block 1.21.5 and below on the proxy or with
ViaVersion / ViaBackwards. Do not let those clients onto a live network.

---

## What happens

Join on 1.21.5 or lower (usually through ViaVersion or ViaBackwards) and dialog screens
render as a broken, unusable layout. Commands that open those screens do not present a
usable UI: `/menu`, `/homes`, `/pay`, `/settings`, `/stats`, `/friends`, `/tpa`, `/rtp`,
`/leaderboard`, `/baltop`, `/ranks`, `/store`, `/website`, the question of `/rtpqueue`, and the
searches of `/ah` and `/orders`.
Menus that are chests for everybody, such as the pages of `/ah`, still work for that player.

That is the same result any other plugin gets when it uses Mojang's Dialog API.

---

## Why it cannot be fixed here

[Dialogs](https://minecraft.wiki/w/Dialog) are a **vanilla Minecraft client feature**.
Mojang added the Dialog API in **1.21.6**. The server sends a dialog packet; the client
draws the screen. A 1.21.5 (or older) client has no renderer for that packet, so the
layout is garbage.

UltimateDonutSMP V2 cannot:

- Repair the old client's missing UI
- Detect each player's protocol and swap that player onto chest menus
- Ship a "DonutSMP-style" dual UI that uses dialogs on 1.21.6+ and chests on older
  clients

`DialogSupport` only checks whether **this server** exposes Paper's dialog classes. On
Spigot, or on Paper older than 1.21.6, every screen opens as a chest menu instead. On a current Paper / Purpur / Pufferfish / Folia build (the versions this
plugin actually supports: `26.1.2`–`26.4.1`), dialogs are on for everyone. The plugin does
not look at ViaVersion protocol versions.

Turning `ENABLED: false` in [dialog.yml](Config-dialog.yml) forces chest menus for the
whole server. That is a global switch, not a per-client fallback.

---

## The chest version of a dialog

On Spigot, and with dialogs switched off, players get a chest version of every screen with the same
choices:

- Homes, friends, the main menu, and the player lists of `/pay`, `/tpa` and `/stats` take their
  texts from [dialog.yml](Config-dialog.yml), so you write them once. The icons are in
  `DIALOG-CHEST` in [menus.yml](Config-menus.yml).
- Settings, the profile of `/stats` and the leaderboards have sections of their own in
  `menus.yml`: `PREFERENCES-MENU`, `PLAYER-STATS-MENU` and `TOP-PLAYERS-MENU`.
- `/ranks` has its chest in `RANK-STORE-MENU` in `menus.yml`. The dialog shows the same ranks with the
  same lines.
- Where a dialog has a text field, the chest version asks on a sign.

`SCREENS` in `dialog.yml` switches single dialogs off, for their command and for the buttons that lead to
them. The others stay dialogs then.

A label can start with a picture: `<item:emerald> Sell` shows the item, `<item:block/stone>` a block,
`<head:entity/player/slim/alex>` the face of a skin that is part of the game, and `<shard>` the purple shard
of the shard shop. Chest menus and Bedrock leave the picture out.

Only for admins, `/uds2a` and the picker of `/amethysttool` need dialogs. `/amethysttool give`
works everywhere. The menu on the ESC screen and the G key exists with dialogs only.

---

## What operators should do

1. Tell players the Java client must be **1.21.6 or newer**.
2. On Velocity, BungeeCord, or ViaVersion, **block protocol versions below 1.21.6**.
   That is the supported way to keep 1.21.5-and-older clients off the network.
3. Do not rely on ViaBackwards as a compatibility layer for this plugin's menus.
4. If you have to let older clients in, set `ENABLED: false` in `dialog.yml`. Nobody is sent a
   dialog then, and everybody gets the chest version.

Layout and texts of the dialogs are in [dialog.yml](Config-dialog.yml). `DIALOG` in
`languages/<locale>.yml` can replace a text for one language.

---

## Bedrock players (Geyser / Floodgate)

Bedrock isn't affected by any of this. Geyser turns dialogs into Bedrock forms, so `/menu`, `/pay`,
`/settings` and the other dialog screens open there. Homes, orders, searches and prices have forms of their
own when Floodgate is on the server.

How to set that up, on one server or behind a proxy, and what is different on Bedrock:
[Bedrock players](Bedrock-Players).
