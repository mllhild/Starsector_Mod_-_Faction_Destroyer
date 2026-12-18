package mllhild.factiondestroyer.techrestriction;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.FactionAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.loading.VariantSource;
import com.fs.starfarer.api.util.Misc;
import mllhild.factiondestroyer.FDSettings;
import org.apache.log4j.Logger;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * EXPERIMENTAL / NOT ACTIVE: strips weapons and hullmods from the player's ships that "their" factions don't use.
 * <p>
 * A ship belongs to every NPC faction that knows its hull ({@link FactionAPI#getKnownShips()}).
 * A weapon or hullmod belongs to every faction that knows it ({@code getKnownWeapons()} / {@code getKnownHullMods()}).
 * The fit is allowed when the two share a faction, when it is vanilla tech and vanilla tech is shared, or when the
 * faction the player holds a commission with knows it.
 * <p>
 * Nothing registers this class yet (see {@link RefitTabListener}); {@link BlueprintLock} is the active,
 * lighter-touch version that keeps foreign tech out of NPC fleets and markets instead.
 */
public class FactionTechValidator {

    public static final String LOCK_HULLMOD = "fd_faction_lock";

    private static final Logger log = Logger.getLogger(FactionTechValidator.class);

    public void validatePlayerFleet() {
        CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
        if (fleet == null) return;
        for (FleetMemberAPI member : fleet.getFleetData().getMembersListCopy()) {
            validateFleetMember(member);
        }
    }

    public void validateShip(ShipAPI ship) {
        if (ship == null) return;
        validateFleetMember(ship.getFleetMember());
    }

    public void validateFleetMember(FleetMemberAPI member) {
        if (member == null) return;

        ShipVariantAPI variant = member.getVariant().clone();
        variant.setSource(VariantSource.REFIT);
        Set<String> shipFactions = getHullFactions(variant.getHullSpec().getBaseHullId());
        if (shipFactions.isEmpty()) return; // nobody builds this hull: no restriction possible
        boolean changed = false;

        for (String slotId : new ArrayList<>(variant.getFittedWeaponSlots())) {
            String weaponId = variant.getWeaponId(slotId);
            if (weaponId == null) continue;
            if (variant.getSlot(slotId) == null || !variant.getSlot(slotId).isWeaponSlot()) continue;
            if (variant.getSlot(slotId).isBuiltIn()) continue;
            if (!isWeaponAllowed(shipFactions, weaponId)) {
                variant.clearSlot(slotId);
                log.info("Faction Destroyer: removed weapon " + weaponId + " from " + member.getShipName());
                changed = true;
            }
        }

        List<String> toRemove = new ArrayList<>();
        for (String hullmodId : variant.getNonBuiltInHullmods()) {
            if (LOCK_HULLMOD.equals(hullmodId)) continue;
            if (!isHullmodAllowed(shipFactions, hullmodId)) toRemove.add(hullmodId);
        }
        for (String id : toRemove) {
            variant.removeMod(id);
            log.info("Faction Destroyer: removed hullmod " + id + " from " + member.getShipName());
            changed = true;
        }

        if (changed) {
            member.setVariant(variant, false, true);
            member.updateStats();
        }
    }

    // ===== rules =====

    public boolean isWeaponAllowed(Set<String> shipFactions, String weaponId) {
        if (FDSettings.isVanillaTechShared() && VanillaContent.getWeapons().contains(weaponId)) return true;
        Set<String> weaponFactions = getWeaponFactions(weaponId);
        if (weaponFactions.isEmpty()) return true; // nobody uses it (e.g. a loot-only weapon pack): common
        if (commissionKnowsWeapon(weaponId)) return true;
        for (String f : weaponFactions) if (shipFactions.contains(f)) return true;
        return false;
    }

    public boolean isHullmodAllowed(Set<String> shipFactions, String hullmodId) {
        if (FDSettings.isVanillaTechShared() && VanillaContent.getHullmods().contains(hullmodId)) return true;
        Set<String> modFactions = getHullmodFactions(hullmodId);
        if (modFactions.isEmpty()) return true;
        FactionAPI commission = Misc.getCommissionFaction();
        if (commission != null && commission.getKnownHullMods().contains(hullmodId)) return true;
        for (String f : modFactions) if (shipFactions.contains(f)) return true;
        return false;
    }

    // ===== faction resolution, via the factions' known blueprints =====

    public static Set<String> getHullFactions(String hullId) {
        Set<String> result = new HashSet<>();
        for (FactionAPI f : Global.getSector().getAllFactions()) {
            if (!f.isPlayerFaction() && f.getKnownShips().contains(hullId)) result.add(f.getId());
        }
        return result;
    }

    public static Set<String> getWeaponFactions(String weaponId) {
        Set<String> result = new HashSet<>();
        for (FactionAPI f : Global.getSector().getAllFactions()) {
            if (!f.isPlayerFaction() && f.getKnownWeapons().contains(weaponId)) result.add(f.getId());
        }
        return result;
    }

    public static Set<String> getHullmodFactions(String hullmodId) {
        Set<String> result = new HashSet<>();
        for (FactionAPI f : Global.getSector().getAllFactions()) {
            if (!f.isPlayerFaction() && f.getKnownHullMods().contains(hullmodId)) result.add(f.getId());
        }
        return result;
    }

    private static boolean commissionKnowsWeapon(String weaponId) {
        FactionAPI commission = Misc.getCommissionFaction();
        return commission != null && commission.getKnownWeapons().contains(weaponId);
    }
}
