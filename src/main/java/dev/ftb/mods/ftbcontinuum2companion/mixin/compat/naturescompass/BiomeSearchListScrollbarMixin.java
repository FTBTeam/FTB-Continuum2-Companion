package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.naturescompass;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ObjectSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(targets = "com.chaosthedude.naturescompass.gui.BiomeSearchList")
public abstract class BiomeSearchListScrollbarMixin<E extends ObjectSelectionList.Entry<E>>
        extends ObjectSelectionList<E> {
    @Unique
    private static final int CONTINUUM2$SCROLLBAR_WIDTH = 6;

    protected BiomeSearchListScrollbarMixin(Minecraft minecraft, int width, int height, int y, int itemHeight) {
        super(minecraft, width, height, y, itemHeight);
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        if (super.isMouseOver(mouseX, mouseY)) {
            return true;
        }
        int left = getScrollbarPosition();
        return mouseX >= left
                && mouseX < left + CONTINUUM2$SCROLLBAR_WIDTH
                && mouseY >= getY()
                && mouseY <= getBottom();
    }
}
