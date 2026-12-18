package mllhild.factiondestroyer;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.FactionAPI;
import com.fs.starfarer.api.campaign.econ.MarketAPI;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Everything this mod remembers inside a save. Only plain Strings, numbers and lists of Strings are stored,
 * so removing the mod later never leaves classes the save can't load.
 */
public final class FDState {

    public static final String SETUP_DONE = "fd_setupDone";
    public static final String DESTROYED = "fd_destroyedFactions";
    public static final String DECIMATED = "fd_decimatedFactions";
    public static final String TRANSFERRED = "fd_transferredFactions";
    public static final String PIRATE_ADJACENT = "fd_pirateAdjacentFactions";
    public static final String LUDDIC = "fd_luddicFactions";
    public static final String ALIVE_TRACKED = "fd_aliveTrackedFactions";
    public static final String INDEPENDENT_MARKETS = "fd_independentMarketCount";
    public static final String PIRATE_BASE_BONUS = "fd_pirateBaseBonus";
    public static final String LP_BASE_BONUS = "fd_lpBaseBonus";
    public static final String PENDING_PIRATE_BASES = "fd_pendingPirateBases";
    public static final String PENDING_LP_BASES = "fd_pendingLPBases";
    public static final String LAST_COLONY_CAP = "fd_lastColonyCapTimestamp";
    public static final String LAST_REVIVAL_CHECK = "fd_lastRevivalCheckTimestamp";
    public static final String GATE_DEVICE_DAY = "fd_gateDeviceScheduledAt";
    public static final String GATE_DEVICE_DELAY = "fd_gateDeviceDelayDays";
    public static final String STORY_DONE = "fd_storyDone";

    private FDState() {}

    private static Map<String, Object> data() {
        return Global.getSector().getPersistentData();
    }

    public static boolean getFlag(String key) {
        return Boolean.TRUE.equals(data().get(key));
    }

    public static void setFlag(String key, boolean value) {
        data().put(key, value);
    }

    public static float getFloat(String key, float fallback) {
        Object o = data().get(key);
        return o instanceof Number ? ((Number) o).floatValue() : fallback;
    }

    public static void setFloat(String key, float value) {
        data().put(key, value);
    }

    public static long getLong(String key, long fallback) {
        Object o = data().get(key);
        return o instanceof Number ? ((Number) o).longValue() : fallback;
    }

    public static void setLong(String key, long value) {
        data().put(key, value);
    }

    public static int getInt(String key, int fallback) {
        Object o = data().get(key);
        return o instanceof Number ? ((Number) o).intValue() : fallback;
    }

    public static void setInt(String key, int value) {
        data().put(key, value);
    }

    @SuppressWarnings("unchecked")
    public static List<String> getList(String key) {
        Object o = data().get(key);
        if (o instanceof List) return (List<String>) o;
        List<String> list = new ArrayList<>();
        data().put(key, list);
        return list;
    }

    public static void addToList(String key, String value) {
        List<String> list = getList(key);
        if (!list.contains(value)) list.add(value);
    }

    public static void setList(String key, Set<String> values) {
        data().put(key, new ArrayList<>(new LinkedHashSet<>(values)));
    }

    // ===== Shared helpers =====

    /** A faction counts as alive while it owns at least one visible market. */
    public static boolean isAlive(String factionId) {
        for (MarketAPI market : Global.getSector().getEconomy().getMarketsCopy()) {
            if (market.isHidden()) continue;
            if (factionId.equals(market.getFactionId())) return true;
        }
        return false;
    }

    public static int countVisibleMarkets(String factionId) {
        int count = 0;
        for (MarketAPI market : Global.getSector().getEconomy().getMarketsCopy()) {
            if (!market.isHidden() && factionId.equals(market.getFactionId())) count++;
        }
        return count;
    }

    /** True if the faction was destroyed or handed over to another faction by this mod. */
    public static boolean wasRemoved(String factionId) {
        return getList(DESTROYED).contains(factionId) || getList(TRANSFERRED).contains(factionId);
    }

    public static boolean factionExists(String factionId) {
        FactionAPI faction = Global.getSector().getFaction(factionId);
        return faction != null;
    }
}
