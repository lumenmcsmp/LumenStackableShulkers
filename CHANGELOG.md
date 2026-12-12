# Changelog

## 0.4.0
- Commands: everything the mod offers now hangs from the single `/lumen` root (see the table in LumenMC `docs/COMANDOS.md`). The old `/lumen*` roots are gone, with no aliases.

## 0.3.0
- Every command now starts with `/lumen` (see the README); the old short names and aliases were removed.

## 0.2.4
- `/lumenstackableshulkers` replies in Spanish for es_* clients (resolved on the server).

## 0.2.3
- Client: if another mod removes the number of a stacked empty shulker in a container slot, it is drawn by this mod (never twice).
- Documented why a chest slot shows no number: a client without this mod cuts the stack to 1 in its copy of the container. Install this version on the client.

## 0.2.2
- Fix: an item holding stacked empty shulkers in `minecraft:container` (a backpack, a block picked with its data) was deleted whole when it was loaded from inside another container item, at any `stackSize`.
- Fix: with a `stackSize` smaller than saved stacks, those stacks were still deleted or trimmed inside container items (backpacks), donkey/llama/allay inventories, shelves, and when a hopper picked up a dropped stack. Empty shulker stacks are now never trimmed.
- The `/lumenstackableshulkers set` warning no longer says bigger stacks may be lost.

## 0.2.1
- Fix: ender chests trimmed empty-shulker stacks to the configured size when loading (vanilla `setItem` limit), deleting shulkers whenever the size was smaller than the saved stacks. Saved counts are now kept. Chests and player inventories were already safe.
- Fix: `snap` overflowed for `Integer.MIN_VALUE` (gave 64); unparsable configs are ignored without rewriting them.
- If the old `stackableshulkers` jar is also installed, log an ERROR and disable this mod (no mixins, commands or network) instead of applying a duplicate override.
- WARN at startup when `stackSize` is below 64 (existing bigger stacks are not trimmed).
- Tests: config edge cases, old-mod detection, multi-restart migration test (chest, ender chest, player inventory at 64/16/1), coexistence test, modless-client decode check.

## 0.2.0
- Renamed from StackableShulkers: mod id `lumenstackableshulkers`, jar `lumenstackableshulkers-0.2.0+26.3.jar`, command `/lumenstackableshulkers` (the old `/stackableshulkers` still works), config `config/lumenstackableshulkers.json`.
- The old `config/stackableshulkers.json` is copied once on first start (the old file is left in place).
- Network channel is now `lumenstackableshulkers:size_v2`, so clients and servers on 0.1.x stay inactive. Update both sides.
- No saved data changes: the mod adds no items or data components, only changes the max stack size, so shulkers already in worlds and chests are untouched.

## 0.1.1
- Network channel ids now end in `_v2`. Clients on an older jar no longer share a channel with the server, so the mod stays inactive for them instead of causing a decode error. Client and server must both be 0.1.1.

## 0.1.0+26.3
- First release: empty shulker boxes stack to 1, 16 (default) or 64. `/stackableshulkers get|set`, server config synced to clients.
