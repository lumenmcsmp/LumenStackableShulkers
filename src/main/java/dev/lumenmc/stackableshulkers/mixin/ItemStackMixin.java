package dev.lumenmc.stackableshulkers.mixin;

import dev.lumenmc.stackableshulkers.Stacking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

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

    /**
     * Containers call limitSize on whatever they are handed and the excess is simply deleted (ender chest and donkey load,
     * a hopper picking up a dropped stack, shelves...). Empty shulker stacks saved under a bigger stackSize are never trimmed.
     * A container with its own smaller limit still trims as in vanilla.
     */
    @Inject(method = "limitSize", at = @At("HEAD"), cancellable = true)
    private void lumenstackableshulkers$neverDeleteShulkers(int max, CallbackInfo ci) {
        ItemStack self = (ItemStack) (Object) this;
        if (!self.isEmpty() && Stacking.isEmptyShulker(self) && max >= self.getMaxStackSize()) ci.cancel();
    }
}
