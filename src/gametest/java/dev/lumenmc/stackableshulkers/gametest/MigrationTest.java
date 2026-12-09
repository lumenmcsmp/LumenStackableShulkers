package dev.lumenmc.stackableshulkers.gametest;

import com.mojang.authlib.GameProfile;
import dev.lumenmc.stackableshulkers.Config;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.PlayerDataStorage;
import net.minecraft.world.level.storage.TagValueInput;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/**
 * Migration / persistence test, run in phases against ONE world (./gradlew runMigrationTest):
 * write (legacy config {64}, new config absent) -> read64 -> read16 -> read1 -> final(64).
 * Every phase checks that stacks of 64, 16 and 37 empty shulkers survive in a chest, an ender chest and a player inventory,
 * then saves again, so the next phase reads data written under a different config. Exits 0/1.
 */
public class MigrationTest implements ModInitializer {
    private static final BlockPos CHEST = new BlockPos(3, 100, 3);
    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-00000000a113");
    private static final GameProfile PROFILE = new GameProfile(ID, "MigTester");
    private static final int[] COUNTS = {64, 16, 37};

    private final String phase = System.getProperty("lumenstackableshulkers.phase");
    private int ticks;
    private boolean failed;

    @Override
    public void onInitialize() {
        if (phase == null) return;
        ServerTickEvents.END_SERVER_TICK.register(this::tick);
    }

    private void check(boolean ok, String what) {
        System.out.println("[MigrationTest] " + phase + " " + (ok ? "PASS " : "FAIL ") + what);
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
        System.out.println("[MigrationTest] " + phase + (failed ? " FAILED" : " ALL OK"));
        Runtime.getRuntime().halt(failed ? 1 : 0);
    }

    private static ItemStack shulker(int slot, int count) {
        return new ItemStack(slot == 1 ? Items.DYED_SHULKER_BOX.asList().get(3) : Items.SHULKER_BOX, count);
    }

    private void fill(Container c) {
        for (int i = 0; i < COUNTS.length; i++) c.setItem(i, shulker(i, COUNTS[i]));
    }

    private void verify(Container c, String where) {
        for (int i = 0; i < COUNTS.length; i++) {
            ItemStack s = c.getItem(i);
            check(s.getCount() == COUNTS[i] && s.getItem() == shulker(i, 1).getItem(),
                    where + " slot " + i + " keeps " + COUNTS[i] + " shulkers (found " + s.getCount() + " x " + s.getItem() + ", max " + s.getMaxStackSize() + ")");
        }
    }

    private static PlayerDataStorage playerIo(MinecraftServer server) throws Exception {
        Field f = net.minecraft.server.players.PlayerList.class.getDeclaredField("playerIo");
        f.setAccessible(true);
        return (PlayerDataStorage) f.get(server.getPlayerList());
    }

    private void run(MinecraftServer server) throws Exception {
        if (phase.equals("conflict")) {
            // A stand-in jar with mod id "stackableshulkers" is in mods/: this mod must switch itself off without crashing.
            check(FabricLoader.getInstance().isModLoaded("stackableshulkers"), "old mod id is loaded");
            check(dev.lumenmc.stackableshulkers.Conflict.oldPresent(), "Conflict detects the old mod");
            check(new ItemStack(Items.SHULKER_BOX, 1).getMaxStackSize() == 1, "our mixin is NOT applied (shulker max stays 1)");
            // Without the mixins (a client without the mod): a chest slot cuts the stack to 1, so no number is drawn.
            var vanilla = new net.minecraft.world.SimpleContainer(1);
            vanilla.setItem(0, new ItemStack(Items.SHULKER_BOX, 16));
            check(vanilla.getItem(0).getCount() == 1, "vanilla container view cuts 16 shulkers to 1 (" + vanilla.getItem(0).getCount() + ")");
            check(!Files.exists(FabricLoader.getInstance().getConfigDir().resolve("lumenstackableshulkers.json")), "no new config written while disabled");
            return;
        }
        int expected = switch (phase) {
            case "read16" -> 16;
            case "read1" -> 1;
            default -> 64;
        };
        check(Config.localSize() == expected, "config size is " + expected + " (got " + Config.localSize() + ")");
        Path cfg = FabricLoader.getInstance().getConfigDir();
        ServerLevel level = server.overworld();
        level.getChunk(CHEST);
        PlayerDataStorage io = playerIo(server);
        ServerPlayer player = new ServerPlayer(server, level, PROFILE, ClientInformation.createDefault());

        if (phase.equals("write")) {
            Path old = cfg.resolve("stackableshulkers.json");
            Path now = cfg.resolve("lumenstackableshulkers.json");
            check(Files.exists(old) && Files.readString(old).contains("64"), "legacy stackableshulkers.json is still there");
            check(Files.exists(now) && Files.readString(now).contains("64"), "lumenstackableshulkers.json was created from it with 64: " + Files.readString(now).replace("\n", " "));
            level.setBlock(CHEST, Blocks.CHEST.defaultBlockState(), 3);
            fill((ChestBlockEntity) level.getBlockEntity(CHEST));
            for (int i = 0; i < COUNTS.length; i++) player.getInventory().setItem(i, shulker(i, COUNTS[i]));
            fill(player.getEnderChestInventory());
            check(player.getInventory().getItem(0).getCount() == 64, "in-memory player inventory holds 64");
        } else {
            ChestBlockEntity chest = (ChestBlockEntity) level.getBlockEntity(CHEST);
            check(chest != null, "chest block entity loaded from the saved world");
            verify(chest, "chest");
            var tag = io.load(new NameAndId(PROFILE));
            check(tag.isPresent(), "player data file loads");
            player.load(TagValueInput.create(ProblemReporter.DISCARDING, server.registryAccess(), tag.orElseThrow()));
            for (int i = 0; i < COUNTS.length; i++) {
                ItemStack s = player.getInventory().getItem(i);
                check(s.getCount() == COUNTS[i], "player inventory slot " + i + " keeps " + COUNTS[i] + " (found " + s.getCount() + ", max " + s.getMaxStackSize() + ")");
            }
            verify(player.getEnderChestInventory(), "ender chest");
        }
        io.save(player);
        server.saveEverything(false, true, true);
    }
}
