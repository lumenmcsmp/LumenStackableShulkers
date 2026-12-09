package dev.lumenmc.stackableshulkers.gametest;

import dev.lumenmc.stackableshulkers.Config;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;

import java.util.List;

/** Headless server test (./gradlew runServerTest): max stack sizes, merging and container limits. Exits 0/1. */
public class ServerTest implements ModInitializer {
    private int ticks;
    private boolean failed;

    @Override
    public void onInitialize() {
        if (!Boolean.getBoolean("lumenstackableshulkers.servertest")) return;
        ServerTickEvents.END_SERVER_TICK.register(this::tick);
    }

    private void check(boolean ok, String what) {
        System.out.println("[ServerTest] " + (ok ? "PASS " : "FAIL ") + what);
        if (!ok) failed = true;
    }

    private void tick(MinecraftServer server) {
        if (++ticks < 40) return;
        try {
            run(server);
        } catch (Throwable t) {
            t.printStackTrace();
            failed = true;
        }
        System.out.println("[ServerTest] " + (failed ? "FAILED" : "ALL OK"));
        server.halt(false);
        Runtime.getRuntime().halt(failed ? 1 : 0);
    }

    private void run(MinecraftServer server) {
        ItemStack empty = new ItemStack(Items.SHULKER_BOX);
        ItemStack colored = new ItemStack(Items.DYED_SHULKER_BOX.asList().get(0));
        ItemStack filled = new ItemStack(Items.SHULKER_BOX);
        filled.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIRT, 5))));
        ItemStack explicitEmpty = new ItemStack(Items.SHULKER_BOX);
        explicitEmpty.set(DataComponents.CONTAINER, ItemContainerContents.EMPTY);

        Config.setLocal(16);
        check(empty.getMaxStackSize() == 16, "empty shulker stacks to 16");
        check(colored.getMaxStackSize() == 16, "colored empty shulker stacks to 16");
        check(explicitEmpty.getMaxStackSize() == 16, "shulker with explicit empty container stacks to 16");
        check(filled.getMaxStackSize() == 1, "filled shulker stays 1");
        check(new ItemStack(Items.DIRT).getMaxStackSize() == 64, "dirt untouched");
        check(new ItemStack(Items.DIAMOND_SWORD).getMaxStackSize() == 1, "sword untouched");
        check(new ItemStack(Items.ENDER_PEARL).getMaxStackSize() == 16, "ender pearl untouched");

        Config.setLocal(64);
        check(empty.getMaxStackSize() == 64, "x64 preset");
        Config.setLocal(1);
        check(empty.getMaxStackSize() == 1, "x1 = vanilla");
        // A client WITHOUT the mod computes max 1 but must still decode an over-stacked slot packet (no disconnect).
        Config.setLocal(64);
        var buf = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), server.registryAccess());
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, new ItemStack(Items.SHULKER_BOX, 64));
        Config.setLocal(1); // stand-in for the modless client's view
        ItemStack decoded = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
        check(decoded.getCount() == 64 && decoded.getMaxStackSize() == 1, "modless client decodes a 64 shulker stack without error (count " + decoded.getCount() + ")");
        Config.setLocal(16);

        // Container insertion honours the limit (a 20-stack is not a legal stack at x16, so add 12 + 8).
        SimpleContainer c = new SimpleContainer(2);
        ItemStack l1 = c.addItem(new ItemStack(Items.SHULKER_BOX, 12));
        ItemStack l2 = c.addItem(new ItemStack(Items.SHULKER_BOX, 8));
        check(c.getItem(0).getCount() == 16 && c.getItem(1).getCount() == 4 && l1.isEmpty() && l2.isEmpty(),
                "container merges 12 + 8 into 16 + 4 (got " + c.getItem(0).getCount() + " + " + c.getItem(1).getCount() + ")");
        check(!ItemStack.OPTIONAL_CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, new ItemStack(Items.SHULKER_BOX, 16)).isError(),
                "16 stack passes the stack codec");

        // Empty shulkers with and without an explicit empty container: do they merge?
        boolean merge = ItemStack.isSameItemSameComponents(empty, explicitEmpty);
        System.out.println("[ServerTest] INFO absent vs explicit-empty container components merge: " + merge);

        // Item entities merge up to the limit.
        ServerLevel level = server.overworld();
        ItemEntity a = new ItemEntity(level, 0.5, 100, 0.5, new ItemStack(Items.SHULKER_BOX, 10));
        ItemEntity b = new ItemEntity(level, 0.5, 100, 0.5, new ItemStack(Items.SHULKER_BOX, 10));
        level.addFreshEntity(a);
        level.addFreshEntity(b);
        a.tick();
        b.tick();
        int total = (a.isRemoved() ? 0 : a.getItem().getCount()) + (b.isRemoved() ? 0 : b.getItem().getCount());
        check(total == 20, "item entities keep all 20 shulkers (" + total + ")");
        boolean all = true;
        for (var item : Items.DYED_SHULKER_BOX.asList()) all &= new ItemStack(item).getMaxStackSize() == 16;
        check(Items.DYED_SHULKER_BOX.asList().size() == 16 && all, "all 16 dyed shulker boxes stack to 16");

        overStacksSurvive(server);
        containerContentsSurvive(server);
        oneAtATime(server);
        chestViewKeepsTheNumber();
    }

    /** The client's side of an open chest is a ChestMenu over a SimpleContainer, filled with what the server sends. */
    private void chestViewKeepsTheNumber() {
        for (int known : new int[] {16, 1}) { // 1 = the client was not told the server's size
            Config.setLocal(known);
            var inventory = new net.minecraft.world.entity.player.Inventory(null, new net.minecraft.world.entity.EntityEquipment());
            var menu = net.minecraft.world.inventory.ChestMenu.threeRows(1, inventory);
            menu.getSlot(0).set(boxes(16));
            check(menu.getSlot(0).getItem().getCount() == 16, "chest slot on a client knowing size " + known + " shows 16 (" + menu.getSlot(0).getItem().getCount() + ")");
        }
        Config.setLocal(16);
    }

    private static ItemStack boxes(int n) {
        return new ItemStack(Items.SHULKER_BOX, n);
    }

    /** Stacks saved under a bigger stackSize must never be trimmed, whatever container receives them whole. */
    private void overStacksSurvive(MinecraftServer server) {
        ServerLevel level = server.overworld();
        Config.setLocal(16);

        SimpleContainer simple = new SimpleContainer(1); // donkey/llama chests load with this setItem
        simple.setItem(0, boxes(64));
        check(simple.getItem(0).getCount() == 64, "SimpleContainer keeps an over-stack of 64 (" + simple.getItem(0).getCount() + ")");

        SimpleContainer allay = new SimpleContainer(1);
        ItemStack left = allay.addItem(boxes(64));
        check(allay.getItem(0).getCount() + left.getCount() == 64, "addItem loses nothing (" + allay.getItem(0).getCount() + " + " + left.getCount() + ")");

        net.minecraft.core.BlockPos pos = new net.minecraft.core.BlockPos(8, 100, 8);
        level.getChunk(pos);
        level.setBlock(pos, net.minecraft.world.level.block.Blocks.HOPPER.defaultBlockState(), 3);
        var hopper = (net.minecraft.world.level.block.entity.HopperBlockEntity) level.getBlockEntity(pos);
        ItemEntity drop = new ItemEntity(level, 8.5, 101, 8.5, boxes(64));
        net.minecraft.world.level.block.entity.HopperBlockEntity.addItem(hopper, drop);
        int inside = hopper.getItem(0).getCount() + (drop.isRemoved() ? 0 : drop.getItem().getCount());
        check(inside == 64, "hopper picking up a dropped over-stack loses nothing (" + inside + ")");
        hopper.clearContent();

        level.setBlock(pos, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState(), 3);
        var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity) level.getBlockEntity(pos);
        chest.setItem(0, boxes(64));
        check(chest.getItem(0).getCount() == 64, "block container setItem keeps 64 (" + chest.getItem(0).getCount() + ")");
        chest.clearContent();

        ItemStack dirt = new ItemStack(Items.DIRT, 90);
        simple.setItem(0, dirt);
        check(dirt.getCount() == 64, "other items are still trimmed by vanilla");
    }

    /** minecraft:container (backpacks, picked-up block entities) with stacked empty shulkers, through the save codec. */
    private void containerContentsSurvive(MinecraftServer server) {
        var ops = server.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
        for (int[] c : new int[][] {{16, 16}, {64, 64}, {16, 64}, {1, 16}}) { // {stackSize, saved count}
            Config.setLocal(c[0]);
            ItemStack backpack = new ItemStack(Items.CHEST);
            backpack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(boxes(c[1]))));
            var tag = ItemStack.CODEC.encodeStart(ops, backpack).getOrThrow();
            ItemStack loaded = ItemStack.CODEC.parse(ops, tag).getOrThrow();
            var out = net.minecraft.core.NonNullList.withSize(27, ItemStack.EMPTY);
            loaded.get(DataComponents.CONTAINER).copyInto(out);
            check(out.get(0).getCount() == c[1], "size " + c[0] + ": container keeps " + c[1] + " shulkers after reload (" + out.get(0).getCount() + ")");

            // the backpack itself stored inside another container item
            var outer = ItemContainerContents.fromItems(List.of(loaded));
            var out2 = net.minecraft.core.NonNullList.withSize(27, ItemStack.EMPTY);
            outer.copyInto(out2);
            check(!out2.get(0).isEmpty(), "size " + c[0] + ": container item holding " + c[1] + " shulkers survives inside another container");
        }
        Config.setLocal(16);
        ItemStack filled = boxes(2);
        filled.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIRT))));
        var bad = net.minecraft.core.NonNullList.withSize(27, ItemStack.EMPTY);
        ItemContainerContents.fromItems(List.of(filled)).copyInto(bad);
        check(bad.get(0).isEmpty(), "filled shulkers stacked by hand are still rejected like vanilla");
    }

    /** Dispenser placing and cauldron washing take exactly one from a stack. */
    private void oneAtATime(MinecraftServer server) {
        ServerLevel level = server.overworld();
        Config.setLocal(64);
        net.minecraft.core.BlockPos pos = new net.minecraft.core.BlockPos(8, 110, 8);
        level.getChunk(pos);
        var state = net.minecraft.world.level.block.Blocks.DISPENSER.defaultBlockState()
                .setValue(net.minecraft.world.level.block.DispenserBlock.FACING, net.minecraft.core.Direction.EAST);
        level.setBlock(pos, state, 3);
        var be = (net.minecraft.world.level.block.entity.DispenserBlockEntity) level.getBlockEntity(pos);
        ItemStack stack = boxes(64);
        ItemStack after = new net.minecraft.core.dispenser.ShulkerBoxDispenseBehavior()
                .dispense(new net.minecraft.core.dispenser.BlockSource(level, pos, state, be), stack);
        boolean placed = level.getBlockState(pos.east()).getBlock() instanceof net.minecraft.world.level.block.ShulkerBoxBlock;
        check(placed && after.getCount() == 63, "dispenser places one shulker and keeps 63 (" + after.getCount() + ")");
        level.setBlock(pos.east(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
        Config.setLocal(16);
    }
}
