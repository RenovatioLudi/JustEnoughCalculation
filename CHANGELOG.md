# Changelog

## 0.2.3
- The help panel no longer has amounts and the amount field showing through it (1.20.1 and 1.21.1).
- A shaped crafting recipe sent to the calculator lists its inputs column by column, as in GT New Horizons.
- An item label counts towards a tag label whatever its damage, as a worn tool did with GTNH's ore dictionary.
- The fluid picker lists lava before water, as in GT New Horizons.

## 0.2.2
- On Windows, exporting a group with `:` or `?` in its name no longer closes the game, as it did in 0.1.0 and 0.2.0. The
  error goes to the log, although chat still says the group was exported.
- Export files are named after their group again. 0.2.1 renamed some, which let two groups overwrite each other's export.
- Deleting a group is saved with your next recipe change or when you leave the world, as in GT New Horizons, and the new
  recipe screen goes back to the first group.
- Removed 0.2.1's change for doubled screen listeners on Fabric: there were none.

## 0.2.1
- Deleting a recipe group now saves immediately and clears the active group selection when it was removed.
- Group file names are sanitized so characters that are invalid in file paths cannot break saving.
- Guarded against duplicate screen listeners on Fabric.

## 0.2.0
- With NEI Rewrite 1.5.0 or newer, a recipe sent to the calculator lists GregTech's circuits and molds with no amount, as in GT New Horizons, and never counts them. Kept fluids (shown as 0mB) and a Create deployer's kept tool are treated the same way.
- Recipes from NTM's press and casting pages list the stamp, mold and basin with no amount too. This needs no NEI Rewrite.
- With NEI Rewrite 1.5.0 or newer, clicks on NEI's windows or its subsets menu no longer reach the calculator underneath,
  and an open window keeps the keys.
- Each jar now loads only on the Minecraft version it is built for.
- The 26.4 NeoForge jar needs NeoForge 26.4.0.9-beta or newer.
- Fixed a crash on newer NeoForge 26.4 builds (seen on 26.4.0.34) when JEI's or NEI's recipe or uses key has a modifier
  such as Ctrl. 0.1.0 has this crash too.

## 0.1.0
- First version, ported from GT New Horizons' Just Enough Calculation 1.7.10-4.9.
