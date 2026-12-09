package dev.lumenmc.stackableshulkers;

import dev.lumenmc.stackableshulkers.client.CountOverlay;
import org.junit.jupiter.api.Test;
import org.spongepowered.asm.mixin.MixinEnvironment;

import static org.junit.jupiter.api.Assertions.*;

/** Loads the patched classes: every mixin (client ones included) has to apply, or this fails. */
class MixinApplyTest {
    @Test
    void mixinsApply() throws ClassNotFoundException {
        assertEquals(MixinEnvironment.Side.CLIENT, MixinEnvironment.getCurrentEnvironment().getSide());
        ClassLoader loader = getClass().getClassLoader();
        for (String[] t : new String[][] {
                {"net.minecraft.client.gui.GuiGraphicsExtractor", "lumenstackableshulkers$seen"},
                {"net.minecraft.client.gui.screens.inventory.AbstractContainerScreen", "lumenstackableshulkers$fill"},
                {"net.minecraft.world.item.ItemStack", "lumenstackableshulkers$neverDeleteShulkers"},
                {"net.minecraft.world.item.ItemStackTemplate", "lumenstackableshulkers$keepSavedCount"}}) {
            Class<?> type = Class.forName(t[0], false, loader);
            assertTrue(java.util.Arrays.stream(type.getDeclaredMethods()).anyMatch(m -> m.getName().contains(t[1])), t[0] + " lacks " + t[1]);
        }
    }

    @Test
    void overlayOnlyWhenNobodyDrewTheNumber() {
        CountOverlay.startSlot();
        assertTrue(CountOverlay.missing(true, 5));
        assertFalse(CountOverlay.missing(true, 1));
        assertFalse(CountOverlay.missing(false, 5));
        CountOverlay.countDrawn();
        assertFalse(CountOverlay.missing(true, 5));
    }
}
