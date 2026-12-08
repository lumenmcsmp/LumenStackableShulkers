package dev.lumenmc.stackableshulkers.mixin;

import dev.lumenmc.stackableshulkers.Stacking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/**
 * ItemStack inherits getMaxStackSize() from ItemInstance, so this adds an override on the class itself.
 * Both sides run it, which keeps slots, shift-click, hoppers and item merging in agreement.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin implements ItemInstance {
    @Override
    public int getMaxStackSize() {
        return Stacking.maxFor((ItemStack) (Object) this, this.getOrDefault(DataComponents.MAX_STACK_SIZE, 1));
    }
}
