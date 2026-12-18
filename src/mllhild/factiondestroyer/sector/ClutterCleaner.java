package mllhild.factiondestroyer.sector;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.JumpPointAPI;
import com.fs.starfarer.api.campaign.LocationAPI;
import com.fs.starfarer.api.campaign.PlanetAPI;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.campaign.StarSystemAPI;
import com.fs.starfarer.api.impl.campaign.ids.Factions;
import com.fs.starfarer.api.impl.campaign.ids.Tags;
import com.fs.starfarer.api.util.Misc;
import org.apache.log4j.Logger;

import java.util.ArrayList;

/**
 * Removes the leftovers ("clutter") that stay in a system after colonies are removed:
 * <ul>
 *   <li>stations and other custom objects owned by a destroyed faction that were not part of a market</li>
 *   <li>optionally its comm relays, nav buoys and sensor arrays (objectives)</li>
 *   <li>objects that orbited a planet or station that was deleted: moons, jump points and gates get a new orbit
 *   around the system center, small custom objects are removed</li>
 * </ul>
 */
public final class ClutterCleaner {

    private static final Logger log = Logger.getLogger(ClutterCleaner.class);

    private ClutterCleaner() {}

    /** Removes custom objects owned by the faction. Planets, fleets, gates and jump points are never removed. */
    public static void removeFactionClutter(String factionId, boolean includeObjectives) {
        int removed = 0;
        for (LocationAPI location : Global.getSector().getAllLocations()) {
            for (SectorEntityToken entity : new ArrayList<>(location.getAllEntities())) {
                if (entity.getFaction() == null || !factionId.equals(entity.getFaction().getId())) continue;
                if (!isRemovableClutter(entity, includeObjectives)) continue;
                if (entity.getMarket() != null && entity.getMarket().isInEconomy()) continue;

                fixOrbitsAround(entity);
                location.removeEntity(entity);
                removed++;
            }
        }
        if (removed > 0) log.info("Faction Destroyer: removed " + removed + " leftover objects of " + factionId);
    }

    /**
     * Call before {@code entity} is deleted: everything orbiting it either gets a new orbit around the
     * system center (planets, jump points, gates, objectives, stable locations) or is removed.
     */
    public static void fixOrbitsAround(SectorEntityToken removedEntity) {
        LocationAPI location = removedEntity.getContainingLocation();
        if (location == null) return;
        SectorEntityToken center = location instanceof StarSystemAPI ? ((StarSystemAPI) location).getCenter() : null;

        for (SectorEntityToken other : new ArrayList<>(location.getAllEntities())) {
            if (other == removedEntity || other.getOrbit() == null) continue;
            if (other.getOrbitFocus() != removedEntity) continue;

            if (center == null || center == removedEntity) {
                other.setOrbit(null);
                continue;
            }
            if (mustKeep(other)) {
                reorbitAround(other, center, removedEntity);
            } else {
                fixOrbitsAround(other);
                location.removeEntity(other);
            }
        }
    }

    private static void reorbitAround(SectorEntityToken entity, SectorEntityToken center, SectorEntityToken oldFocus) {
        float radius = Misc.getDistance(center.getLocation(), entity.getLocation());
        float angle = Misc.getAngleInDegrees(center.getLocation(), entity.getLocation());
        float days = oldFocus.getOrbit() != null ? oldFocus.getOrbit().getOrbitalPeriod() : Math.max(30f, radius / 10f);
        if (days <= 0f) days = Math.max(30f, radius / 10f);
        entity.setCircularOrbit(center, angle, radius, days);
    }

    private static boolean mustKeep(SectorEntityToken entity) {
        if (entity instanceof PlanetAPI) return true;
        if (entity instanceof JumpPointAPI) return true;
        if (entity instanceof CampaignFleetAPI) return true;
        if (entity.hasTag(Tags.GATE)) return true;
        if (entity.hasTag(Tags.OBJECTIVE)) return true;
        if (entity.hasTag(Tags.STABLE_LOCATION)) return true;
        // Objects that belong to someone else (another faction's station, a quest object) are kept.
        String faction = entity.getFaction() == null ? Factions.NEUTRAL : entity.getFaction().getId();
        return !Factions.NEUTRAL.equals(faction) || Misc.isImportantForReason(entity.getMemoryWithoutUpdate(), null);
    }

    private static boolean isRemovableClutter(SectorEntityToken entity, boolean includeObjectives) {
        if (entity instanceof PlanetAPI) return false;
        if (entity instanceof JumpPointAPI) return false;
        if (entity instanceof CampaignFleetAPI) return false;
        if (entity.hasTag(Tags.GATE)) return false;
        if (entity.hasTag(Tags.OBJECTIVE)) return includeObjectives;
        return true;
    }
}
