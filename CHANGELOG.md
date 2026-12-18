# Changelog

## 1.2.0
Implements the accepted suggestions from issue #2.
- New: pirate and Luddic Path revival. Pirates keep spawning bases while the independents or a pirate-friendly faction exist; the Path while a Luddic faction exists. Each supporter lost spawns extra bases and raises the base limits; with no supporters left the limits drop to 0.
- New: the sector-wide colony limit now runs every half year (configurable) instead of on every load, with an in-universe notification for each lost colony.
- New: setup runs in two passes (before the first months, and on the finished sector), each switchable in LunaLib.
- New: leftover objects of destroyed factions are removed; moons, jump points and gates that orbited a deleted planet get a new orbit.
- New: vanilla questlines are marked completed when their factions are removed (or always / never). Skipping the Galatia line grants Transverse Jump, Gravitic Scan and the Janus Device (at game start or found 30 to 90 days in), and points the player to the Onslaught Mk.I.
- New: commissions, bounties and contacts tied to removed factions are ended; optional end of the starting commission.
- New: optional lock that keeps each mod's tech in its own factions' blueprints. Vanilla tech lists are built at runtime.

## 1.1.0
- Updated for Starsector 0.98.5a.
- New: mod factions can be destroyed, decimated or turned pirate / independent by id.
- New: "Removed colonies" option. Default is now to leave planets as ruins that can be colonized again; the old behaviour (deleting the planet or station) is still available.
- New: destroyed factions can be hidden from the intel tab.
- New: accessibility debug log (search starsector.log for FD-ACCESS).
- New: all faction ids are written to starsector.log on a new game.
- Fix: player colonies and hidden markets could be removed by the colony count and size limits.
- Fix: destroying a faction made the pirates copy that faction's relationships.
- Fix: "Min colony size" left planets behind with a broken market.
- Fix: the Persean League was looked up under the wrong id.
- Fix: setup ran its settings twice on a new game.
- Fix: a missing LunaLib setting no longer crashes the game on load.
- Cleanup: removed the duplicate "Faction Destroyer" folder, template leftovers and empty classes; code reorganized into packages.

## 1.0.0
- First release.
