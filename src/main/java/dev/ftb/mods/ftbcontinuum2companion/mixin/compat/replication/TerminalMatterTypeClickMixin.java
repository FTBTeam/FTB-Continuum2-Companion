package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.replication;

import com.buuz135.replication.ReplicationRegistry;
import com.buuz135.replication.client.gui.MatterOpediaTaskWidget;
import com.buuz135.replication.client.gui.ReplicationTerminalScreen;
import com.buuz135.replication.client.gui.addons.TerminalMatterValueDisplay;
import com.buuz135.replication.container.ReplicationTerminalContainer;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ReplicationTerminalScreen.class, remap = false)
public abstract class TerminalMatterTypeClickMixin extends AbstractContainerScreen<ReplicationTerminalContainer> {
    @Shadow
    private List<TerminalMatterValueDisplay> terminalMatterValueDisplays;

    @Shadow
    public abstract boolean shouldBaseGUIRender();

    @Shadow
    public abstract void enableMatteropedia(MatterOpediaTaskWidget widget);

    private TerminalMatterTypeClickMixin(ReplicationTerminalContainer menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void continuum2$clickWrappedMatterType(
            double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        if (!shouldBaseGUIRender() || terminalMatterValueDisplays == null) {
            return;
        }
        for (int index = 8; index < terminalMatterValueDisplays.size(); index++) {
            int left = leftPos + getXSize() + 20 * (index / 8);
            int top = topPos + (index % 8) * 20 + 26;
            if (mouseX >= left && mouseX <= left + 20 && mouseY > top && mouseY < top + 20) {
                SoundEvent sound = (SoundEvent) ReplicationRegistry.Sounds.TERMINAL_BUTTON.get();
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, 1.0F));
                enableMatteropedia(new MatterOpediaTaskWidget(
                        leftPos,
                        topPos,
                        imageWidth,
                        imageHeight,
                        Component.translatable("replication.crafting_tasks"),
                        (ReplicationTerminalScreen) (Object) this,
                        terminalMatterValueDisplays.get(index).type().getName()));
                cir.setReturnValue(true);
                return;
            }
        }
    }
}
