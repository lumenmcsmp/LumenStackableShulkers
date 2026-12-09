package dev.lumenmc.stackableshulkers.mixin.client;

import dev.lumenmc.stackableshulkers.Stacking;
import dev.lumenmc.stackableshulkers.client.CountOverlay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** If another mod removes the number of a stacked empty shulker in a slot, draw it. Vanilla's own number is never doubled. */
@Mixin(AbstractContainerScreen.class)
public abstract class ContainerScreenMixin {
    @Inject(method = "extractSlot", at = @At("HEAD"))
    private void lumenstackableshulkers$start(GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
        CountOverlay.startSlot();
    }

    @Inject(method = "extractSlot", at = @At("TAIL"))
    private void lumenstackableshulkers$fill(GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
        ItemStack stack = slot.getItem();
        if (stack.isEmpty() || !CountOverlay.missing(Stacking.isEmptyShulker(stack), stack.getCount())) return;
        Font font = Minecraft.getInstance().font;
        String count = String.valueOf(stack.getCount());
        graphics.text(font, count, slot.x + 17 - font.width(count), slot.y + 9, -1, true);
    }
}
