# Bedrock players (Geyser & Floodgate)

Bedrock players join a Java server through [Geyser](https://geysermc.org), and
[Floodgate](https://geysermc.org/wiki/floodgate/) lets them in without a Java account. The menus of
this plugin work for them. Use both: Geyser alone gets players in, but the native forms need Floodgate.

Checked with Bedrock 26.71 on Windows, Geyser 2.12.2 and Floodgate 2.2.5 behind Velocity.

---

## What Bedrock players get

| On Java | On Bedrock |
| :--- | :--- |
| Dialogs (`/menu`, `/settings`, `/pay`, `/stats`, `/friends`, `/tpa`, `/leaderboard`) | The same screens as Bedrock forms. Geyser translates them. |
| Chest menus (`/ah`, `/shop`, crates, spawners and so on) | The same chests. A menu that leads to another one takes about half a second longer, because Bedrock has to finish closing the first. |
| `/homes`, `/orders`, picking an item for Quick Buy | Forms made for Bedrock, with Floodgate |
| Typing a search, a price or an amount on a sign or in a dialog | A form with a text field, with Floodgate |

**What is different**

- Menus have no right-click or shift-click on Bedrock. To remove a search, search for nothing. To look into
  a shulker box in the auction house, click the listing and then the box in the confirm menu. Shift-click
  extras, such as shop favorites and spawner loot filters, are Java only.
- Icons in button labels and the "Sprite" scoreboard style don't exist there. Labels come without icons,
  and players who chose "Sprite" see "Modern". In place of the purple shard on the scoreboard and in the
  shard shop they see `★`, the `SYMBOL` of `CURRENCY.SHARDS` in [config.yml](Config-config.yml).
- Chat lines can't be clicked. Teleport requests and team invites name the command to type.

**Names start with a dot.** Floodgate puts a `.` in front of Bedrock names, so that they can't clash with
Java ones. It belongs to the name in commands: `/pay .Steve 100`, `/tpa .Steve`, `/ban .Steve`.

---

## One server

1. Put Geyser and Floodgate for Spigot/Paper into `plugins/` and start the server once.
2. In `plugins/Geyser-Spigot/config.yml`, set `auth-type: floodgate` in the `java` section.
3. Open the Bedrock port, `19132` by default, for TCP **and** UDP. Players find the server over TCP and play
   over UDP. It can't be the port of the Java server.
4. Restart the server.

---

## Behind Velocity or BungeeCord

Floodgate has to be on the proxy **and** on every server behind it. With only the proxy set up, Bedrock
players get in, but the servers can't send them forms.

1. **Proxy:** install Geyser and Floodgate for your proxy and start it once. Geyser belongs only here, not on
   the servers.
2. **Proxy:** in Geyser's `config.yml`, set `auth-type: floodgate` in the `java` section.
3. **Proxy:** in `plugins/floodgate/config.yml`, set `send-floodgate-data: true`.
4. **Proxy:** open the Bedrock port, `19132` by default, for TCP **and** UDP. The servers behind the proxy
   don't need it.
5. **Every server:** install Floodgate for Spigot/Paper and start the server once.
6. **Every server:** copy `plugins/floodgate/key.pem` from the proxy over the one in
   `plugins/floodgate/`. Treat it like a password: whoever has it can join as any Bedrock player.
7. Restart the proxy and the servers.

Run `/ultimatedonutsmp2 setup` on each server afterwards. The `bedrock` line says whether Floodgate is
there, and names a Bedrock player who came in without this server's Floodgate knowing them. The console
says the same once.

**Newer Minecraft versions.** When the server runs a version that Geyser doesn't speak yet, Bedrock players
can't join. Put ViaVersion and ViaBackwards on each server until Geyser catches up.

### Without Floodgate on a server

Bedrock players without a linked Java account are still recognised, because Floodgate gives them an ID that
no Java player has. They get chest menus instead of forms, and questions in chat instead of text fields.
After an answer in chat they have to close the chat, since Bedrock keeps it open and no menu can open
behind it. Players with a linked Java account look like Java players on such a server.

---

## When something doesn't work

| What you see | What to do |
| :--- | :--- |
| Bedrock players can't find or reach the server | Open the Bedrock port for TCP as well as UDP. Older Geyser versions only needed UDP. |
| Bedrock players get chests where this page promises forms | Floodgate is missing on that server, or `key.pem` differs from the proxy's. Check the `bedrock` line of `/ultimatedonutsmp2 setup`. |
| "Please connect through the official Geyser" when joining | The two `key.pem` files are different. Copy the proxy's again and restart. |
| `/orders` opens a chest although Floodgate works | `BEDROCK.ENABLED` in [orders.yml](Config-orders.yml) is `false`. |
| Picking an item in Quick Buy opens a chest list | `QUICK-BUY.BEDROCK.ENABLED` in [shop.yml](Config-shop.yml) is `false`. |
| `/menu`, `/pay` or `/settings` don't open at all | Update Geyser. Versions from before mid-2025 can't show dialogs. |
| A command can't find a Bedrock player | Type the dot as well: `.Steve`. |
