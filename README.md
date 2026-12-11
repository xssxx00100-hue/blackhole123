# Black Hole (Fabric 1.21.1) - no Fabric API needed

Final file: blackhole-1.21.1-java.jar  (put it in .minecraft/mods; only Fabric Loader is required)

## Get the jar without installing anything (GitHub Actions)
1. Make a free GitHub account, create a new repository.
2. Upload ALL files of this folder (including the hidden .github folder).
3. Open the repo's "Actions" tab -> the "build" run -> "Artifacts" -> download blackhole-1.21.1-java.
4. Unzip it, you get blackhole-1.21.1-java.jar.
If the build fails, open the failed step and send the red error lines.

## Or build on your PC
Java 21, then in this folder:  ./gradlew build   (Windows: gradlew.bat build)
The jar appears in build/libs/.

## Use
/give @s blackhole:black_hole_summoner      (or craft: obsidian + ender eyes around a nether star)
Right click it: cutscene, then the black hole teleports in ~110 blocks away.
/give @s blackhole:black_hole               (static black hole, harmless, for testing)

## Tweak: src/main/java/com/blackhole/BlackHoleMod.java  ("tuning" block)
DURATION_TICKS (24000 = 1 Minecraft day), END_RADIUS, SPAWN_DISTANCE, SWALLOW_TERRAIN (false = never removes blocks).

## Music
assets/blackhole/sounds/wither_storm_theme.ogg is an ORIGINAL ominous track made for this mod.
To use the real Wither Storm theme, replace that file with your own .ogg of the same name before building.
