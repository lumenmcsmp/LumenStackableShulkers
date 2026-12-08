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
    }
}
