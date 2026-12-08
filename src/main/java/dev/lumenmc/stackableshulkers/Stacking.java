package dev.lumenmc.stackableshulkers;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;

/** The one rule: an empty shulker box stack holds {@link Config#stackSize()} items, everything else is vanilla. */
public final class Stacking {
    private Stacking() {
    }

    /** Max stack size for a stack whose vanilla max is {@code vanillaMax}. */
    public static int maxFor(ItemStack stack, int vanillaMax) {
        if (vanillaMax != 1 || stack.isEmpty() || !isShulker(stack)) return vanillaMax;
        int size = Config.stackSize();
        if (size <= 1) return vanillaMax;
        return hasContents(stack) ? vanillaMax : size;
    }

    public static boolean isShulker(ItemStack stack) {
        return stack.getItem() instanceof BlockItem b && b.getBlock() instanceof ShulkerBoxBlock;
    }

    public static boolean hasContents(ItemStack stack) {
        ItemContainerContents c = stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        return c.nonEmptyItems().iterator().hasNext();
    }
}
