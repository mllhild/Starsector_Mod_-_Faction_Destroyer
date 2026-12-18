package mllhild.factiondestroyer.techrestriction;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.loading.FighterWingSpecAPI;
import com.fs.starfarer.api.loading.HullModSpecAPI;
import com.fs.starfarer.api.loading.WeaponSpecAPI;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Vanilla content ids. Weapons, hullmods, hulls and fighter wings are built at runtime from every spec that has
 * no source mod (= it ships with the base game), so the lists never go out of date when the game updates.
 */
public final class VanillaContent {

    /** Faction ids defined by the base game (factions.csv of 0.98.5a). There is no runtime source for these. */
    public static final List<String> FACTIONS = Collections.unmodifiableList(Arrays.asList(
            "player", "neutral", "pirates", "hegemony", "independent", "tritachyon", "sindrian_diktat",
            "diktat_achilles", "lions_guard", "knights_of_ludd", "luddic_church", "luddic_path", "persean",
            "derelict", "remnant", "omega", "threat", "dweller", "scavengers", "sleeper", "poor", "mercenary"));

    /** Vanilla factions that follow the Luddic faith (besides the Luddic Path itself). */
    public static final List<String> LUDDIC_FACTIONS = Collections.unmodifiableList(Arrays.asList(
            "luddic_church", "knights_of_ludd"));

    private static Set<String> weapons;
    private static Set<String> hullmods;
    private static Set<String> hulls;
    private static Set<String> wings;

    private VanillaContent() {}

    public static boolean isVanillaFaction(String factionId) {
        return FACTIONS.contains(factionId);
    }

    public static Set<String> getWeapons() {
        if (weapons == null) {
            weapons = new HashSet<>();
            for (WeaponSpecAPI spec : Global.getSettings().getAllWeaponSpecs()) {
                if (spec.getSourceMod() == null) weapons.add(spec.getWeaponId());
            }
        }
        return weapons;
    }

    public static Set<String> getHullmods() {
        if (hullmods == null) {
            hullmods = new HashSet<>();
            for (HullModSpecAPI spec : Global.getSettings().getAllHullModSpecs()) {
                if (spec.getSourceMod() == null) hullmods.add(spec.getId());
            }
        }
        return hullmods;
    }

    public static Set<String> getHulls() {
        if (hulls == null) {
            hulls = new HashSet<>();
            for (ShipHullSpecAPI spec : Global.getSettings().getAllShipHullSpecs()) {
                if (spec.getSourceMod() == null) hulls.add(spec.getHullId());
            }
        }
        return hulls;
    }

    public static Set<String> getWings() {
        if (wings == null) {
            wings = new HashSet<>();
            for (FighterWingSpecAPI spec : Global.getSettings().getAllFighterWingSpecs()) {
                if (spec.getSourceMod() == null) wings.add(spec.getId());
            }
        }
        return wings;
    }
}
