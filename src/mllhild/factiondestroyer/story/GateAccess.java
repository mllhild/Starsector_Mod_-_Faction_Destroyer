package mllhild.factiondestroyer.story;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.SpecialItemData;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.impl.campaign.GateEntityPlugin;
import com.fs.starfarer.api.impl.campaign.ids.Items;
import com.fs.starfarer.api.impl.campaign.intel.MessageIntel;
import com.fs.starfarer.api.util.Misc;
import mllhild.factiondestroyer.FDSettings;
import mllhild.factiondestroyer.FDState;
import org.apache.log4j.Logger;

/**
 * Gives the player a way to use the gates when the Galatia Academy questline (which normally unlocks them)
 * has been skipped. Two modes:
 * <ul>
 *   <li>"at game start": the Janus Device is in the cargo hold from day one.</li>
 *   <li>"found device event": 30 to 90 days into the game the salvage crew finds it in a sealed crate.</li>
 * </ul>
 */
public final class GateAccess {

    private static final Logger log = Logger.getLogger(GateAccess.class);

    public static final float MIN_DAYS = 30f;
    public static final float MAX_DAYS = 90f;

    private GateAccess() {}

    public static void grant(String mode) {
        MemoryAPI memory = Global.getSector().getMemoryWithoutUpdate();
        memory.set(GateEntityPlugin.CAN_SCAN_GATES, true);

        if (FDSettings.GATES_START.equals(mode)) {
            giveDevice(false);
        } else {
            float delay = MIN_DAYS + (MAX_DAYS - MIN_DAYS) * (float) Math.random();
            FDState.setLong(FDState.GATE_DEVICE_DAY, Global.getSector().getClock().getTimestamp());
            FDState.setFloat(FDState.GATE_DEVICE_DELAY, delay);
            log.info("Faction Destroyer: Janus Device will be found in about " + (int) delay + " days");
        }
    }

    /** Called by the monitor script: hands out a scheduled device once its day has come. */
    public static void checkScheduled() {
        long start = FDState.getLong(FDState.GATE_DEVICE_DAY, 0L);
        if (start <= 0L) return;
        float delay = FDState.getFloat(FDState.GATE_DEVICE_DELAY, MIN_DAYS);
        if (Global.getSector().getClock().getElapsedDaysSince(start) < delay) return;
        FDState.setLong(FDState.GATE_DEVICE_DAY, 0L);
        giveDevice(true);
    }

    private static void giveDevice(boolean withEvent) {
        if (Global.getSector().getPlayerFleet() == null) return;
        Global.getSector().getPlayerFleet().getCargo().addSpecial(new SpecialItemData(Items.JANUS, null), 1);
        Global.getSector().getMemoryWithoutUpdate().set(GateEntityPlugin.GATES_ACTIVE, true);
        if (!withEvent) return;

        MessageIntel intel = new MessageIntel(
                "Salvage crews cracked open a sealed Domain-era crate", Misc.getBasePlayerColor());
        intel.addLine("Inside: a strange device that hums near gates. Your engineers call it a Janus Device.",
                Misc.getTextColor(), new String[]{"Janus Device"}, Misc.getHighlightColor());
        intel.addLine("Right-click it in the cargo hold to integrate it, then visit a gate to use it.", Misc.getGrayColor());
        intel.setIcon(Global.getSettings().getSpriteName("intel", "discovered_entity"));
        Global.getSector().getCampaignUI().addMessage(intel);
        log.info("Faction Destroyer: player found the Janus Device");
    }
}
