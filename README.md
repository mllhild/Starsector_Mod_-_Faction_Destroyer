# Faction Destroyer (Starsector 0.98.5a)

Remove, weaken or merge factions, vanilla and modded, when you start a new game, and cap how many
NPC colonies exist so large modlists stay playable.

Requires [LunaLib](https://github.com/Lukas22041/LunaLib) (which requires LazyLib).

## What it does

All options are in the LunaLib settings menu (press **F2** on the title screen or in the campaign).
Faction and colony changes are applied **once, when a new game starts**.

| Option | Effect |
|---|---|
| Vanilla factions | Per faction: `destroy`, `decimate`, `become Pirate`, `become Independent`, or `nothing`. |
| Mod factions | Comma separated faction ids for each of the same four actions. The ids of every faction in your game are written to `starsector.log` when a new game starts (search for `faction ids in this game`). |
| Removed colonies | `leave ruins` (planet stays and can be colonized again) or `delete planet or station` (the object disappears, like version 1.0). |
| Hide destroyed factions | Hides destroyed factions from the intel tab. |
| Max colony size / Min colony size | Shrinks colonies above the max, removes colonies below the min. |
| Max colonies per faction | Removes each faction's smallest colonies above this number (pirates and independents exempt). |
| Max colonies in sector | Total cap on NPC colonies, checked on every load. `-1` disables it. |
| Log accessibility | Writes every colony's accessibility modifiers to `starsector.log` on load (search for `FD-ACCESS`). |

What each action does:

- **destroy**: despawns the faction's fleets, removes its colonies and stations, and hands any leftover objects (comm relays, buoys) to `neutral`.
- **decimate**: despawns half of its fleets and lowers the CR of the rest; its colonies lose 1 size (down to 3), get -5 stability and have their industries disrupted for 120 days.
- **become Pirate / Independent**: hands all fleets, colonies and objects to that faction. The receiving faction keeps its own relationships.

Player colonies and hidden markets are never touched.

## Project layout

```
mod_info.json                       mod definition (id, version, game version, jar, plugin)
mllhild_factiondestroyer.version    Version Checker file
data/config/LunaSettings.csv        the in-game settings menu
data/config/version/                points Version Checker at the .version file
data/hullmods/hull_mods.csv         (experimental, commented out) faction lock hullmod
graphics/                           icons
jars/FactionDestroyer.jar           compiled code that the game loads
src/mllhild/factiondestroyer/
    FactionDestroyerModPlugin.java  entry point: runs the setup on a new game
    FDSettings.java                 reads LunaLib settings with safe defaults
    sector/FactionActions.java      destroy / decimate / transfer a faction
    sector/MarketRemover.java       removes a colony (ruins or delete)
    sector/ColonyLimits.java        colony size and count limits
    sector/AccessibilityReport.java accessibility debug log
    techrestriction/                EXPERIMENTAL, not active: faction-locked weapons and hullmods
docs/SUGGESTIONS.md                 ideas, known gaps and notes on lag and accessibility
```

## Building

Open the folder in IntelliJ IDEA with the mod placed in `Starsector/mods/`, then use **Build > Build Artifacts > Create .jar**.
The project expects Java 17 and the jars in `../../starsector-core` and `../LunaLib/jars`.
More setup help: https://starsector.wiki.gg/wiki/IntelliJ_IDEA_Setup

## Releasing

Push a git tag (for example `1.1.0`). The GitHub workflow in `.github/workflows` zips the mod and attaches it to a release.
