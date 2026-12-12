package dev.ftb.mods.ftbcontinuum2companion.mixin;

import java.util.List;
import java.util.Map;
import java.util.Set;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class ContinuumMixinPlugin implements IMixinConfigPlugin {
    private static final String COMPAT_PACKAGE = "dev.ftb.mods.ftbcontinuum2companion.mixin.compat.";

    private static final Map<String, String> COMPAT_MODS = Map.ofEntries(
            Map.entry("advancedperipherals", "advancedperipherals"),
            Map.entry("advancedrocketry", "adv_rocketry"),
            Map.entry("ae2", "ae2"),
            Map.entry("alexscaves", "alexscaves"),
            Map.entry("bucketlib", "bucketlib"),
            Map.entry("champions", "champions"),
            Map.entry("cookingforblockheads", "cookingforblockheads"),
            Map.entry("create", "create"),
            Map.entry("createtiers", "createtiers"),
            Map.entry("cyberspace", "cyberspace"),
            Map.entry("draconicevolution", "draconicevolution"),
            Map.entry("dwm", "dwm"),
            Map.entry("dysoncubeproject", "dysoncubeproject"),
            Map.entry("enderio", "enderio"),
            Map.entry("excessiveutilities", "excessive_utilities"),
            Map.entry("farmersdelight", "farmersdelight"),
            Map.entry("findme", "findme"),
            Map.entry("fluxnetworks", "fluxnetworks"),
            Map.entry("fossilslegacy", "fossilslegacy"),
            Map.entry("guideme", "guideme"),
            Map.entry("hephaestus", "hephaestus"),
            Map.entry("hephaestustools", "hephaestus_tools"),
            Map.entry("hostilenetworks", "hostilenetworks"),
            Map.entry("immersiveengineering", "immersiveengineering"),
            Map.entry("integrateddynamics", "integrateddynamics"),
            Map.entry("integratedterminals", "integratedterminals"),
            Map.entry("iris", "iris"),
            Map.entry("irregularimplements", "irregular_implements"),
            Map.entry("jade", "jade"),
            Map.entry("jei", "jei"),
            Map.entry("justdirethings", "justdirethings"),
            Map.entry("mbtool", "mbtool"),
            Map.entry("mekanism", "mekanism"),
            Map.entry("modernindustrialization", "modern_industrialization"),
            Map.entry("modularrouters", "modularrouters"),
            Map.entry("mozaik", "mozaik"),
            Map.entry("naturescompass", "naturescompass"),
            Map.entry("nautec", "nautec"),
            Map.entry("neiaddon", "neiaddon"),
            Map.entry("neosync", "neosync"),
            Map.entry("nuclearcraft", "nuclearcraft"),
            Map.entry("oritech", "oritech"),
            Map.entry("pneumaticcraft", "pneumaticcraft"),
            Map.entry("projectvibrantjourneys", "projectvibrantjourneys"),
            Map.entry("refinedstorage", "refinedstorage"),
            Map.entry("replication", "replication"),
            Map.entry("rftoolsbuilder", "rftoolsbuilder"),
            Map.entry("rftoolsstorage", "rftoolsstorage"),
            Map.entry("scannable", "scannable"),
            Map.entry("simpleweather", "simple_weather"),
            Map.entry("sophisticatedcore", "sophisticatedcore"),
            Map.entry("sophisticatedstorage", "sophisticatedstorage"),
            Map.entry("spark", "spark"),
            Map.entry("utilitarian", "utilitarian"),
            Map.entry("squatgrow", "squatgrow"),
            Map.entry("tesseract", "tesseract_api"),
            Map.entry("viaromana", "via_romana"),
            Map.entry("xaeroworldmap", "xaeroworldmap"),
            Map.entry("xycraft", "xycraft_machines"));

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (!mixinClassName.startsWith(COMPAT_PACKAGE)) {
            return true;
        }
        String remainder = mixinClassName.substring(COMPAT_PACKAGE.length());
        int dot = remainder.indexOf('.');
        if (dot < 0) {
            return true;
        }
        String modId = COMPAT_MODS.get(remainder.substring(0, dot));
        return modId == null || isModLoaded(modId);
    }

    private static boolean isModLoaded(String modId) {
        LoadingModList mods = LoadingModList.get();
        return mods != null && mods.getModFileById(modId) != null;
    }

    @Override
    public void onLoad(String mixinPackage) {}

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
