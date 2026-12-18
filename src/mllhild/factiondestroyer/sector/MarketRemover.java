package mllhild.factiondestroyer.sector;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.LocationAPI;
import com.fs.starfarer.api.campaign.PlanetAPI;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.impl.campaign.intel.deciv.DecivTracker;
import com.fs.starfarer.api.util.Misc;
import org.apache.log4j.Logger;

import java.util.ArrayList;
import java.util.List;

/**
 * Removes markets (colonies and stations) from the sector.
 * <p>
 * Two modes:
 * <ul>
 *   <li><b>Ruins</b> (default): planets stay in the system as uncolonized worlds with ruins, exactly like a
 *   colony that decivilized in vanilla. Stand-alone stations are deleted, since an empty station has no use.</li>
 *   <li><b>Delete</b>: the planet or station entity is removed from the map completely
 *   (the behaviour of the original 1.0.0 version). Anything orbiting it is cleaned up by {@link ClutterCleaner}.</li>
 * </ul>

 */
public final class MarketRemover {

    private static final Logger log = Logger.getLogger(MarketRemover.class);

    private MarketRemover() {}

    /** Markets this mod should never touch: player colonies and hidden/special markets used by scripts. */
    public static boolean isProtected(MarketAPI market) {
        if (market == null) return true;
        if (market.isPlayerOwned()) return true;
        if (market.getFaction() != null && market.getFaction().isPlayerFaction()) return true;
        if (market.isHidden()) return true;
        return market.getPrimaryEntity() == null;
    }

    /** Copy of all economy markets that may be modified by this mod. */
    public static List<MarketAPI> getModifiableMarkets() {
        List<MarketAPI> result = new ArrayList<>();
        for (MarketAPI market : Global.getSector().getEconomy().getMarketsCopy()) {
            if (!isProtected(market)) result.add(market);
        }
        return result;
    }

    public static void remove(MarketAPI market, boolean deleteEntity) {
        if (isProtected(market)) return;

        SectorEntityToken primary = market.getPrimaryEntity();
        String name = market.getName();
        boolean isPlanet = primary instanceof PlanetAPI;

        if (isPlanet && !deleteEntity) {
            // Vanilla code path used when a colony is abandoned: keeps the planet and its conditions,
            // adds ruins, turns attached stations into abandoned stations and removes the market from the economy.
            DecivTracker.removeColony(market, true);
            log.info("Faction Destroyer: turned " + name + " into ruins");
            return;
        }

        List<SectorEntityToken> entities = new ArrayList<>(market.getConnectedEntities());
        if (primary != null && !entities.contains(primary)) entities.add(primary);

        for (PersonAPI person : market.getPeopleCopy()) {
            market.removePerson(person);
        }
        market.getCommDirectory().clear();
        market.setAdmin(null);

        Global.getSector().getEconomy().removeMarket(market);
        Misc.removeRadioChatter(market);

        for (SectorEntityToken entity : entities) {
            entity.setMarket(null);
            LocationAPI location = entity.getContainingLocation();
            if (location == null) continue;
            // Moons, jump points and gates that orbited the deleted object get a new orbit; junk is removed.
            ClutterCleaner.fixOrbitsAround(entity);
            location.removeEntity(entity);
        }
        market.getConnectedEntities().clear();
        log.info("Faction Destroyer: deleted " + name + " and " + entities.size() + " entities");
    }
}
