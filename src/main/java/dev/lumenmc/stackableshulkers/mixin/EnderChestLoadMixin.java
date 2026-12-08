package dev.lumenmc.stackableshulkers.mixin;

import dev.lumenmc.stackableshulkers.Stacking;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Vanilla loads the ender chest through SimpleContainer.setItem, which trims every stack to its max size
 * (chests and player inventories do not). With a stack size smaller than what is saved, that silently deletes shulkers.
 * Empty shulker stacks are put back to their saved count after the trim. Applies to loading only.
 */
@Mixin(PlayerEnderChestContainer.class)
public abstract class EnderChestLoadMixin {
    @Redirect(method = "fromSlots", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/PlayerEnderChestContainer;setItem(ILnet/minecraft/world/item/ItemStack;)V"))
    private void lumenstackableshulkers$keepSavedCount(PlayerEnderChestContainer self, int slot, ItemStack stack) {
        int saved = stack.getCount();
        boolean keep = Stacking.isShulker(stack) && !Stacking.hasContents(stack);
        self.setItem(slot, stack);
        if (keep && stack.getCount() < saved) stack.setCount(saved);
    }
}
