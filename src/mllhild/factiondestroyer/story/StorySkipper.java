package mllhild.factiondestroyer.story;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.campaign.StarSystemAPI;
import com.fs.starfarer.api.campaign.CommDirectoryEntryAPI;
import com.fs.starfarer.api.campaign.comm.IntelInfoPlugin;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.impl.campaign.GateEntityPlugin;
import com.fs.starfarer.api.impl.campaign.ids.Abilities;
import com.fs.starfarer.api.impl.campaign.ids.Missions;
import com.fs.starfarer.api.impl.campaign.ids.Tags;
import com.fs.starfarer.api.impl.campaign.missions.hub.HubMission;
import com.fs.starfarer.api.impl.campaign.rulecmd.missions.GateCMD;
import com.fs.starfarer.api.util.Misc;
import mllhild.factiondestroyer.FDSettings;
import mllhild.factiondestroyer.FDState;
import org.apache.log4j.Logger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Marks vanilla questlines as completed when the factions they need are gone, so they don't get stuck halfway.
 * <p>
 * The memory flags used here are the ones the vanilla missions check (the same approach Nexerelin's
 * "skip story" start option uses). Skipping a questline does NOT give its rewards, except the things the rest of
 * the game depends on: the Galatia line grants Transverse Jump, Gravitic Scan and access to the gates
 * (see {@link GateAccess}), and the Onslaught Mk.I stays at its usual location with a lead in the intel screen.
 */
public final class StorySkipper {

    private static final Logger log = Logger.getLogger(StorySkipper.class);

    /** A questline: which factions it needs, which flags mark it done, which mission package it lives in. */
    public static final class Chain {
        public final String name;
        public final List<String> factions;
        public final String missionPackage;
        public final Map<String, Object> sectorFlags = new LinkedHashMap<>();
        public final Map<String, Object> playerFlags = new LinkedHashMap<>();

        Chain(String name, String missionPackage, String... factions) {
            this.name = name;
            this.missionPackage = missionPackage;
            this.factions = Arrays.asList(factions);
        }

        Chain sector(Object... kv) { put(sectorFlags, kv); return this; }
        Chain player(Object... kv) { put(playerFlags, kv); return this; }

        private static void put(Map<String, Object> map, Object... kv) {
            for (int i = 0; i + 1 < kv.length; i += 2) map.put((String) kv[i], kv[i + 1]);
        }
    }

    public static final Chain GALATIA = new Chain("Galatia Academy", ".missions.academy.",
            "hegemony", "tritachyon", "persean", "luddic_path", "pirates", "independent")
            .sector("$interactedWithGABarEvent", true,
                    "$gaKA_missionCompleted", true, "$foundGargoyle", true, "$metArroyo", true,
                    "$gaFC_missionCompleted", true, "$foundCoureuse", true,
                    "$gaPZ_missionCompleted", true, "$gaPZ_scannedZiggurat", true,
                    "$gaATG_missionGiven", true, "$gaATG_missionCompleted", true,
                    GateEntityPlugin.CAN_SCAN_GATES, true,
                    "$gaDHO_didInvite", true, "$gaDHO_missionCompleted", true, "$gaDHO_gotCoordinates", true)
            .player("$metBaird", true, "$metSebestyen", true, "$metElek", true);

    public static final Chain LUDDIC = new Chain("Luddic Church", ".missions.luddic.",
            "luddic_church", "knights_of_ludd", "luddic_path")
            .sector("$lpp_missionCompleted", true, "$lke_missionCompleted", true,
                    "$bfin_didStart", true, "$bfin_missionCompleted", true, "$bffi_missionCompleted", true)
            .player("$metJaspis", true, "$metStandfast", true, "$metGideonOak", true, "$metBornanew", true);

    public static final Chain DIKTAT = new Chain("Sindrian Diktat", ".missions.askonia.",
            "sindrian_diktat", "lions_guard")
            .sector("$didSDBarRaid", true, "$sdtu_missionCompleted", true, "$sd7s_missionCompleted", true)
            .player("$metHyder", true, "$metMacario", true, "$metCaden", true);

    public static final Chain MISC = new Chain("Misc. vanilla", null,
            "hegemony", "sindrian_diktat")
            .sector("$anh_missionCompleted", true, "$discoveredSentinel", true);

    public static final List<Chain> CHAINS = Arrays.asList(GALATIA, LUDDIC, DIKTAT, MISC);

    /** Galatia Academy people whose comm entries are hidden until the questline reaches them. */
    private static final String[] GALATIA_PEOPLE = {"sebestyen", "baird", "elek", "horus_yaribay", "cydonia"};

    private StorySkipper() {}

    /** Decides per questline whether to skip it (per the "Story" setting) and applies it. Runs once per save. */
    public static void apply() {
        if (FDState.getFlag(FDState.STORY_DONE)) return;
        FDState.setFlag(FDState.STORY_DONE, true);

        String mode = FDSettings.getStoryMode();
        if (FDSettings.STORY_KEEP.equals(mode)) return;
        boolean skipAll = FDSettings.STORY_SKIP.equals(mode);

        for (Chain chain : CHAINS) {
            if (skipAll || needsSkip(chain)) skip(chain);
        }
    }

    public static boolean needsSkip(Chain chain) {
        for (String faction : chain.factions) {
            if (FDState.wasRemoved(faction)) return true;
        }
        if (chain == GALATIA) {
            SectorEntityToken academy = Global.getSector().getEntityById("station_galatia_academy");
            return academy == null || academy.getMarket() == null || !academy.getMarket().isInEconomy();
        }
        return false;
    }

    public static void skip(Chain chain) {
        log.info("Faction Destroyer: marking questline '" + chain.name + "' as completed");
        MemoryAPI sector = Global.getSector().getMemoryWithoutUpdate();
        MemoryAPI player = Global.getSector().getCharacterData().getMemoryWithoutUpdate();
        for (Map.Entry<String, Object> e : chain.sectorFlags.entrySet()) sector.set(e.getKey(), e.getValue());
        for (Map.Entry<String, Object> e : chain.playerFlags.entrySet()) player.set(e.getKey(), e.getValue());

        if (chain.missionPackage != null) abortMissions(chain.missionPackage);

        if (chain == GALATIA) skipGalatiaExtras();
    }

    private static void skipGalatiaExtras() {
        Global.getSector().getCharacterData().addAbility(Abilities.TRANSVERSE_JUMP);
        Global.getSector().getCharacterData().addAbility(Abilities.GRAVITIC_SCAN);

        for (String id : GALATIA_PEOPLE) unhide(id);

        // Markets the questline protects from being raided / decivilized are released.
        String[][] protectedMarkets = {
                {Missions.KALLICHORE, "eochu_bres"}, {Missions.KALLICHORE, "port_tse"}, {Missions.KALLICHORE, "new_maxios"}, {Missions.KALLICHORE, "coatl"},
                {Missions.COUREUSE, "laicaille_habitat"}, {Missions.COUREUSE, "eochu_bres"}, {Missions.COUREUSE, "fikenhild"}, {Missions.COUREUSE, "station_kapteyn"},
                {Missions.ZIGGURAT, "culann"}, {Missions.ZIGGURAT, "donn"}, {Missions.ZIGGURAT, "agreus"}, {Missions.ZIGGURAT, "eochu_bres"}, {Missions.ZIGGURAT, "port_tse"},
                {Missions.GATES, "kazeron"}, {Missions.GATES, "chicomoztoc"}, {Missions.GATES, "epiphany"}, {Missions.GATES, "fikenhild"}, {Missions.GATES, "kantas_den"},
        };
        for (String[] pm : protectedMarkets) {
            MarketAPI market = Global.getSector().getEconomy().getMarket(pm[1]);
            if (market != null) Misc.makeNonStoryCritical(market, pm[0]);
        }

        scanGates("Galatia");
        scanGates("Magec");

        GateAccess.grant(FDSettings.getGateAccessMode());
        OnslaughtLead.ensure();
    }

    private static void abortMissions(String packageFragment) {
        for (IntelInfoPlugin intel : new ArrayList<>(Global.getSector().getIntelManager().getIntel())) {
            if (!(intel instanceof HubMission)) continue;
            if (!intel.getClass().getName().contains(packageFragment)) continue;
            try {
                ((HubMission) intel).abort();
                log.info("Faction Destroyer: aborted mission " + intel.getClass().getSimpleName());
            } catch (Throwable t) {
                log.warn("Faction Destroyer: could not abort " + intel.getClass().getSimpleName(), t);
            }
        }
    }

    private static void unhide(String personId) {
        PersonAPI person = Global.getSector().getImportantPeople().getPerson(personId);
        if (person == null || person.getMarket() == null) return;
        CommDirectoryEntryAPI entry = person.getMarket().getCommDirectory().getEntryForPerson(person);
        if (entry != null) entry.setHidden(false);
    }

    private static void scanGates(String systemName) {
        StarSystemAPI system = Global.getSector().getStarSystem(systemName);
        if (system == null) return;
        for (SectorEntityToken gate : system.getEntitiesWithTag(Tags.GATE)) {
            gate.getMemoryWithoutUpdate().set(GateEntityPlugin.GATE_SCANNED, true);
            GateCMD.notifyScanned(gate);
        }
    }
}
