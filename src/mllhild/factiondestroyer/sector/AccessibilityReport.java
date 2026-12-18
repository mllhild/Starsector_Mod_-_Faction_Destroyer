package mllhild.factiondestroyer.sector;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.combat.MutableStat.StatMod;
import com.fs.starfarer.api.combat.StatBonus;
import com.fs.starfarer.api.util.Misc;
import org.apache.log4j.Logger;

import java.util.Map;

/**
 * Debug helper for the "colonies far from the core have lower accessibility" question.
 * Writes every accessibility modifier of every market to starsector.log, so the source of a penalty
 * (its id and description) can be read directly instead of guessed.
 * Enable with the "logAccessibility" LunaLib setting, then search the log for "FD-ACCESS".
 */
public final class AccessibilityReport {

    private static final Logger log = Logger.getLogger(AccessibilityReport.class);

    private AccessibilityReport() {}

    public static void logAll() {
        for (MarketAPI market : Global.getSector().getEconomy().getMarketsCopy()) {
            logMarket(market);
        }
    }

    public static void logMarket(MarketAPI market) {
        StatBonus access = market.getAccessibilityMod();
        float total = access.computeEffective(0f);
        float distLY = market.getPrimaryEntity() == null ? -1f
                : Misc.getDistanceLY(market.getLocationInHyperspace(), new org.lwjgl.util.vector.Vector2f(0f, 0f));

        StringBuilder sb = new StringBuilder();
        sb.append("FD-ACCESS ").append(market.getName())
                .append(" [").append(market.getFactionId()).append(", size ").append(market.getSize())
                .append(", ").append(String.format("%.1f", distLY)).append(" LY from sector center")
                .append("] total=").append(Math.round(total * 100f)).append("%");
        append(sb, "flat", access.getFlatBonuses());
        append(sb, "percent", access.getPercentBonuses());
        append(sb, "mult", access.getMultBonuses());
        log.info(sb.toString());
    }

    private static void append(StringBuilder sb, String type, Map<String, StatMod> mods) {
        for (Map.Entry<String, StatMod> e : mods.entrySet()) {
            StatMod mod = e.getValue();
            sb.append("\n    ").append(type).append(" ").append(e.getKey())
                    .append(" = ").append(mod.getValue())
                    .append(mod.getDesc() != null ? "  (" + mod.getDesc() + ")" : "");
        }
    }
}
