package mllhild.factiondestroyer;

import com.fs.starfarer.api.BaseModPlugin;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.FactionAPI;
import com.fs.starfarer.api.impl.campaign.ids.Factions;
import mllhild.factiondestroyer.sector.AccessibilityReport;
import mllhild.factiondestroyer.sector.BaseRevival;
import mllhild.factiondestroyer.sector.ColonyLimits;
import mllhild.factiondestroyer.sector.FactionActions;
import mllhild.factiondestroyer.sector.PlayerTies;
import mllhild.factiondestroyer.sector.SectorMonitorScript;
import mllhild.factiondestroyer.story.StorySkipper;
import mllhild.factiondestroyer.techrestriction.BlueprintLock;
import mllhild.factiondestroyer.techrestriction.TechOwnership;
import org.apache.log4j.Logger;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Entry point.
 * <p>
 * New game setup runs in up to two passes, each switchable in the LunaLib "Setup" tab:
 * <ol>
 *   <li><b>Economy load pass</b> ({@link #onNewGameAfterEconomyLoad()}): runs before the game simulates its
 *   first months, so the starting economy, patrols and trade fleets are generated without the removed colonies.</li>
 *   <li><b>Game load pass</b> ({@link #onGameLoad(boolean)} on a new game): runs again on the finished sector to
 *   catch colonies other mods add late. Safe to repeat: destroy/transfer/limits are idempotent and decimate only
 *   ever applies once.</li>
 * </ol>
 * After the passes, on the new game's first load: optional tech lock, story questline handling and cleanup of the
 * player's commission, bounties and contacts.
 */
public class FactionDestroyerModPlugin extends BaseModPlugin {

    private static final Logger log = Logger.getLogger(FactionDestroyerModPlugin.class);

    /** Vanilla factions that can be changed in the LunaLib menu: { LunaLib field id, faction id }. */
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
            // field id kept as "persean_league" so existing LunaLib settings still load; the faction id is "persean"
            {"persean_league", Factions.PERSEAN},
    };

    /** Mod faction lists: { LunaLib field id, action }. */
    private static final String[][] MOD_FACTION_FIELDS = {
            {"modFactionsToDestroy", FDSettings.ACTION_DESTROY},
            {"modFactionsToDecimate", FDSettings.ACTION_DECIMATE},
            {"modFactionsToPirate", FDSettings.ACTION_BECOME_PIRATE},
            {"modFactionsToIndependent", FDSettings.ACTION_BECOME_INDEPENDENT},
    };

    private static final String TRACKING_DONE = "fd_trackingDone";
    private static final String PASSES_RUN = "fd_setupPassesRun";
    private static final String TECH_LOCK_DONE = "fd_techLockDone";

    @Override
    public void onApplicationLoad() {
        BaseRevival.captureDefaults();
    }

    @Override
    public void onNewGameAfterEconomyLoad() {
        if (FDSettings.isEconomyLoadPassEnabled()) {
            runSetupPass("economy load");
        }
    }

    @Override
    public void onGameLoad(boolean newGame) {
        if (newGame && !FDState.getFlag(FDState.SETUP_DONE)) {
            // Pass 2. Also runs if pass 1 was switched off, so the setup always happens at least once.
            if (FDSettings.isGameLoadPassEnabled() || FDState.getInt(PASSES_RUN, 0) == 0) {
                runSetupPass("game load");
            }
            runFirstLoadExtras();
            FDState.setFlag(FDState.SETUP_DONE, true);
        }

        BaseRevival.check(newGame);

        if (!Global.getSector().hasTransientScript(SectorMonitorScript.class)) {
            Global.getSector().addTransientScript(new SectorMonitorScript());
        }

        if (FDSettings.isAccessibilityLogEnabled()) {
            AccessibilityReport.logAll();
        }
    }

    private void runSetupPass(String passName) {
        log.info("Faction Destroyer: running setup pass '" + passName + "'");
        boolean deleteEntities = FDSettings.isDeleteMode();
        boolean hide = FDSettings.getBoolean("hideDestroyedFactions", true);

        if (!FDState.getFlag(TRACKING_DONE)) {
            logFactionIds();
            BaseRevival.initTracking(); // must see the sector before anything is removed
            FDState.setFlag(TRACKING_DONE, true);
        }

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
        ColonyLimits.applyTotalLimit(FDSettings.getColonyCountMaxTotal(), deleteEntities, false);

        FDState.setInt(PASSES_RUN, FDState.getInt(PASSES_RUN, 0) + 1);
    }

    private void runFirstLoadExtras() {
        if (FDSettings.isBlueprintLockEnabled() && !FDState.getFlag(TECH_LOCK_DONE)) {
            BlueprintLock.apply(new TechOwnership());
            FDState.setFlag(TECH_LOCK_DONE, true);
        }

        StorySkipper.apply();

        Set<String> removed = new LinkedHashSet<>(FDState.getList(FDState.DESTROYED));
        removed.addAll(FDState.getList(FDState.TRANSFERRED));
        PlayerTies.clean(removed, FDSettings.isEndStartingCommission());
    }

    /** Makes it easy to find the ids to type into the "Mod Factions" settings. */
    private void logFactionIds() {
        StringBuilder ids = new StringBuilder();
        for (FactionAPI faction : Global.getSector().getAllFactions()) {
            ids.append(faction.getId()).append(" (").append(faction.getDisplayName()).append("), ");
        }
        log.info("Faction Destroyer: faction ids in this game: " + ids);
    }
}
