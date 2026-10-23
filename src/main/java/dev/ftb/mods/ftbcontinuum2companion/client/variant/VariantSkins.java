package dev.ftb.mods.ftbcontinuum2companion.client.variant;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import dev.ftb.mods.ftbcontinuum2companion.variant.MultidimensionalVariant;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;

final class VariantSkins {
    private VariantSkins() {}

    static PlayerSkin skinFor(MultidimensionalVariant variant) {
        UUID owner = variant.ownerId().orElse(variant.getUUID());
        Minecraft minecraft = Minecraft.getInstance();
        if (!variant.skinValue().isEmpty()) {
            GameProfile profile = new GameProfile(owner, variant.ownerName());
            String signature = variant.skinSignature().isEmpty() ? null : variant.skinSignature();
            profile.getProperties().put("textures", new Property("textures", variant.skinValue(), signature));
            return minecraft.getSkinManager().getInsecureSkin(profile);
        }
        ClientPacketListener connection = minecraft.getConnection();
        PlayerInfo info = connection == null ? null : connection.getPlayerInfo(owner);
        return info != null ? info.getSkin() : DefaultPlayerSkin.get(owner);
    }
}
