package mllhild.factiondestroyer;

import com.fs.starfarer.api.BaseModPlugin;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.FactionAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.impl.campaign.ids.Factions;
import mllhild.factiondestroyer.sector.AccessibilityReport;
import mllhild.factiondestroyer.sector.ColonyLimits;
import mllhild.factiondestroyer.sector.FactionActions;
import org.apache.log4j.Logger;

public class FactionDestroyerModPlugin extends BaseModPlugin {

    private static final Logger log = Logger.getLogger(FactionDestroyerModPlugin.class);

    /** Set in sector memory once the new-game setup has run, so it never runs twice on the same save. */
    public static final String SETUP_DONE_KEY = "$fd_setupDone";

    /**
     * Vanilla factions that can be changed in the LunaLib menu: { LunaLib field id, faction id }.
     * The Persean League's field id is kept as "persean_league" so existing LunaLib settings still load,
     * but the faction id in the game is "persean".
     */
    private static final String[][] VANILLA_FACTION_FIELDS = {
            {"pirates", Factions.PIRATES},
            {"independent", Factions.INDEPENDENT},
            {"hegemony", Factions.HEGEMONY},
            {"tritachyon", Factions.TRITACHYON},
            {"sindrian_diktat", Factions.DIKTAT},
            {"lions_guard", Factions.LIONS_GUARD},
            {"knights_of_ludd", Factions.KOL},
            {"luddic_church", Factions.LUDDIC_CHURCH},
            {"luddic_path", Factions.LUDDIC_PATH},
            {"persean_league", Factions.PERSEAN},
    };

    /** Mod faction lists: { LunaLib field id, action }. */
    private static final String[][] MOD_FACTION_FIELDS = {
            {"modFactionsToDestroy", FDSettings.ACTION_DESTROY},
            {"modFactionsToDecimate", FDSettings.ACTION_DECIMATE},
            {"modFactionsToPirate", FDSettings.ACTION_BECOME_PIRATE},
            {"modFactionsToIndependent", FDSettings.ACTION_BECOME_INDEPENDENT},
    };

    @Override
    public void onGameLoad(boolean newGame) {
        MemoryAPI memory = Global.getSector().getMemoryWithoutUpdate();
        boolean deleteEntities = FDSettings.isDeleteMode();

        if (newGame && !memory.getBoolean(SETUP_DONE_KEY)) {
            runNewGameSetup(deleteEntities);
            memory.set(SETUP_DONE_KEY, true);
        }

        // Runs on every load on purpose, so the sector stays below the limit as factions expand.
        ColonyLimits.applyTotalLimit(FDSettings.getColonyCountMaxTotal(), deleteEntities);

        if (FDSettings.isAccessibilityLogEnabled()) {
            AccessibilityReport.logAll();
        }
    }

    private void runNewGameSetup(boolean deleteEntities) {
        log.info("Faction Destroyer: running new game setup");
        // Makes it easy to find the ids to type into the "Mod Factions" settings.
        StringBuilder ids = new StringBuilder();
        for (FactionAPI faction : Global.getSector().getAllFactions()) {
            ids.append(faction.getId()).append(" (").append(faction.getDisplayName()).append("), ");
        }
        log.info("Faction Destroyer: faction ids in this game: " + ids);

        boolean hide = FDSettings.getBoolean("hideDestroyedFactions", true);

        for (String[] entry : VANILLA_FACTION_FIELDS) {
            FactionActions.apply(entry[1], FDSettings.getFactionAction(entry[0]), deleteEntities, hide);
        }
        for (String[] entry : MOD_FACTION_FIELDS) {
            for (String factionId : FDSettings.getIdList(entry[0])) {
                FactionActions.apply(factionId, entry[1], deleteEntities, hide);
            }
        }

        ColonyLimits.applySizeLimits(FDSettings.getColonySizeMin(), FDSettings.getColonySizeMax(), deleteEntities);
        ColonyLimits.applyPerFactionLimit(FDSettings.getColonyCountMaxPerFaction(), deleteEntities);
    }
}
