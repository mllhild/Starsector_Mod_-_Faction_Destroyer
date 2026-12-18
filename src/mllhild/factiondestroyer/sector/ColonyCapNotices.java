package mllhild.factiondestroyer.sector;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.impl.campaign.intel.MessageIntel;
import com.fs.starfarer.api.util.Misc;

import java.util.Random;

/**
 * In-universe explanations shown when the "Max colonies in sector" limit removes a colony.
 * {@code %s} is replaced by the colony name.
 */
public final class ColonyCapNotices {

    private static final String[] REASONS = {
            "%s went dark after the license for its central fusion generator expired. The Domain-era DRM did the rest.",
            "Antimatter from a non-Sindrian vendor caused a catastrophic accident at %s's spaceport. Without imports, the colony starved. Always buy Sindrian Fuel!",
            "A nanoforge at %s was 'improved' by an enthusiastic junior engineer. Evacuation is complete; the grey goo is contained. Probably.",
            "%s's administrator sold the atmosphere processors to a passing pirate fleet for a very good price. The colonists did not agree.",
            "A misfiled shipping manifest sent %s's entire food supply to a Luddic shrine three systems away. The shrine is very well fed.",
            "%s was abandoned after its AI core was caught running a betting pool on the colonists' life expectancy.",
            "A Persean League tax audit of %s found the colony itself to be an undeclared asset. It has been liquidated.",
            "%s failed its Hegemony safety inspection so badly that the inspectors left and declared the whole world a hazard zone.",
            "Tri-Tachyon bought %s's debt, then the colony, then the colonists' contracts. The planet is now a 'strategic reserve'.",
            "A swarm of salvage drones mistook %s for a derelict and recycled it. The paperwork is still being processed.",
            "The last hauler to %s was eaten by a hyperspace storm. So was the one after it. Nobody volunteered for a third.",
            "A Luddic preacher convinced everyone on %s that the Lord would provide. The colony is now a very quiet monastery with no one in it.",
    };

    private static final Random random = new Random();

    private ColonyCapNotices() {}

    public static String reasonFor(MarketAPI market) {
        return String.format(REASONS[random.nextInt(REASONS.length)], market.getName());
    }

    public static void notify(MarketAPI market, String reason) {
        MessageIntel intel = new MessageIntel("Colony lost: " + market.getName(), Misc.getNegativeHighlightColor());
        intel.addLine(reason, Misc.getTextColor());
        intel.setIcon(Global.getSettings().getSpriteName("intel", "red_planet"));
        Global.getSector().getCampaignUI().addMessage(intel);
    }
}
