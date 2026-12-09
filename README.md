![LumenStackableShulkers](docs/thumbnail.png)

# LumenStackableShulkers

Empty shulker boxes stack to 16 or 64. Filled ones stay at 1. A standalone replacement for Carpet's `stackableShulkerBoxes` rule, for Fabric on Minecraft 26.3.

## Behavior
- Only **empty** shulker boxes (all 17 colors) stack. Once a box holds anything, its stack size is 1 again.
- The size is enforced the same way everywhere (slots, shift-click, hoppers, droppers, item merging), because the mod patches `ItemStack.getMaxStackSize` on both sides.
- Allowed sizes: `1` (vanilla), `16` (default) and `64`.

## Configuration
`config/lumenstackableshulkers.json` (server):

```json
{ "stackSize": 16 }
```

In game (ops): `/lumenstackableshulkers get` and `/lumenstackableshulkers set <1|16|64>`. Changes apply immediately and are sent to connected clients.

Invalid values never crash and never go below 1: `0` or negative gives 1, `2`-`8` gives 1, `9`-`39` gives 16, `40` and up (including 100+) gives 64, and a warning is logged. A file that cannot be parsed at all (broken JSON, text, `20.5`, empty) is ignored, left untouched, and the default 16 is used (ERROR in the log).

### Migrating from StackableShulkers 0.1.x
If `config/lumenstackableshulkers.json` does not exist but `config/stackableshulkers.json` does, its value is copied once. The old file is never deleted. **Remove `stackableshulkers-*.jar` from `mods/`.** If both jars are present, this mod logs an ERROR (`REMOVE stackableshulkers-0.1.1`) and disables itself (no mixin, no command, no network); the old jar keeps working, so nothing is lost and nothing crashes.

### Existing stacks and what NOT to do
- **Never start the server without this mod while empty-shulker stacks exist.** Vanilla caps a shulker stack at 1. Tested: ender chest contents are trimmed to the cap on load (the extra shulkers are deleted). Chests and inventories kept the counts on load in the test, but over-stacks are unsupported by vanilla logic, so treat it as data loss.
- **A smaller `stackSize` than the stacks already saved does not trim them.** The mod keeps the saved count wherever vanilla would trim it (ender chests, donkeys and llamas, shelves, hoppers picking up a dropped stack, backpacks and other `minecraft:container` items), and logs a WARN at startup whenever `stackSize` is below 64. Such stacks cannot be merged or topped up until you split them. Lowering with `/lumenstackableshulkers set` prints the same warning.
- Verified by `./gradlew runMigrationTest`: stacks of 64, 16 and 37 in a chest, an ender chest and a player inventory survive restarts at sizes 64, 16, 1 and back to 64.

### Clients without the mod
They are not disconnected: the packet only carries the item count, and the mod's own channel is simply never sent to them. But they compute a max of 1, so **in chests and other containers a stack shows no number** (the client's own copy of the container cuts it to 1; the server still has all of them), they cannot merge stacks client-side and may get "ghost" slot corrections. The player's own inventory still shows the number. Install the mod on clients.

With the mod installed, if some other mod removes the number of a stacked empty shulker in a container slot, this mod draws it.

## Installation
Required on **both client and server** (the client takes the value from the server when it joins). Needs Fabric Loader 0.19.3+ and Fabric API. Remove Carpet's `stackableShulkerBoxes` rule when you install this.

## Building
`./gradlew build` (jar in `build/libs/`), `./gradlew runServerTest` for the headless server test, `./gradlew runMigrationTest` for the multi-restart persistence test and `./gradlew runConflict` for the old-jar coexistence test (test port 25863).

MIT licensed. Report issues at https://github.com/lumenmcsmp/LumenStackableShulkers/issues
