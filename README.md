<h1 align="center">Custom Loot System (CTS)</h1>
<p align="center"><b>A customizable loot system with props, blocks, airdrops, and an in-game loot table editor.</b></p>

<p align="center">
<code>Minecraft 1.20.1</code> · <code>Forge</code> · <code>Client &amp; Server</code> · <a href="https://github.com/yab1oko/custom-loot-system"><code>GitHub</code></a>
</p>

---

## ✨ Overview
CTS is a mapmaking and adventure tool for placing loot in the world without stuffing every corner with vanilla chests. You configure everything in Creative; Survival players just find props, search them, and take what drops. The feel is closer to Tarkov, 7 Days to Die, or Unturned than to a normal Minecraft loot chest.

<p align="center">
<a href="https://www.youtube.com/watch?v=2szhDgz2Yc4"><img src="https://i.ytimg.com/vi/2szhDgz2Yc4/mqdefault.jpg" width="320" alt="CTS overview"><br>▶ Watch CTS overview on YouTube</a>
</p>

## 🧩 Features

### Loot Plate
An invisible floor or wall plate that shows a single item. Right-click to pick it up; the item respawns after a timer. Fill template slots or point it at a loot table, set chance, stack size, and random durability per entry. Flat items lie on the ground; blocks stay 3D. Configured plates stay hidden until you hold a loot plate.

Oversized models shrink automatically to fit the plate. Shift-right-click in Creative and use **−** or **+** to adjust the size from 20% to 300% of the automatic size. Click the percentage to return to **Auto**. Each plate saves its own setting.

<p align="center">
<img src="https://media.forgecdn.net/attachments/description/null/description_010650c8-70d7-4d6d-b956-725ee025b158.gif" alt="Loot Plate" width="375">
</p>

### Searchable Props
Props look like junk, storage, or furniture. Hold use to search, then open a chest-style inventory. They support template items or loot-table mode, a configurable search time, full and empty models, open sounds, and a respawn timer. Optional “needs tool” mode only opens with a matching held item — tools lose durability, stackables are consumed. The server times the search, so the container cannot open early.

### Conversion Wand
Turns a vanilla container (chest, barrel, hopper, dispenser, dropper, shulker box, and more) into a CTS loot container while keeping its look. Confirm before converting; use the wand again to revert. Double chests are not supported. A loot table already on the chest is kept. Saved items are kept when there is no table. Modded chests in `#cts:chest_like` can be converted too.

Click **GUI • CTS (27 slots)** before confirming to switch to the original screen for dispensers and droppers (3×3), hoppers (5×1), or shulker boxes (9×3). The survival menu uses the corresponding Minecraft texture from the active resource pack. The creative editor still holds 27 possible loot entries. A roll can fill only the visible slots. Existing conversions and unsupported modded screens keep the CTS layout. Conversion does not restore automation or redstone behavior.

New conversions store a snapshot of the original block entity in the world. Reverting restores that snapshot, including the original inventory or unopened loot table. A copied CTS item or a library template carries the configuration only. Old conversions cannot recover data that older versions never saved. Conversion stops when more than 27 occupied slots would need to be imported.

**Loot behavior in 4.2**

New template containers roll each chance separately. The visible inventory limits the result. A loot plate chooses one of the successful entries, so even a successful roll can lose to another entry. Existing containers and plates retain their original weighted selection and show weights without a percent sign. A respawn time of zero means one initial roll with no automatic refill. Personal loot uses a separate claim per player.

Back up the world and `config/cts/chest_library.nbt` before updating. Install the same build on clients and server. The library keeps the previous successful file as `chest_library.nbt.bak`. If reading the library fails, stop the server and check the original and backup before restoring a copy.

**Resource packs and item display**

Override `assets/cts/textures/entity/chest.png` in a resource pack to change both the CTS chest block and its inventory item. Use the single chest UV layout (64×64 or a multiple). Converted chests keep their original appearance.

For items that need frame rendering on loot plates, add their IDs to the item tag `data/cts/tags/items/plate_fixed.json` in a data pack. Use `"replace": false` to keep the optional TaCZ entry.

### Loot Table Editor
An in-game book for building chest loot tables and exporting JSON for datapacks and map folders. Entries support chance, stack size, random durability, and random enchantments, plus tag slips with member preview and filters. After exporting to `.minecraft`, run `/exportlt` or `/cts exportlt` in the world to embed them, then `/reload`.

<p align="center">
<img src="https://media.forgecdn.net/attachments/description/1713931/description_dd2b52c1-a126-4682-b803-bd3a59dabead.png" alt="Loot Table Editor" width="278">
</p>

### Tag Slip
Drop a tag slip into any loot slot on a plate, prop, or book. Pick an item or block tag, preview members, then choose All, None, or a custom subset. Selected members can roll on their own when exported; damageable and enchantable items still support random durability and enchantments.

<p align="center">
<img src="https://media.forgecdn.net/attachments/description/null/description_c1b7a21e-c1c0-4b70-8e7d-76e120968fd7.png" alt="Tag slip settings" width="233">
<img src="https://media.forgecdn.net/attachments/description/null/description_8c34a922-4c61-49d0-a658-547889b51869.png" alt="Tag members preview" width="283">
</p>

### Chest Library
A creative catalog of saved containers. Shift-right-click a configured container to save it, then place that entry again. The screen is a searchable list plus a detail card: item slots with chance chips, or the loot-table id when the container uses a table. The catalog is stored in `config/cts/chest_library.nbt`, so it is the same in every world.

## 🪂 Airdrops
Airdrops send a parachute crate into the world — once in an area, or on a timer around a point. Players get a radio warning, then the crate falls with a parachute and opens as searchable loot. A cargo plane can fly over and drop that same crate (`airdrop.plane`, on by default). The flight lasts as long as the flyover sound. The crate glows, smoke rises from the center, and breaking any part breaks the whole drop. Turn the plane off and the crate still appears in the sky.

<p align="center">
<a href="https://www.youtube.com/watch?v=0rfys6DjqYE"><img src="https://i.ytimg.com/vi/0rfys6DjqYE/mqdefault.jpg" width="320" alt="CTS airdrops"><br>▶ Watch CTS airdrops on YouTube</a>
</p>

<p align="center">
<img src="https://media.forgecdn.net/attachments/description/1713931/description_374f199f-23b8-458a-85d9-eadd63121a94.gif" alt="Airdrop crate landing" width="448">
</p>

**Commands**
- `/cts airdrop x1 z1 x2 z2 [loot_table]` — one drop somewhere inside the area
- `/cts airdrop auto <radius> <minutes> [loot_table]` — keep dropping around the spot where you ran the command
- `/cts airdrop auto status` — radius, interval, and time until the next drop
- `/cts airdrop auto clear` — turn automatic drops off
- `/cts refill` — refill the container you are looking at
- `/cts refill nearby [radius]` — nearby containers, default 16, capped at 64
- `/cts refill all confirm` — loaded containers in this dimension
- `/cts inspect` — mode, loot, timers, per-player state, and the required tool

If you omit the loot table, CTS uses the default from config (`config/cts-common.toml` / Mods → CTS → Config), usually `cts:airdrop`.

## 🎮 How to use
In Creative, open the CTS tab (Props, Blocks, Breakables). Shift + right-click a configured block to edit it. Survival players never see the config UI.

Per-player loot is off by default. When it is on, each player gets their own roll. Refill can replace the contents right away or wait until the container is empty. The timer keeps running while the container is open and while the chunk is unloaded. Airdrops stay shared and one-shot.

Open the pause menu → **Mods** to reach CTS settings (default respawn time, default airdrop loot table, and the refill sound). Blocks you already placed keep their own timers.

Optional **JEI** adds a CTS loot page and lets you drag an item into a container template. Optional **KubeJS** can listen for `CtsEvents.lootRolled`, `containerOpened`, `containerRefilled`, and `airdropLanded`.

<p align="center">
<a href="https://discord.gg/tXMBWwSuRp"><img src="https://media.forgecdn.net/attachments/description/1713931/description_c645ea44-90cd-4e8b-9d57-eaeab7081ee4.png" alt="Join Discord" width="560"></a>
</p>

## Stash notes for custom maps

1. Place a CTS container and configure its loot in Creative. Select the stash editor in the CTS tab or use `/give @s cts:clue_editor`.
2. Right-click the container. Enter the note title and directions using landmarks on your map. Notes have no coordinates or waypoint. Enter comma-separated mob IDs such as `minecraft:zombie` or `yblk_zombies:infected_zombie`.
3. Set the horizontal distance from the kill to the container. The default is 500 blocks. Zero allows kills anywhere in that dimension. One eligible site is picked per player kill, then its chance is rolled once (0.4% by default).
4. Enable the note requirement to check the player's inventory on first opening. A separate CTS tool requirement still applies. Right-click a dropped note to read it. If lost, another copy can drop after 24,000 game ticks.
5. For rotating locations give each site the same group name, active count, duration in Minecraft days and shared or personal mode. Leave the group empty for a permanent location. An issued note holds its place until the first opening. CTS manages the refill timer. A one-time container stays exhausted after it is emptied.
6. Distribute the entire world save, including its dimension data. Moving only a structure or region file will not move the saved bindings. Unlink a note with the editor to keep the container and its loot settings.

## More mods by yab1oko
- [Cold Weapons](https://www.curseforge.com/minecraft/mc-mods/cold-weapons)
- [YBLK Fashion](https://www.curseforge.com/minecraft/mc-mods/yblk-fashion)
- [YBLK Features](https://www.curseforge.com/minecraft/mc-mods/yblk-features)
- [Roleplay Materials](https://www.curseforge.com/minecraft/mc-mods/roleplay-materials)

## Feedback
Bugs, balance notes, and ideas: join the Discord — [yab1oko mods](https://discord.gg/tXMBWwSuRp).
