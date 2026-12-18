package mllhild.factiondestroyer.sector;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.FactionAPI;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.impl.campaign.ids.Factions;
import org.apache.log4j.Logger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Limits on the number and size of NPC colonies. Fewer markets means fewer economy fleets, patrols,
 * trade routes and scripts, which is the main source of campaign lag in large modlists.
 * Player colonies and hidden markets are never touched.
 */
public final class ColonyLimits {

    private static final Logger log = Logger.getLogger(ColonyLimits.class);

    /** Smallest first; ties broken by fewest industries, so the least important colonies go first. */
    private static final Comparator<MarketAPI> LEAST_VALUABLE_FIRST =
            Comparator.comparingInt(MarketAPI::getSize)
                    .thenComparingInt(m -> m.getIndustries().size());

    private ColonyLimits() {}

    /** Shrinks colonies above {@code sizeMax} and removes colonies below {@code sizeMin}. */
    public static void applySizeLimits(int sizeMin, int sizeMax, boolean deleteEntities) {
        for (MarketAPI market : MarketRemover.getModifiableMarkets()) {
            if (market.getSize() < sizeMin) {
                MarketRemover.remove(market, deleteEntities);
            } else if (market.getSize() > sizeMax) {
                log.info("Faction Destroyer: shrinking " + market.getName() + " from " + market.getSize() + " to " + sizeMax);
                market.setSize(sizeMax);
            }
        }
    }

    /** Every faction except pirates and independents keeps at most {@code maxCount} colonies. */
    public static void applyPerFactionLimit(int maxCount, boolean deleteEntities) {
        if (maxCount < 1) return;
        for (FactionAPI faction : Global.getSector().getAllFactions()) {
            String id = faction.getId();
            if (Factions.INDEPENDENT.equals(id) || Factions.PIRATES.equals(id)) continue;
            if (faction.isPlayerFaction()) continue;

            List<MarketAPI> markets = new ArrayList<>();
            for (MarketAPI market : MarketRemover.getModifiableMarkets()) {
                if (id.equals(market.getFactionId())) markets.add(market);
            }
            removeSmallest(markets, maxCount, deleteEntities);
        }
    }

    /**
     * At most {@code maxCount} NPC colonies in the whole sector. Values below 1 disable the limit.
     * With {@code notify}, each removal is announced with an in-universe reason.
     */
    public static void applyTotalLimit(int maxCount, boolean deleteEntities, boolean notify) {
        if (maxCount < 1) return;
        List<MarketAPI> markets = MarketRemover.getModifiableMarkets();
        int toRemove = markets.size() - maxCount;
        if (toRemove <= 0) return;
        markets.sort(LEAST_VALUABLE_FIRST);
        for (int i = 0; i < toRemove; i++) {
            MarketAPI market = markets.get(i);
            String reason = notify ? ColonyCapNotices.reasonFor(market) : null;
            MarketRemover.remove(market, deleteEntities);
            if (notify) ColonyCapNotices.notify(market, reason);
        }
    }

    private static void removeSmallest(List<MarketAPI> markets, int keep, boolean deleteEntities) {
        int toRemove = markets.size() - keep;
        if (toRemove <= 0) return;
        markets.sort(LEAST_VALUABLE_FIRST);
        for (int i = 0; i < toRemove; i++) {
            MarketRemover.remove(markets.get(i), deleteEntities);
        }
    }
}
