# Suggestions and things that may have been overlooked

Notes written while cleaning up the mod for 0.98.5a. Everything marked "checked" was verified against the
0.98.5a-RC8 API source (the community API docs build). Everything else is a suggestion and has not been
tested in game.

## Status (version 1.2.0, issue #2)

- **Implemented:** base spawners and pirate / Luddic Path revival (1.1), colony cap every half year with
  notifications (1.2), two setup passes (1.3), system clutter (1.5), quests and story content (2.1), commissions,
  bounties and contacts (2.2), faction tech rework (2.6).
- **Rejected:** lowering colony size instead of removing colonies (1.4); Nexerelin "random sector" support (1.6) is
  postponed.
- **Still open from this list:** 2.3 (automatic faction list in the menu), 2.4 / 2.5 (fleet conversion and
  inherited diplomacy options), section 3 (accessibility, waiting on an `FD-ACCESS` log), section 4.

**New notes from implementing 1.2.0**
- Skipping a questline does not hand out its rewards (Executor, Kinetic Blasters, etc. from the Diktat line). Only
  what the rest of the game depends on is granted: Transverse Jump, Gravitic Scan, gate access, and a lead to the
  Onslaught Mk.I. Nexerelin's quest skip goes further (it moves Galatia NPCs and gives rewards); worth looking at if
  players ask for it.
- The questline memory flags come from the vanilla mission code and Nexerelin's quest skip data. Vanilla can rename
  them in a patch, so re-check them after game updates.
- The tech lock decides which mod "owns" a faction from the mod that supplies most of its known hulls. Mods that
  replace vanilla specs may show up as owners of vanilla items; check the log lines `lost N foreign blueprints`.
- The player-fleet refit validator is rewritten to use factions' known blueprints but is still not registered,
  because the refit screen keeps its own copy of the ship while open (see the comment in `RefitTabListener`).

---

## 1. Lag: crowded sector, too many colonies and fleets

**What the mod already does:** caps colony count per faction and in total, removes small colonies, removes factions.

**Things that may have been overlooked**

1. **Factions you destroy can come back through spawners that don't need colonies.** (checked)
   - `PirateBaseManager` and `LuddicPathBaseManager` keep spawning pirate and Pather bases (and their raider
     fleets) on their own schedule, even if every pirate / Pather colony is gone. If you destroy the pirates or
     the Path, also remove those managers from `Global.getSector().getScripts()` / `getIntelManager()`, or set the
     game settings `minPirateBases`/`maxPirateBases` and `minLPBases`/`maxLPBases` to 0 (a small `data/config/settings.json` in this mod would do it).
   - Disposable pirate fleets (`DisposablePirateFleetManager`) and mercenaries/scavengers spawn independently of colonies too.
   - Hostile Activity factors (Hegemony inspections, Tri-Tachyon, Diktat, Persean League, Luddic Church) mostly key off
     those factions' markets; worth a test game to confirm none fire after the faction is destroyed.
2. **"Max colonies in sector" runs on every load.** That keeps the cap, but it also silently deletes NPC colonies in an
   ongoing game (for example ones Nexerelin factions just founded). Consider running it on a timer instead
   (an `EveryFrameScript` checking once a month) and announcing removals in intel, so players see what happened.
3. **Run the setup earlier.** It currently runs in `onGameLoad(newGame=true)`, which is *after* the game simulated its
   first economy time pass with all the colonies still there. Moving faction removal into
   `onNewGameAfterEconomyLoad()` means the starting economy, patrols and trade fleets are generated without them.
   Test carefully: some mods add their markets in `onNewGameAfterEconomyLoad` themselves, so load order matters
   (a second pass in `onGameLoad` can catch late ones).
4. **Fleet count is mostly driven by market count and size.** Patrols, trade fleets and the economy route manager all
   scale with markets. Lowering *size* (e.g. max size 6) cuts fleets noticeably without removing colonies.
5. **Remove whole systems' clutter, not just markets.** In "delete" mode, the planet goes, but custom entities in
   orbit (stations without a market, comm relays, debris fields) stay. For pure performance, also deleting entities
   tagged with the destroyed faction would help.
6. **Nexerelin.** If Nexerelin is used, it has its own "random sector", "faction enabled" and "colony expansion"
   options that overlap heavily with this mod. Nexerelin can also re-spawn dead factions through rebellions and
   invasions. Decide whether to support it (detect with `Global.getSettings().getModManager().isModEnabled("nexerelin")`)
   or document the incompatibility.

## 2. Vanilla factions always present / roleplay room for mod factions

**What the mod already does:** destroy / decimate / merge any vanilla or mod faction, hide destroyed factions in intel.

**Things that may have been overlooked**

1. **Quests and story content.** Destroying Hegemony, Tri-Tachyon, the Diktat, the League or the Path breaks the main
   story / Galatia Academy questline (the settings warn about this). Key NPCs live on specific
   markets. A "keep quest-critical markets" toggle (a short list of market ids that are never removed) would make
   destruction safer.
2. **Commissions, bounties and contacts.** If the player starts with a commission (e.g. via a start option) in a
   faction that is then destroyed, the commission stays. Consider ending it with `Misc.getCommissionFactionId()` +
   the vanilla commission intel.
3. **Faction ids from mods.** The mod now logs every faction id on a new game so players can copy them into the
   "Mod Factions" settings. A nicer version would list the factions automatically, but LunaLib settings are read
   from CSV, so this would need a custom menu.
4. **"Become Pirate / Independent" keeps the original fleets.** Converted fleets keep their ships,
   so pirate fleets may end up flying Hegemony XIV ships. This may be what you want for roleplay; if not, despawn
   fleets instead of converting them.
5. **Relationships.** Version 1.0 copied the destroyed faction's relationships onto the pirates, so destroying the
   Hegemony made pirates friendly with whoever the Hegemony liked. That is removed now. If you *want* the new owner
   to inherit diplomacy, make it a separate option.
6. **Faction tech restriction (the `techrestriction` package).** This was unfinished and never switched on, so it is
   kept but inactive. Before enabling it:
   - `getWeaponFaction()` uses the weapon *manufacturer* ("Low Tech", "Midline", "High Tech", ...), while ships use
     their hull-id prefix, so the two will almost never match. Pick one approach (hull id prefix, or
     faction `knownWeapons`/`knownHullMods` from `FactionAPI.getKnownWeapons()`), which is far more reliable.
   - The lists in `VanillaContent` were written for 0.98a and should be regenerated from 0.98.5a's
     `weapon_data.csv` / `hull_mods.csv` (or built at runtime from specs that have no mod source).
   - Nothing registers `RefitTabListener` yet; register it with
     `Global.getSector().getListenerManager().addListener(new RefitTabListener(), true)` in `onGameLoad`.
   - An alternative that avoids editing variants: remove the blueprints from `FactionAPI.getKnownWeapons()` /
     `getKnownHullMods()` of other factions, so restricted gear simply never appears in markets or fleets.

## 3. Accessibility lower for colonies away from the core

**Checked in the 0.98.5a API source:** none of the accessibility modifiers in the public game code depend on distance
from the core worlds. The ones that exist are:

| Source (as shown in the colony tooltip) | Where | Notes |
|---|---|---|
| Spaceport / Megaport, Waystation, "No spaceport", "Colony size" | `Spaceport`, `Waystation`, `PopulationAndInfrastructure` | |
| High / low gravity | `HighGravity`, `LowGravity` conditions | |
| Free port, Established polity, Piracy respite | conditions | |
| Fleet logistics, Space operations, Hypercognition | admin / player skills | |
| Alpha core / items in spaceport | `Spaceport`, `ItemEffectsRepo` | |
| **Pirate activity** | `PirateActivity` condition from a nearby pirate base | see below |
| **Hostile activity** | `HostileActivity` condition (player colonies only) | |
| **Trade fleets lost** | `ShippingDisruption` condition | see below |
| Blockaded | `Blockaded` condition | |

Two of these hit colonies outside the core much harder, which would look like a hidden distance penalty:

1. **Pirate activity.** `PirateBaseManager.pickSystemForPirateBase()` never places bases in core systems
   (`theme_core_unpopulated` has weight 0, and systems with any market are skipped). So pirate bases, and the
   "Pirate activity" accessibility penalty they cause, only ever hit colonies outside the core. Removing core
   colonies does not change that.
2. **Trade fleets lost.** Trade fleets to a distant colony spend much longer in hyperspace, so more get destroyed.
   Each loss adds a temporary penalty (`ACCESS_PER_UNITS_LOST = 0.1` per market-size worth of cargo, lasting 120 days).
   With the core emptied, every route is long.

There may also be something in the obfuscated core (`starfarer_obf.jar`) that isn't in the API source.
**To find out for sure:** turn on the new "Log accessibility" setting, load a save, and search `starsector.log`
for `FD-ACCESS`. Each colony is listed with its distance from the sector center and every modifier id, value
and description. Compare a near and a far colony: whatever differs is the cause, named.

**If it turns out to be one of the above, possible fixes:**
- Pirate activity: lower `maxPirateBases` in settings, or (if pirates are destroyed) remove `PirateBaseManager`.
- Trade fleets lost: a small `BaseMarketConditionPlugin` that cancels or caps the `ShippingDisruption` penalty, or
  stronger escorts for trade fleets.
- Something hard-coded: counter it with a flat accessibility bonus applied by this mod
  (`market.getAccessibilityMod().modifyFlat("fd_access", value, "Faction Destroyer")`) for colonies outside the core,
  as an optional setting.

## 4. Code and project housekeeping

1. **Test in game.** The cleaned-up code compiles against the 0.98.5a-RC8 API, but it has not been run in game
   here. Start a new game with LunaLib + LazyLib and check `starsector.log` for lines starting with `Faction Destroyer`.
2. **Rebuild the jar in IntelliJ** once to be sure the committed `jars/FactionDestroyer.jar` matches your toolchain
   (it was built with Java 17 target, the same as the game).
3. **Check the game version string.** `mod_info.json` says `0.98.5a-RC8`. If a newer hotfix is out, update it
   (the launcher only warns, it doesn't block).
4. **Forum thread id.** `mllhild_factiondestroyer.version` has `"modThreadId": 0`; set it once there is a forum
   thread so Version Checker can link to it.
5. **Release zip.** `.github/workflows/blacklist.txt` decides what is left out of the release zip. `src/` and `docs/`
   are included; add `^src/` and `^docs/` if you want a smaller download.
6. **Changing settings mid-game.** Most options only apply to new games. If players ask for it, a "re-run now"
   button could be added with a LunaLib settings listener (`LunaSettings.addSettingsListener`), but removing
   factions mid-game is far more likely to break running quests and intel.
