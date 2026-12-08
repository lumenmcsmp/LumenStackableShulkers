package dev.lumenmc.stackableshulkers;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;

/** The one rule: an empty shulker box stack holds {@link Config#stackSize()} items, everything else is vanilla. */
public final class Stacking {
    private Stacking() {
    }

    /** Max stack size for a stack (or stored template) whose vanilla max is {@code vanillaMax}. */
    public static int maxFor(ItemInstance stack, int vanillaMax) {
        if (vanillaMax != 1 || !isEmptyShulker(stack)) return vanillaMax;
        int size = Config.stackSize();
        return size <= 1 ? vanillaMax : size;
    }

    public static boolean isShulker(ItemInstance stack) {
        return stack.typeHolder().value() instanceof BlockItem b && b.getBlock() instanceof ShulkerBoxBlock;
    }

    public static boolean isEmptyShulker(ItemInstance stack) {
        return isShulker(stack) && !hasContents(stack);
    }

    public static boolean hasContents(ItemInstance stack) {
        ItemContainerContents c = stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        return c.nonEmptyItems().iterator().hasNext();
    }
}
