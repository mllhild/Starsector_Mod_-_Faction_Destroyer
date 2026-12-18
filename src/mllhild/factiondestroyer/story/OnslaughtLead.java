package mllhild.factiondestroyer.story;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.PlanetAPI;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.campaign.StarSystemAPI;
import com.fs.starfarer.api.impl.campaign.intel.misc.BreadcrumbIntel;
import com.fs.starfarer.api.impl.campaign.world.NamelessRock;
import org.apache.log4j.Logger;

/**
 * Makes sure the Onslaught Mk.I wreck exists at its usual place (the Nameless Rock, in deep space outside the
 * sector map) and, because the Galatia mission that normally leads there was skipped, adds an intel entry that
 * points to it.
 */
public final class OnslaughtLead {

    private static final Logger log = Logger.getLogger(OnslaughtLead.class);

    private OnslaughtLead() {}

    /** Exposes the protected vanilla spawner without changing anything else about it. */
    private static class Spawner extends NamelessRock {
        void addWreck(PlanetAPI rock) {
            addOnslaughtMkI(rock);
        }
    }

    public static void ensure() {
        StarSystemAPI system = Global.getSector().getStarSystem(NamelessRock.NAMELESS_ROCK_LOCATION_ID);
        if (system == null) {
            log.info("Faction Destroyer: Nameless Rock missing, generating it");
            new NamelessRock().generate(Global.getSector());
            system = Global.getSector().getStarSystem(NamelessRock.NAMELESS_ROCK_LOCATION_ID);
            if (system == null) return;
        }

        SectorEntityToken wreck = findWreck(system);
        if (wreck == null) {
            SectorEntityToken rock = system.getEntityById("nameless_rock");
            if (rock instanceof PlanetAPI) {
                log.info("Faction Destroyer: Onslaught Mk.I wreck missing, respawning it");
                new Spawner().addWreck((PlanetAPI) rock);
                wreck = findWreck(system);
            }
        }
        if (wreck == null) return;

        BreadcrumbIntel intel = new BreadcrumbIntel(null, wreck);
        intel.setTitle("Ancient battleship signal");
        intel.setText("A garbled Domain-era distress beacon repeats a hull registry no one has used in centuries: "
                + "an Onslaught, the first of its line. The signal comes from deep space, beyond the edge of the charted sector.");
        Global.getSector().getIntelManager().addIntel(intel, true);
    }

    private static SectorEntityToken findWreck(StarSystemAPI system) {
        for (SectorEntityToken entity : system.getAllEntities()) {
            if (entity.getMemoryWithoutUpdate().getBoolean("$onslaughtMkI")) return entity;
        }
        return null;
    }
}
