package mllhild.factiondestroyer.techrestriction;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.FactionAPI;
import org.apache.log4j.Logger;

import java.util.ArrayList;

/**
 * Removes other mods' blueprints from every NPC faction, so each mod's ships, weapons, fighters and hullmods only
 * appear in the fleets and markets of that mod's own factions. Vanilla tech stays shared unless
 * "Share vanilla tech" is off. The player faction is never changed.
 */
public final class BlueprintLock {

    private static final Logger log = Logger.getLogger(BlueprintLock.class);

    private BlueprintLock() {}

    public static void apply(TechOwnership ownership) {
        for (FactionAPI faction : Global.getSector().getAllFactions()) {
            if (faction.isPlayerFaction()) continue;
            String id = faction.getId();
            int removed = 0;

            for (String hull : new ArrayList<>(faction.getKnownShips())) {
                if (!ownership.canUse(id, TechOwnership.hullMod(hull))) {
                    faction.removeKnownShip(hull);
                    removed++;
                }
            }
            for (String weapon : new ArrayList<>(faction.getKnownWeapons())) {
                if (!ownership.canUse(id, TechOwnership.weaponMod(weapon))) {
                    faction.removeKnownWeapon(weapon);
                    removed++;
                }
            }
            for (String wing : new ArrayList<>(faction.getKnownFighters())) {
                if (!ownership.canUse(id, TechOwnership.wingMod(wing))) {
                    faction.removeKnownFighter(wing);
                    removed++;
                }
            }
            for (String hullmod : new ArrayList<>(faction.getKnownHullMods())) {
                if (!ownership.canUse(id, TechOwnership.hullmodMod(hullmod))) {
                    faction.removeKnownHullMod(hullmod);
                    removed++;
                }
            }
            if (removed > 0) {
                log.info("Faction Destroyer: " + id + " (" + ownership.getFactionMod(id) + ") lost " + removed + " foreign blueprints");
            }
        }
    }
}
