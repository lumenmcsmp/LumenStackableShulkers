package dev.lumenmc.stackableshulkers.mixin.client;

import dev.lumenmc.stackableshulkers.client.CountOverlay;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsExtractorMixin {
    @Inject(method = "itemCount", at = @At("HEAD"))
    private void lumenstackableshulkers$seen(Font font, ItemStack stack, int x, int y, String text, CallbackInfo ci) {
        if (stack.getCount() != 1 || text != null) CountOverlay.countDrawn();
    }
}
