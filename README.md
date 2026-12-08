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

**Warning:** lowering the size (or removing the mod) can lose stacks that are already bigger than the new limit, because Minecraft refuses to load them. Empty the extras first.

## Installation
Required on **both client and server** (the client takes the value from the server when it joins). Needs Fabric Loader 0.19.3+ and Fabric API. Remove Carpet's `stackableShulkerBoxes` rule when you install this.

## Building
`./gradlew build` (jar in `build/libs/`), `./gradlew runServerTest` for the headless server test.

MIT licensed. Report issues at https://github.com/lumenmcsmp/LumenStackableShulkers/issues
