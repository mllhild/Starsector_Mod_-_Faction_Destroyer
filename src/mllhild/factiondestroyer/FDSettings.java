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
}
