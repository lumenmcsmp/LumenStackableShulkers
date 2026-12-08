# Changelog

## 0.2.0
- Renamed from StackableShulkers: mod id `lumenstackableshulkers`, jar `lumenstackableshulkers-0.2.0+26.3.jar`, command `/lumenstackableshulkers` (the old `/stackableshulkers` still works), config `config/lumenstackableshulkers.json`.
- The old `config/stackableshulkers.json` is copied once on first start (the old file is left in place).
- Network channel is now `lumenstackableshulkers:size_v2`, so clients and servers on 0.1.x stay inactive. Update both sides.
- No saved data changes: the mod adds no items or data components, only changes the max stack size, so shulkers already in worlds and chests are untouched.

## 0.1.1
- Network channel ids now end in `_v2`. Clients on an older jar no longer share a channel with the server, so the mod stays inactive for them instead of causing a decode error. Client and server must both be 0.1.1.

## 0.1.0+26.3
- First release: empty shulker boxes stack to 1, 16 (default) or 64. `/stackableshulkers get|set`, server config synced to clients.
