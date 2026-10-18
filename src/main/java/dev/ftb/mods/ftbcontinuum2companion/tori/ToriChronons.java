package dev.ftb.mods.ftbcontinuum2companion.tori;

import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.ModList;

public final class ToriChronons {
    private static final boolean TEMPAD = ModList.get().isLoaded("tempad");

    public interface Link {
        boolean linked();

        void unlink();

        int draw(ServerLevel level, BlockPos center, int room, int rate);
    }

    private static final Link NONE = new Link() {
        @Override
        public boolean linked() {
            return false;
        }

        @Override
        public void unlink() {}

        @Override
        public int draw(ServerLevel level, BlockPos center, int room, int rate) {
            return 0;
        }
    };

    private ToriChronons() {}

    public static Link create(BooleanSupplier valid, int radius) {
        return TEMPAD ? new ToriMetronomeLink(valid, radius) : NONE;
    }
}
