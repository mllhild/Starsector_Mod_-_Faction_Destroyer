package mllhild.factiondestroyer.sector;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.FactionAPI;
import com.fs.starfarer.api.campaign.RepLevel;
import com.fs.starfarer.api.campaign.StarSystemAPI;
import com.fs.starfarer.api.impl.campaign.ids.Factions;
import com.fs.starfarer.api.impl.campaign.ids.Tags;
import com.fs.starfarer.api.impl.campaign.intel.bases.LuddicPathBaseIntel;
import com.fs.starfarer.api.impl.campaign.intel.bases.LuddicPathBaseManager;
import com.fs.starfarer.api.impl.campaign.intel.bases.PirateBaseIntel;
import com.fs.starfarer.api.impl.campaign.intel.bases.PirateBaseManager;
import com.fs.starfarer.api.util.Misc;
import com.fs.starfarer.api.util.WeightedRandomPicker;
import mllhild.factiondestroyer.FDSettings;
import mllhild.factiondestroyer.FDState;
import mllhild.factiondestroyer.techrestriction.VanillaContent;
import org.apache.log4j.Logger;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Keeps pirates and the Luddic Path alive through their hidden bases for as long as their "supporters" exist,
 * and shuts their base spawning off once nobody is left to support them.
 * <p>
 * Pirates are supported by the independents (unless the player is on very good terms with them) and by
 * "pirate adjacent" mod factions: factions that are at least favorable towards the pirates when the game starts,
 * that make pirate bases, or that are listed in the settings.
 * <br>
 * The Luddic Path is supported by the factions of the Luddic faith: the Luddic Church, the Knights of Ludd,
 * mod factions with "ludd" in their id and the factions listed in the settings.
 * <p>
 * Each time a supporter dies (or an independent colony is lost), a few extra bases are spawned and the
 * {@code minPirateBases/maxPirateBases} (or {@code minLPBases/maxLPBases}) game settings are raised.
 * When no supporter is left, those settings are set to 0. Game settings are not stored in saves, so they are
 * recalculated from the vanilla values on every load.
 */
public final class BaseRevival {

    private static final Logger log = Logger.getLogger(BaseRevival.class);

    public static final String MIN_PIRATE = "minPirateBases";
    public static final String MAX_PIRATE = "maxPirateBases";
    public static final String MIN_LP = "minLPBases";
    public static final String MAX_LP = "maxLPBases";

    /** Most bases spawned in one check, so mass removals at game start don't flood the sector. */
    public static final int MAX_SPAWNS_PER_CHECK = 3;

    private static int defaultMinPirate = -1, defaultMaxPirate = -1, defaultMinLP = -1, defaultMaxLP = -1;

    private BaseRevival() {}

    /** Call from onApplicationLoad, before anything changes the settings. */
    public static void captureDefaults() {
        defaultMinPirate = Global.getSettings().getInt(MIN_PIRATE);
        defaultMaxPirate = Global.getSettings().getInt(MAX_PIRATE);
        defaultMinLP = Global.getSettings().getInt(MIN_LP);
        defaultMaxLP = Global.getSettings().getInt(MAX_LP);
    }

    /**
     * Call once at the start of a new game, before any faction is changed: decides which factions support the
     * pirates and the Path, and takes a snapshot of who is alive.
     */
    public static void initTracking() {
        Set<String> adjacent = new LinkedHashSet<>();
        Set<String> luddic = new LinkedHashSet<>(VanillaContent.LUDDIC_FACTIONS);
        for (FactionAPI faction : Global.getSector().getAllFactions()) {
            String id = faction.getId();
            if (VanillaContent.isVanillaFaction(id) || faction.isPlayerFaction()) continue;
            if (faction.getCustomBoolean(Factions.CUSTOM_MAKES_PIRATE_BASES)
                    || faction.isAtWorst(Factions.PIRATES, RepLevel.FAVORABLE)) {
                adjacent.add(id);
            }
            if (id.toLowerCase().contains("ludd")) luddic.add(id);
        }
        adjacent.addAll(FDSettings.getExtraPirateAdjacentFactions());
        luddic.addAll(FDSettings.getExtraLuddicFactions());
        luddic.remove(Factions.LUDDIC_PATH);

        FDState.setList(FDState.PIRATE_ADJACENT, adjacent);
        FDState.setList(FDState.LUDDIC, luddic);

        Set<String> alive = new LinkedHashSet<>();
        for (String id : adjacent) if (FDState.isAlive(id)) alive.add(id);
        for (String id : luddic) if (FDState.isAlive(id)) alive.add(id);
        FDState.setList(FDState.ALIVE_TRACKED, alive);
        FDState.setInt(FDState.INDEPENDENT_MARKETS, FDState.countVisibleMarkets(Factions.INDEPENDENT));

        log.info("Faction Destroyer: pirate adjacent factions " + adjacent + ", Luddic factions " + luddic);
    }

    /**
     * Looks for supporters that died since the last check, queues extra bases, recalculates the base limits and
     * spawns queued bases (at most {@link #MAX_SPAWNS_PER_CHECK} per kind).
     */
    public static void check(boolean allowSpawn) {
        if (defaultMinPirate < 0) captureDefaults();
        if (!FDSettings.isBaseRevivalEnabled()) {
            applyLimits(defaultMinPirate, defaultMaxPirate, defaultMinLP, defaultMaxLP);
            return;
        }

        List<String> adjacent = FDState.getList(FDState.PIRATE_ADJACENT);
        List<String> luddic = FDState.getList(FDState.LUDDIC);
        List<String> wasAlive = new ArrayList<>(FDState.getList(FDState.ALIVE_TRACKED));

        int pirateEvents = 0;
        int lpEvents = 0;
        Set<String> nowAlive = new LinkedHashSet<>();
        for (String id : wasAlive) {
            if (FDState.isAlive(id)) {
                nowAlive.add(id);
                continue;
            }
            log.info("Faction Destroyer: supporter faction " + id + " is gone");
            if (adjacent.contains(id)) pirateEvents++;
            if (luddic.contains(id)) lpEvents++;
        }
        FDState.setList(FDState.ALIVE_TRACKED, nowAlive);

        int independentMarkets = FDState.countVisibleMarkets(Factions.INDEPENDENT);
        int lostIndependent = FDState.getInt(FDState.INDEPENDENT_MARKETS, independentMarkets) - independentMarkets;
        if (lostIndependent > 0) pirateEvents += lostIndependent;
        FDState.setInt(FDState.INDEPENDENT_MARKETS, independentMarkets);

        boolean piratesSupported = isPirateSupported(adjacent);
        boolean pathSupported = isPathSupported(luddic);

        int increase = FDSettings.getBaseLimitIncreasePerEvent();
        int maxBonus = FDSettings.getBaseLimitIncreaseMax();
        int perEvent = FDSettings.getBasesSpawnedPerEvent();

        int pirateBonus = Math.min(maxBonus, FDState.getInt(FDState.PIRATE_BASE_BONUS, 0) + pirateEvents * increase);
        int lpBonus = Math.min(maxBonus, FDState.getInt(FDState.LP_BASE_BONUS, 0) + lpEvents * increase);
        FDState.setInt(FDState.PIRATE_BASE_BONUS, pirateBonus);
        FDState.setInt(FDState.LP_BASE_BONUS, lpBonus);

        int pendingPirate = piratesSupported ? FDState.getInt(FDState.PENDING_PIRATE_BASES, 0) + pirateEvents * perEvent : 0;
        int pendingLP = pathSupported ? FDState.getInt(FDState.PENDING_LP_BASES, 0) + lpEvents * perEvent : 0;

        applyLimits(
                piratesSupported ? defaultMinPirate + pirateBonus : 0,
                piratesSupported ? defaultMaxPirate + pirateBonus : 0,
                pathSupported ? defaultMinLP + lpBonus : 0,
                pathSupported ? defaultMaxLP + lpBonus : 0);

        if (allowSpawn) {
            pendingPirate -= spawnPirateBases(Math.min(pendingPirate, MAX_SPAWNS_PER_CHECK));
            pendingLP -= spawnPathBases(Math.min(pendingLP, MAX_SPAWNS_PER_CHECK));
        }
        FDState.setInt(FDState.PENDING_PIRATE_BASES, Math.max(0, pendingPirate));
        FDState.setInt(FDState.PENDING_LP_BASES, Math.max(0, pendingLP));

        // A faction that keeps reviving should stay visible in the intel tab.
        if (piratesSupported) setVisible(Factions.PIRATES);
        if (pathSupported) setVisible(Factions.LUDDIC_PATH);
    }

    public static boolean isPirateSupported(List<String> adjacent) {
        for (String id : adjacent) if (FDState.isAlive(id)) return true;
        if (!FDState.isAlive(Factions.INDEPENDENT)) return false;
        FactionAPI independents = Global.getSector().getFaction(Factions.INDEPENDENT);
        boolean playerIsCloseFriend = independents.isAtWorst(Factions.PLAYER, RepLevel.FRIENDLY);
        return !playerIsCloseFriend;
    }

    public static boolean isPathSupported(List<String> luddic) {
        for (String id : luddic) if (FDState.isAlive(id)) return true;
        return FDState.isAlive(Factions.LUDDIC_PATH);
    }

    // ===== limits =====

    private static void applyLimits(int minPirate, int maxPirate, int minLP, int maxLP) {
        try {
            JSONObject json = Global.getSettings().getSettingsJSON();
            json.put(MIN_PIRATE, minPirate);
            json.put(MAX_PIRATE, Math.max(minPirate, maxPirate));
            json.put(MIN_LP, minLP);
            json.put(MAX_LP, Math.max(minLP, maxLP));
            Global.getSettings().resetCached();
        } catch (Exception e) {
            log.error("Faction Destroyer: could not change base limits", e);
        }
    }

    // ===== spawning =====

    private static int spawnPirateBases(int count) {
        PirateBaseManager manager = PirateBaseManager.getInstance();
        if (manager == null || count <= 0) return 0;
        Random random = new Random();
        int spawned = 0;
        for (int i = 0; i < count; i++) {
            StarSystemAPI system = pickSystem(random, false);
            if (system == null) break;
            PirateBaseIntel.PirateBaseTier[] tiers = {
                    PirateBaseIntel.PirateBaseTier.TIER_1_1MODULE,
                    PirateBaseIntel.PirateBaseTier.TIER_2_1MODULE,
                    PirateBaseIntel.PirateBaseTier.TIER_3_2MODULE};
            PirateBaseIntel intel = new PirateBaseIntel(system, Factions.PIRATES, tiers[random.nextInt(tiers.length)]);
            if (intel.isDone()) continue;
            manager.addActive(intel);
            PirateBaseManager.markRecentlyUsedForBase(system);
            spawned++;
            log.info("Faction Destroyer: spawned pirate base in " + system.getName());
        }
        return spawned;
    }

    private static int spawnPathBases(int count) {
        LuddicPathBaseManager manager = LuddicPathBaseManager.getInstance();
        if (manager == null || count <= 0) return 0;
        Random random = new Random();
        int spawned = 0;
        for (int i = 0; i < count; i++) {
            StarSystemAPI system = pickSystem(random, true);
            if (system == null) break;
            LuddicPathBaseIntel intel = new LuddicPathBaseIntel(system, Factions.LUDDIC_PATH);
            if (intel.isDone()) continue;
            manager.addActive(intel);
            PirateBaseManager.markRecentlyUsedForBase(system);
            spawned++;
            log.info("Faction Destroyer: spawned Luddic Path base in " + system.getName());
        }
        return spawned;
    }

    /** Same rules the vanilla base managers use: an empty system with objectives or stable locations. */
    private static StarSystemAPI pickSystem(Random random, boolean allowUnpopulatedCore) {
        WeightedRandomPicker<StarSystemAPI> near = new WeightedRandomPicker<>(random);
        WeightedRandomPicker<StarSystemAPI> far = new WeightedRandomPicker<>(random);
        for (StarSystemAPI system : Global.getSector().getStarSystems()) {
            if (system.hasTag(Tags.THEME_SPECIAL) || system.hasTag(Tags.THEME_HIDDEN)) continue;
            if (Misc.hasPulsar(system)) continue;
            if (system.getCenter() == null) continue;
            if (system.getCenter().getMemoryWithoutUpdate().contains(PirateBaseManager.RECENTLY_USED_FOR_BASE)) continue;
            if (!Misc.getMarketsInLocation(system).isEmpty()) continue;
            if (system.isCurrentLocation()) continue;

            float weight = 0f;
            if (system.hasTag(Tags.THEME_MISC_SKIP)) weight = 1f;
            else if (system.hasTag(Tags.THEME_MISC)) weight = 3f;
            else if (system.hasTag(Tags.THEME_REMNANT_NO_FLEETS)) weight = 3f;
            else if (system.hasTag(Tags.THEME_REMNANT_DESTROYED)) weight = 3f;
            else if (system.hasTag(Tags.THEME_RUINS)) weight = 5f;
            else if (allowUnpopulatedCore && system.hasTag(Tags.THEME_CORE_UNPOPULATED)) weight = 1f;
            if (weight <= 0f) continue;

            float useful = system.getCustomEntitiesWithTag(Tags.OBJECTIVE).size()
                    + system.getCustomEntitiesWithTag(Tags.STABLE_LOCATION).size();
            if (useful <= 0) continue;

            if (system.getLocation().length() > 36000f) far.add(system, weight * useful);
            else near.add(system, weight * useful);
        }
        if (near.isEmpty()) near.addAll(far);
        return near.pick();
    }

    private static void setVisible(String factionId) {
        FactionAPI faction = Global.getSector().getFaction(factionId);
        if (faction != null && !faction.isShowInIntelTab()) faction.setShowInIntelTab(true);
    }
}
