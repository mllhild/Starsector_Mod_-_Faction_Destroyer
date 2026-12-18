# Faction Destroyer (Starsector 0.98.5a)

Remove, weaken or merge factions, vanilla and modded, when you start a new game, and cap how many
NPC colonies exist so large modlists stay playable.

Requires [LunaLib](https://github.com/Lukas22041/LunaLib) (which requires LazyLib).

## What it does

All options are in the LunaLib settings menu (press **F2** on the title screen or in the campaign).
Faction and colony changes are applied **once, when a new game starts**.

| Tab | Option | Effect |
|---|---|---|
| Vanilla | per faction | `destroy`, `decimate`, `become Pirate`, `become Independent`, or `nothing`. |
| ModFactions | four lists | Comma separated faction ids for each action. All faction ids are written to `starsector.log` on a new game (search `faction ids in this game`). |
| General | Removed colonies | `leave ruins` (planet stays, can be colonized again) or `delete planet or station`. |
| General | Hide destroyed factions | Hides destroyed factions in the intel tab (pirates / Path stay visible while they can revive). |
| General | Remove leftover objects / relays | Cleans up stations and (optionally) relays and buoys of destroyed factions; fixes orbits around deleted planets. |
| General | End starting commission | Ends a commission the player starts with. Commissions, bounties and contacts of removed factions always end. |
| ColonySettings | size and count limits | Shrink large colonies, remove small ones, cap per faction and for the whole sector. |
| ColonySettings | Colony cap interval | The sector-wide cap is re-checked every N days (default 182) with an in-universe notification per lost colony. |
| Setup | Pass 1 / Pass 2 | Run the setup before the first simulated months, on the finished sector, or both. |
| Revival | Enable revival and tuning | Pirate and Luddic Path base spawning tied to their supporters (see below). |
| Story | Questlines / Gate access | Mark vanilla questlines as completed when their factions are gone; how the player gets the Janus Device. |
| Tech | Lock mod tech / Share vanilla tech | Keep each mod's ships, weapons, fighters and hullmods inside its own factions. |
| Debug | Log accessibility | Writes every colony's accessibility modifiers to `starsector.log` (search `FD-ACCESS`). |

What each action does:

- **destroy**: despawns the faction's fleets, removes its colonies and stations, and hands any leftover objects (comm relays, buoys) to `neutral`.
- **decimate**: despawns half of its fleets and lowers the CR of the rest; its colonies lose 1 size (down to 3), get -5 stability and have their industries disrupted for 120 days.
- **become Pirate / Independent**: hands all fleets, colonies and objects to that faction. The receiving faction keeps its own relationships.

Player colonies and hidden markets are never touched.

**Pirate and Luddic Path revival.** Pirates keep spawning hidden bases while the independents exist (unless the
player is at least Friendly with them) or while any pirate-friendly faction exists (mod factions that are favorable
towards the pirates at game start, make pirate bases, or are listed in the settings). The Luddic Path keeps spawning
bases while the Luddic Church, the Knights of Ludd, a mod faction with "ludd" in its id, or a listed faction exists.
Each time a supporter dies, or an independent colony is lost, a few bases are spawned and the
`minPirateBases`/`maxPirateBases` (`minLPBases`/`maxLPBases`) limits grow. With no supporter left the limits are 0.

**Story.** In `auto` mode a questline is marked completed when one of its factions was destroyed or handed over:
Galatia Academy (Hegemony, Tri-Tachyon, Persean League, Luddic Path, pirates, independents, or the Academy is gone),
Luddic Church (Church, Knights, Path), Sindrian Diktat (Diktat, Lion's Guard). Rewards are not handed out, except that
skipping Galatia grants Transverse Jump, Gravitic Scan, gate scanning and the Janus Device, and adds an intel lead to
the Onslaught Mk.I at its usual place.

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
    FDState.java                    what the mod remembers in a save (plain values only)
    sector/FactionActions.java      destroy / decimate / transfer a faction
    sector/MarketRemover.java       removes a colony (ruins or delete)
    sector/ClutterCleaner.java      leftover objects and orbits
    sector/ColonyLimits.java        colony size and count limits
    sector/ColonyCapNotices.java    in-universe messages for the colony cap
    sector/BaseRevival.java         pirate / Luddic Path revival and base limits
    sector/PlayerTies.java          commissions, bounties, contacts
    sector/SectorMonitorScript.java recurring checks (monthly revival, colony cap, Janus Device)
    sector/AccessibilityReport.java accessibility debug log
    story/                          questline skipping, gate access, Onslaught Mk.I lead
    techrestriction/                tech ownership, blueprint lock (active, optional);
                                    player refit validator (experimental, not registered)
docs/SUGGESTIONS.md                 ideas, known gaps and notes on lag and accessibility
```

## Building

Open the folder in IntelliJ IDEA with the mod placed in `Starsector/mods/`, then use **Build > Build Artifacts > Create .jar**.
The project expects Java 17 and the jars in `../../starsector-core` and `../LunaLib/jars`.
More setup help: https://starsector.wiki.gg/wiki/IntelliJ_IDEA_Setup

## Releasing

Push a git tag (for example `1.1.0`). The GitHub workflow in `.github/workflows` zips the mod and attaches it to a release.
