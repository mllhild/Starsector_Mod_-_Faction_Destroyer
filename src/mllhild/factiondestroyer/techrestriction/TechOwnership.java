package mllhild.factiondestroyer.techrestriction;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.ModSpecAPI;
import com.fs.starfarer.api.campaign.FactionAPI;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.loading.FighterWingSpecAPI;
import com.fs.starfarer.api.loading.HullModSpecAPI;
import com.fs.starfarer.api.loading.WeaponSpecAPI;
import mllhild.factiondestroyer.FDSettings;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Works out which mod "owns" each faction and each piece of tech.
 * <ul>
 *   <li>Tech: the mod a weapon / hullmod / hull / wing comes from ({@code getSourceMod()}); {@code null} = vanilla.</li>
 *   <li>Faction: vanilla factions belong to vanilla. A mod faction belongs to the mod that supplies most of its
 *   known (non-vanilla) hulls, or weapons if it knows no modded hulls.</li>
 * </ul>
 * Tech from a mod that owns no faction (weapon packs, hullmod packs) is treated as common.
 * Build this once, BEFORE any blueprints are removed.
 */
public class TechOwnership {

    public static final String VANILLA = "vanilla";

    private final Map<String, String> factionMod = new HashMap<>();
    private final Set<String> modsWithFactions = new HashSet<>();

    public TechOwnership() {
        for (FactionAPI faction : Global.getSector().getAllFactions()) {
            String mod = computeFactionMod(faction);
            if (mod == null) continue;
            factionMod.put(faction.getId(), mod);
            if (!VANILLA.equals(mod)) modsWithFactions.add(mod);
        }
    }

    /** The mod that owns this faction, {@link #VANILLA}, or null if unknown. */
    public String getFactionMod(String factionId) {
        return factionMod.get(factionId);
    }

    public Set<String> getFactionsOfMod(String modId) {
        Set<String> result = new LinkedHashSet<>();
        for (Map.Entry<String, String> e : factionMod.entrySet()) {
            if (modId.equals(e.getValue())) result.add(e.getKey());
        }
        return result;
    }

    /** True if tech from {@code techMod} (null = vanilla) may be used by the given faction. */
    public boolean canUse(String factionId, String techMod) {
        String owner = factionMod.get(factionId);
        if (techMod == null) {
            return FDSettings.isVanillaTechShared() || owner == null || VANILLA.equals(owner);
        }
        if (!modsWithFactions.contains(techMod)) return true; // weapon / hullmod pack: common
        if (owner == null) return true;                        // unknown faction: don't touch
        return techMod.equals(owner);
    }

    // ===== source mod lookups =====

    public static String modOf(ModSpecAPI mod) {
        return mod == null ? null : mod.getId();
    }

    public static String weaponMod(String id) {
        WeaponSpecAPI spec = safeWeapon(id);
        return spec == null ? null : modOf(spec.getSourceMod());
    }

    public static String hullmodMod(String id) {
        HullModSpecAPI spec = Global.getSettings().getHullModSpec(id);
        return spec == null ? null : modOf(spec.getSourceMod());
    }

    public static String hullMod(String id) {
        ShipHullSpecAPI spec = safeHull(id);
        return spec == null ? null : modOf(spec.getSourceMod());
    }

    public static String wingMod(String id) {
        FighterWingSpecAPI spec = safeWing(id);
        return spec == null ? null : modOf(spec.getSourceMod());
    }

    private String computeFactionMod(FactionAPI faction) {
        if (VanillaContent.isVanillaFaction(faction.getId())) return VANILLA;
        String best = mostCommon(faction.getKnownShips(), true);
        if (best == null) best = mostCommon(faction.getKnownWeapons(), false);
        return best;
    }

    private static String mostCommon(Set<String> ids, boolean hulls) {
        Map<String, Integer> count = new HashMap<>();
        for (String id : ids) {
            String mod = hulls ? hullMod(id) : weaponMod(id);
            if (mod == null) continue;
            count.merge(mod, 1, Integer::sum);
        }
        String best = null;
        int max = 0;
        for (Map.Entry<String, Integer> e : count.entrySet()) {
            if (e.getValue() > max) {
                max = e.getValue();
                best = e.getKey();
            }
        }
        return best;
    }

    // Some getXSpec calls throw for unknown ids instead of returning null.
    private static WeaponSpecAPI safeWeapon(String id) {
        try { return Global.getSettings().getWeaponSpec(id); } catch (Throwable t) { return null; }
    }

    private static ShipHullSpecAPI safeHull(String id) {
        try { return Global.getSettings().getHullSpec(id); } catch (Throwable t) { return null; }
    }

    private static FighterWingSpecAPI safeWing(String id) {
        try { return Global.getSettings().getFighterWingSpec(id); } catch (Throwable t) { return null; }
    }
}
