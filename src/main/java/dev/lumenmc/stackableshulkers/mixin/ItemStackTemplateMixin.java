package dev.lumenmc.stackableshulkers.mixin;

import dev.lumenmc.stackableshulkers.Stacking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.mojang.serialization.DataResult;

/**
 * Stored contents (minecraft:container: backpacks, picked-up block entities) are ItemStackTemplates, and vanilla turns a
 * template that fails validation into ItemStack.EMPTY, deleting it.
 */
@Mixin(ItemStackTemplate.class)
public abstract class ItemStackTemplateMixin implements ItemInstance {
    @Shadow
    public abstract int count();

    /** Used to validate the contents of a container item; without this a shulker counts as max 1 and the whole item is dropped. */
    @Override
    public int getMaxStackSize() {
        int vanilla = this.getOrDefault(DataComponents.MAX_STACK_SIZE, 1);
        return Stacking.isEmptyShulker(this) ? Math.max(Stacking.maxFor(this, vanilla), this.count()) : vanilla;
    }

    /** A stored stack bigger than the current stackSize is kept as saved instead of becoming empty. */
    @Redirect(method = "validate", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;validateStrict(Lnet/minecraft/world/item/ItemStack;)Lcom/mojang/serialization/DataResult;"))
    private DataResult<ItemStack> lumenstackableshulkers$keepSavedCount(ItemStack result) {
        if (!result.isEmpty() && Stacking.isEmptyShulker(result) && result.getCount() > result.getMaxStackSize()) {
            return ItemStack.validateStrict(result.copyWithCount(1)).map(one -> result);
        }
        return ItemStack.validateStrict(result);
    }
}
