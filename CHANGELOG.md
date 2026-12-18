# Changelog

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
