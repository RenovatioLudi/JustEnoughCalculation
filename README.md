# Just Enough Calculation

[![CurseForge downloads](https://cf.way2muchnoise.eu/1896139.svg)](https://www.curseforge.com/minecraft/mc-mods/just-enough-calculation-modern)

A port of GT New Horizons' copy of Just Enough Calculation (1.7.10-4.9) to Minecraft 1.20.1 (Forge, Fabric) and 1.21.1,
26.1.2, 26.2, 26.3 and 26.4 (NeoForge, Fabric). It works out what you need to craft something: the raw materials, the
extra outputs, the machines and the order of steps. It is client-side only and adds no items or blocks. Not affiliated
with the GTNH team.

## Guide
Type `/jeca craft` to open the crafting calculator, or `/jeca math` for the desk calculator. Each also has a key under
Controls > Just Enough Calculation. Both are unbound until you set them.

Add a recipe with the "new recipe" button at the top right. Fill its slots from your recipe viewer's item list or from
the label picker, or press the viewer's + button on a recipe to send it over. Save it, go back, put the item you want in
the top left slot and type how many.

With JEI (or NEI Rewrite) installed, the recipe and uses keys work on items in the calculator. FindIt's key works there
too if FindIt is installed. The calculator also works with no recipe viewer at all.

With NEI Rewrite 1.5.0 or newer, the inputs a recipe keeps, such as GregTech's circuits and molds, are listed with no
amount and never counted. NTM's stamps, molds and basins are treated the same way with JEI alone.

Recipes are stored in `config/JustEnoughCalculation/`. Files from the 1.7.10 mod can't be loaded.

## Differences from Just Enough Calculation 1.7.10-4.9
- The ore dictionary is now item tags, item metadata is the damage value, and NBT is data components (still NBT on 1.20.1).
- Fabric's fluid droplets are shown as mB.
- The inventory check also counts your off hand.
- The viewer's + button works on every recipe category, and the catalyst is the category's first crafting station.
- Clicking an empty spot with a label in your hand drops it. In the original it brings back the last item whose tooltip you saw.
- `/jeca state` prints "Server inactive." where the original shows a missing translation key.
- A suggestions popup that nothing in the original's code ever opens is left out, and so is its config file, whose options do
  nothing.
- Item, fluid and example pictures use the modern textures.

## Building
`tools/build.sh all` builds every version. The jars to test land in `dist/dev/`. `tools/build.sh 26.2` builds one.

License: GPL-3.0, the same as GTNH's copy.
