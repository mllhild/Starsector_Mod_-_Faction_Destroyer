package mllhild.factiondestroyer.sector;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.FactionAPI;
import com.fs.starfarer.api.campaign.LocationAPI;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.campaign.econ.Industry;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.impl.campaign.ids.Factions;
import mllhild.factiondestroyer.FDSettings;
import mllhild.factiondestroyer.FDState;
import org.apache.log4j.Logger;

import java.util.ArrayList;
import java.util.List;

/** The things that can happen to a faction: destroy, decimate, or hand everything over to another faction. */
public final class FactionActions {

    private static final Logger log = Logger.getLogger(FactionActions.class);

    /** Days that industries stay disrupted when a faction is decimated. */
    public static final float DECIMATE_DISRUPTION_DAYS = 120f;
    public static final String DECIMATE_STABILITY_ID = "fd_decimated";
    public static final float DECIMATE_STABILITY_PENALTY = -5f;

    private FactionActions() {}

    public static void apply(String factionId, String action, boolean deleteEntities, boolean hideDestroyed) {
        if (action == null) return;
        if (Global.getSector().getFaction(factionId) == null) {
            log.warn("Faction Destroyer: faction '" + factionId + "' does not exist, skipping '" + action + "'");
            return;
        }
        if (Factions.PLAYER.equals(factionId)) return;

        log.info("Faction Destroyer: " + factionId + " -> " + action);
        switch (action) {
            case FDSettings.ACTION_DESTROY:
                destroy(factionId, deleteEntities, hideDestroyed);
                break;
            case FDSettings.ACTION_DECIMATE:
                // Decimating twice (once per setup pass) would shrink colonies twice.
                if (FDState.getList(FDState.DECIMATED).contains(factionId)) break;
                decimate(factionId);
                FDState.addToList(FDState.DECIMATED, factionId);
                break;
            case FDSettings.ACTION_BECOME_PIRATE:
                transfer(factionId, Factions.PIRATES);
                break;
            case FDSettings.ACTION_BECOME_INDEPENDENT:
                transfer(factionId, Factions.INDEPENDENT);
                break;
            default:
                break;
        }
    }

    /** Removes all fleets and markets of a faction. Leftover entities (relays, buoys, ...) become neutral. */
    public static void destroy(String factionId, boolean deleteEntities, boolean hide) {
        FDState.addToList(FDState.DESTROYED, factionId);
        for (CampaignFleetAPI fleet : getFleets(factionId)) {
            fleet.despawn();
        }
        for (MarketAPI market : MarketRemover.getModifiableMarkets()) {
            if (factionId.equals(market.getFactionId())) {
                MarketRemover.remove(market, deleteEntities);
            }
        }
        if (FDSettings.isClutterRemovalEnabled()) {
            ClutterCleaner.removeFactionClutter(factionId, FDSettings.isObjectiveRemovalEnabled());
        }
        setEntityFaction(factionId, Factions.NEUTRAL);

        if (hide) {
            FactionAPI faction = Global.getSector().getFaction(factionId);
            faction.setShowInIntelTab(false);
        }
    }

    /** Weakens a faction without removing it: smaller, unstable colonies with disrupted industry and fewer fleets. */
    public static void decimate(String factionId) {
        List<CampaignFleetAPI> fleets = getFleets(factionId);
        for (int i = 0; i < fleets.size(); i++) {
            CampaignFleetAPI fleet = fleets.get(i);
            // Every second fleet is removed outright; the rest lose CR and their smallest ship.
            if (i % 2 == 0 && !fleet.isStationMode()) {
                fleet.despawn();
                continue;
            }
            for (FleetMemberAPI member : fleet.getFleetData().getMembersListCopy()) {
                member.getRepairTracker().setCR(Math.min(member.getRepairTracker().getCR(), 0.3f));
            }
        }

        for (MarketAPI market : MarketRemover.getModifiableMarkets()) {
            if (!factionId.equals(market.getFactionId())) continue;

            market.getStability().modifyFlat(DECIMATE_STABILITY_ID, DECIMATE_STABILITY_PENALTY, "Decimated");
            for (Industry industry : market.getIndustries()) {
                industry.setDisrupted(DECIMATE_DISRUPTION_DAYS);
            }
            if (market.getSize() > 3) {
                market.setSize(market.getSize() - 1);
            }
        }
    }

    /**
     * Hands every fleet, market and entity of one faction over to another.
     * Relationships are NOT copied: the receiving faction keeps its own diplomacy.
     */
    public static void transfer(String fromFactionId, String toFactionId) {
        FDState.addToList(FDState.TRANSFERRED, fromFactionId);
        for (CampaignFleetAPI fleet : getFleets(fromFactionId)) {
            fleet.setFaction(toFactionId, true);
        }
        for (MarketAPI market : MarketRemover.getModifiableMarkets()) {
            if (!fromFactionId.equals(market.getFactionId())) continue;
            market.setFactionId(toFactionId);
            for (SectorEntityToken entity : market.getConnectedEntities()) {
                entity.setFaction(toFactionId);
            }
        }
        setEntityFaction(fromFactionId, toFactionId);
    }

    // ===== helpers =====

    private static List<CampaignFleetAPI> getFleets(String factionId) {
        List<CampaignFleetAPI> result = new ArrayList<>();
        for (LocationAPI location : Global.getSector().getAllLocations()) {
            for (CampaignFleetAPI fleet : location.getFleets()) {
                if (fleet.isPlayerFleet()) continue;
                if (fleet.getFaction() != null && factionId.equals(fleet.getFaction().getId())) {
                    result.add(fleet);
                }
            }
        }
        return result;
    }

    private static void setEntityFaction(String fromFactionId, String toFactionId) {
        for (LocationAPI location : Global.getSector().getAllLocations()) {
            for (SectorEntityToken entity : new ArrayList<>(location.getAllEntities())) {
                if (entity instanceof CampaignFleetAPI) continue;
                if (entity.getFaction() != null && fromFactionId.equals(entity.getFaction().getId())) {
                    entity.setFaction(toFactionId);
                }
            }
        }
    }
}
