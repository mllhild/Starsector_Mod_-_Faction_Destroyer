package mllhild.factiondestroyer.sector;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.FactionAPI;
import com.fs.starfarer.api.campaign.comm.IntelInfoPlugin;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.impl.campaign.intel.BaseIntelPlugin;
import com.fs.starfarer.api.impl.campaign.intel.FactionCommissionIntel;
import com.fs.starfarer.api.impl.campaign.intel.PersonBountyIntel;
import com.fs.starfarer.api.impl.campaign.intel.SystemBountyIntel;
import com.fs.starfarer.api.impl.campaign.intel.contacts.ContactIntel;
import com.fs.starfarer.api.util.Misc;
import org.apache.log4j.Logger;

import java.util.ArrayList;
import java.util.Collection;

/**
 * Cleans up the player's ties to removed factions: commissions, bounties and contacts.
 */
public final class PlayerTies {

    private static final Logger log = Logger.getLogger(PlayerTies.class);

    private PlayerTies() {}

    /**
     * @param removedFactions factions that were destroyed or handed over
     * @param endAnyCommission also end a commission with a faction that still exists (starting commission)
     */
    public static void clean(Collection<String> removedFactions, boolean endAnyCommission) {
        FactionCommissionIntel commission = Misc.getCommissionIntel();
        if (commission != null && commission.getFaction() != null) {
            String id = commission.getFaction().getId();
            if (endAnyCommission || removedFactions.contains(id)) {
                log.info("Faction Destroyer: ending commission with " + id);
                commission.endMission();
            }
        }

        for (IntelInfoPlugin intel : new ArrayList<>(Global.getSector().getIntelManager().getIntel())) {
            if (!(intel instanceof BaseIntelPlugin)) continue;
            BaseIntelPlugin base = (BaseIntelPlugin) intel;
            if (base.isEnded() || base.isEnding()) continue;

            if (intel instanceof SystemBountyIntel || intel instanceof PersonBountyIntel) {
                FactionAPI faction = intel.getFactionForUIColors();
                if (faction != null && removedFactions.contains(faction.getId())) {
                    log.info("Faction Destroyer: ending bounty " + intel.getClass().getSimpleName() + " of " + faction.getId());
                    base.endImmediately();
                }
            } else if (intel instanceof ContactIntel) {
                PersonAPI person = ((ContactIntel) intel).getPerson();
                if (person == null) continue;
                MarketAPI market = person.getMarket();
                boolean factionGone = person.getFaction() != null && removedFactions.contains(person.getFaction().getId());
                boolean marketGone = market != null && !market.isInEconomy();
                if (factionGone || marketGone) {
                    log.info("Faction Destroyer: removing contact " + person.getNameString());
                    ((ContactIntel) intel).loseContact(null);
                }
            }
        }
    }
}
