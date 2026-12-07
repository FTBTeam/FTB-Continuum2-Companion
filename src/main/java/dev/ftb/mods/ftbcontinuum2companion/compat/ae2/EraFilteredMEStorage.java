package dev.ftb.mods.ftbcontinuum2companion.compat.ae2;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import dev.ftb.mods.ftbcontinuum2companion.timevault.TemporalAnomalyItem;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.network.chat.Component;

public class EraFilteredMEStorage implements MEStorage {
    private final MEStorage delegate;
    private final Era viewerEra;

    public EraFilteredMEStorage(MEStorage delegate, Era viewerEra) {
        this.delegate = delegate;
        this.viewerEra = viewerEra;
    }

    public MEStorage delegate() {
        return delegate;
    }

    @Override
    public boolean isPreferredStorageFor(AEKey what, IActionSource source) {
        return delegate.isPreferredStorageFor(what, source);
    }

    @Override
    public long insert(AEKey what, long amount, Actionable mode, IActionSource source) {
        if (AeEraGate.isAnomaly(what) || AeEraGate.isLocked(what, viewerEra)) {
            return 0;
        }
        return delegate.insert(what, amount, mode, source);
    }

    @Override
    public long extract(AEKey what, long amount, Actionable mode, IActionSource source) {
        if (AeEraGate.isAnomaly(what) || AeEraGate.isLocked(what, viewerEra)) {
            return 0;
        }
        return delegate.extract(what, amount, mode, source);
    }

    @Override
    public void getAvailableStacks(KeyCounter out) {
        KeyCounter raw = new KeyCounter();
        delegate.getAvailableStacks(raw);
        Map<Era, Long> hidden = new LinkedHashMap<>();
        Map<String, Long> barred = new LinkedHashMap<>();
        for (var entry : raw) {
            AEKey key = entry.getKey();
            long amount = entry.getLongValue();
            if (key instanceof AEItemKey itemKey && !AeEraGate.isAnomaly(key) && AeEraGate.isLocked(key, viewerEra)) {
                String reason = AeEraGate.barredReason(itemKey);
                if (reason != null) {
                    barred.merge(reason, amount, Long::sum);
                    continue;
                }
                Era origin = AeEraGate.itemEra(itemKey).orElse(null);
                if (origin != null) {
                    hidden.merge(origin, amount, Long::sum);
                    continue;
                }
            }
            out.add(key, amount);
        }
        hidden.forEach((era, amount) -> out.add(AEItemKey.of(TemporalAnomalyItem.forEra(Optional.of(era))), amount));
        barred.forEach((reason, amount) -> out.add(AEItemKey.of(TemporalAnomalyItem.forReason(reason)), amount));
    }

    @Override
    public Component getDescription() {
        return delegate.getDescription();
    }
}
