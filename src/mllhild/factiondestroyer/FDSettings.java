package mllhild.factiondestroyer;

import lunalib.lunaSettings.LunaSettings;
import org.apache.log4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Typed access to this mod's LunaLib settings (data/config/LunaSettings.csv).
 * <p>
 * LunaLib returns {@code null} when a field is missing (for example after a field is renamed, or when
 * the settings file failed to load). Every getter here falls back to a safe default instead of throwing
 * a NullPointerException while the game is loading.
 */
public final class FDSettings {

    public static final String MOD_ID = "mllhild_factiondestroyer";

    // ===== Faction actions (values of the "Radio" fields) =====
    public static final String ACTION_DESTROY = "destroy";
    public static final String ACTION_DECIMATE = "decimate";
    public static final String ACTION_BECOME_PIRATE = "become Pirate";
    public static final String ACTION_BECOME_INDEPENDENT = "become Independent";
    public static final String ACTION_NOTHING = "nothing";

    // ===== Colony removal modes =====
    public static final String REMOVAL_RUINS = "leave ruins";
    public static final String REMOVAL_DELETE = "delete planet or station";

    private static final Logger log = Logger.getLogger(FDSettings.class);

    private FDSettings() {}

    public static String getString(String fieldId, String fallback) {
        String value = LunaSettings.getString(MOD_ID, fieldId);
        if (value == null) {
            log.warn("Faction Destroyer: setting '" + fieldId + "' not found, using '" + fallback + "'");
            return fallback;
        }
        return value.trim();
    }

    public static int getInt(String fieldId, int fallback) {
        Integer value = LunaSettings.getInt(MOD_ID, fieldId);
        if (value == null) {
            log.warn("Faction Destroyer: setting '" + fieldId + "' not found, using " + fallback);
            return fallback;
        }
        return value;
    }

    public static boolean getBoolean(String fieldId, boolean fallback) {
        Boolean value = LunaSettings.getBoolean(MOD_ID, fieldId);
        if (value == null) {
            log.warn("Faction Destroyer: setting '" + fieldId + "' not found, using " + fallback);
            return fallback;
        }
        return value;
    }

    /** Reads a comma separated list of ids, e.g. "diableavionics, blackrock_driveyards". */
    public static List<String> getIdList(String fieldId) {
        String raw = getString(fieldId, "");
        if (raw.isEmpty()) return Collections.emptyList();
        List<String> result = new ArrayList<>();
        for (String part : raw.split(",")) {
            String id = part.trim();
            if (!id.isEmpty()) result.add(id);
        }
        return result;
    }

    // ===== Convenience accessors for the individual settings =====

    public static String getFactionAction(String fieldId) {
        return getString(fieldId, ACTION_NOTHING);
    }

    public static boolean isDeleteMode() {
        return REMOVAL_DELETE.equals(getString("removalMode", REMOVAL_RUINS));
    }

    public static int getColonySizeMax() { return getInt("colonySizeMax", 10); }
    public static int getColonySizeMin() { return getInt("colonySizeMin", 0); }
    public static int getColonyCountMaxPerFaction() { return getInt("colonyCountMax", 50); }
    public static int getColonyCountMaxTotal() { return getInt("colonyCountAllMax", -1); }
    public static boolean isAccessibilityLogEnabled() { return getBoolean("logAccessibility", false); }

    // ===== Setup passes =====
    public static boolean isEconomyLoadPassEnabled() { return getBoolean("setupPassEconomyLoad", true); }
    public static boolean isGameLoadPassEnabled() { return getBoolean("setupPassGameLoad", true); }

    // ===== Colony cap =====
    public static float getColonyCapIntervalDays() { return getInt("colonyCapIntervalDays", 182); }

    // ===== Clutter =====
    public static boolean isClutterRemovalEnabled() { return getBoolean("removeClutter", true); }
    public static boolean isObjectiveRemovalEnabled() { return getBoolean("removeObjectives", false); }

    // ===== Pirate / Luddic Path revival =====
    public static boolean isBaseRevivalEnabled() { return getBoolean("baseRevival", true); }
    public static int getBasesSpawnedPerEvent() { return getInt("basesSpawnedPerEvent", 2); }
    public static int getBaseLimitIncreasePerEvent() { return getInt("baseLimitIncreasePerEvent", 1); }
    public static int getBaseLimitIncreaseMax() { return getInt("baseLimitIncreaseMax", 5); }
    public static List<String> getExtraLuddicFactions() { return getIdList("luddicFactions"); }
    public static List<String> getExtraPirateAdjacentFactions() { return getIdList("pirateAdjacentFactions"); }

    // ===== Story =====
    public static final String STORY_AUTO = "auto";
    public static final String STORY_SKIP = "skip all";
    public static final String STORY_KEEP = "keep all";
    public static String getStoryMode() { return getString("storyMode", STORY_AUTO); }

    public static final String GATES_START = "at game start";
    public static final String GATES_EVENT = "found device event";
    public static String getGateAccessMode() { return getString("gateAccess", GATES_EVENT); }

    // ===== Player ties =====
    public static boolean isEndStartingCommission() { return getBoolean("endStartingCommission", true); }

    // ===== Tech restriction =====
    public static boolean isBlueprintLockEnabled() { return getBoolean("lockModTech", false); }
    public static boolean isVanillaTechShared() { return getBoolean("shareVanillaTech", true); }
}
