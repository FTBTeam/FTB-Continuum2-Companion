package dev.ftb.mods.ftbcontinuum2companion.compat.ftbquests;

import aztech.modern_industrialization.machines.recipe.MachineRecipe;
import dev.ftb.mods.ftbquests.quest.ServerQuestFile;
import dev.ftb.mods.ftbquests.quest.TeamData;
import dev.ftb.mods.ftbquests.quest.task.FluidTask;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.Team;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.material.Fluid;

final class FluidTaskProgress {
    private static final long REFRESH_TICKS = 200;

    private static ServerQuestFile cachedFile;
    private static long cachedAt = Long.MIN_VALUE;
    private static Map<Fluid, List<FluidTask>> tasksByFluid = Map.of();

    private FluidTaskProgress() {}

    static void credit(ServerLevel level, UUID owner, List<MachineRecipe.FluidOutput> outputs) {
        ServerQuestFile file = ServerQuestFile.INSTANCE;
        if (file == null || !FTBTeamsAPI.api().isManagerLoaded()) {
            return;
        }
        Map<Fluid, List<FluidTask>> tasks = tasks(file, level.getGameTime());
        if (tasks.isEmpty()) {
            return;
        }
        Optional<Team> team = FTBTeamsAPI.api().getManager().getTeamForPlayerID(owner);
        if (team.isEmpty()) {
            return;
        }
        TeamData data = null;
        for (MachineRecipe.FluidOutput output : outputs) {
            List<FluidTask> matching = tasks.get(output.fluid());
            if (matching == null) {
                continue;
            }
            if (data == null) {
                data = file.getOrCreateTeamData(team.get());
            }
            for (FluidTask task : matching) {
                if (data.isCompleted(task) || !data.canStartTasks(task.getQuest())) {
                    continue;
                }
                long max = task.getMaxProgress();
                long progress = data.getProgress(task);
                if (progress < max) {
                    data.setProgress(task, Math.min(max, progress + output.amount()));
                }
            }
        }
    }

    private static Map<Fluid, List<FluidTask>> tasks(ServerQuestFile file, long gameTime) {
        if (file != cachedFile || gameTime - cachedAt >= REFRESH_TICKS || gameTime < cachedAt) {
            Map<Fluid, List<FluidTask>> byFluid = new HashMap<>();
            for (FluidTask task : file.collect(FluidTask.class)) {
                byFluid.computeIfAbsent(task.getFluid(), fluid -> new ArrayList<>())
                        .add(task);
            }
            tasksByFluid = byFluid;
            cachedFile = file;
            cachedAt = gameTime;
        }
        return tasksByFluid;
    }
}
