package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.cyberspace;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import cyberspace.CyberspaceVisitorLocationData;
import dev.ftb.mods.ftbcontinuum2companion.compat.cyberspace.TeamSpaceStore;
import dev.ftb.mods.ftbcontinuum2companion.compat.cyberspace.TeamSpaces;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.level.saveddata.SavedData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = CyberspaceVisitorLocationData.class, remap = false)
public abstract class CyberspaceVisitorLocationTeamMixin extends SavedData implements TeamSpaceStore {
    @Shadow
    @Final
    private Map<CyberspaceVisitorLocationData.VisitKey, CyberspaceVisitorLocationData.SavedPosition> positions;

    @ModifyVariable(
            method = "savePosition(Lnet/minecraft/server/level/ServerPlayer;Ljava/util/UUID;)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0)
    private UUID continuum2$teamKeyForPlayer(UUID owner) {
        return TeamSpaces.key(owner);
    }

    @ModifyVariable(
            method = {"savePosition(Ljava/util/UUID;Ljava/util/UUID;DDDFF)V", "getPosition", "removePosition"},
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 1,
            require = 3)
    private UUID continuum2$teamKey(UUID owner) {
        return TeamSpaces.key(owner);
    }

    @WrapOperation(
            method = {
                "savePosition(Lnet/minecraft/server/level/ServerPlayer;Ljava/util/UUID;)V",
                "savePosition(Ljava/util/UUID;Ljava/util/UUID;DDDFF)V"
            },
            at = @At(value = "INVOKE", target = "Ljava/util/UUID;equals(Ljava/lang/Object;)Z"),
            require = 2)
    private boolean continuum2$teammatesAreNotVisitors(UUID self, Object other, Operation<Boolean> original) {
        return original.call(self, other) || TeamSpaces.sameSpace(self, other);
    }

    @Override
    public void continuum2$move(UUID from, UUID to) {
        Map<CyberspaceVisitorLocationData.VisitKey, CyberspaceVisitorLocationData.SavedPosition> moved =
                new HashMap<>();
        boolean changed = false;
        Iterator<Map.Entry<CyberspaceVisitorLocationData.VisitKey, CyberspaceVisitorLocationData.SavedPosition>>
                entries = positions.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<CyberspaceVisitorLocationData.VisitKey, CyberspaceVisitorLocationData.SavedPosition> entry =
                    entries.next();
            UUID owner = entry.getKey().ownerUUID();
            UUID visitor = entry.getKey().visitorUUID();
            if (owner.equals(to)) {
                entries.remove();
                changed = true;
            } else if (owner.equals(from)) {
                entries.remove();
                changed = true;
                if (!visitor.equals(to)) {
                    moved.put(new CyberspaceVisitorLocationData.VisitKey(visitor, to), entry.getValue());
                }
            }
        }
        positions.putAll(moved);
        if (changed) {
            setDirty();
        }
    }

    @Override
    public void continuum2$reset(UUID owner) {
        boolean changed = false;
        Iterator<CyberspaceVisitorLocationData.VisitKey> keys =
                positions.keySet().iterator();
        while (keys.hasNext()) {
            if (keys.next().ownerUUID().equals(owner)) {
                keys.remove();
                changed = true;
            }
        }
        if (changed) {
            setDirty();
        }
    }
}
