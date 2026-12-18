package mllhild.factiondestroyer.sector;

import com.fs.starfarer.api.EveryFrameScript;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignClockAPI;
import mllhild.factiondestroyer.FDSettings;
import mllhild.factiondestroyer.FDState;
import mllhild.factiondestroyer.story.GateAccess;

/**
 * Transient campaign script (re-added on every load, never written into the save) that runs the recurring work:
 * <ul>
 *   <li>every 30 days: pirate / Luddic Path revival check ({@link BaseRevival})</li>
 *   <li>every "colony cap interval" days (default half a year): the "Max colonies in sector" limit</li>
 *   <li>daily: hands out the Janus Device when its scheduled day comes ({@link GateAccess})</li>
 * </ul>
 * Timestamps live in the save's persistent data, so the schedule continues across loads.
 */
public class SectorMonitorScript implements EveryFrameScript {

    public static final float REVIVAL_INTERVAL_DAYS = 30f;

    private float dayTimer = 0f;

    @Override
    public void advance(float amount) {
        CampaignClockAPI clock = Global.getSector().getClock();
        dayTimer += clock.convertToDays(amount);
        if (dayTimer < 1f) return;
        dayTimer = 0f;

        GateAccess.checkScheduled();

        if (isDue(FDState.LAST_REVIVAL_CHECK, REVIVAL_INTERVAL_DAYS)) {
            BaseRevival.check(true);
        }

        int cap = FDSettings.getColonyCountMaxTotal();
        if (cap > 0 && isDue(FDState.LAST_COLONY_CAP, FDSettings.getColonyCapIntervalDays())) {
            ColonyLimits.applyTotalLimit(cap, FDSettings.isDeleteMode(), true);
        }
    }

    /** True (and restarts the timer) if at least {@code days} passed since the stored timestamp. */
    private static boolean isDue(String key, float days) {
        CampaignClockAPI clock = Global.getSector().getClock();
        long last = FDState.getLong(key, 0L);
        if (last == 0L) {
            FDState.setLong(key, clock.getTimestamp());
            return false;
        }
        if (clock.getElapsedDaysSince(last) < days) return false;
        FDState.setLong(key, clock.getTimestamp());
        return true;
    }

    @Override
    public boolean isDone() { return false; }

    @Override
    public boolean runWhilePaused() { return false; }
}
