# An Extra Touch

[![CurseForge downloads](https://cf.way2muchnoise.eu/1899384.svg)](https://www.curseforge.com/minecraft/mc-mods/an-extra-touch-modern)

A port of [An Extra Touch](https://github.com/AngelicIndustries/AnExtraTouch), Angelic Industries' 1.7.10 mod of small
effects and sounds, to Minecraft 1.20.1 (Forge, Fabric) and 1.21.1, 26.1.2, 26.2, 26.3 and 26.4 (NeoForge, Fabric).
Not made or endorsed by Angelic Industries.

Much of the original brought newer Minecraft's touches back to 1.7.10, and modern mods already cover those. This port
has the rest.

## What it does
- Animals and players drip for a while after leaving water or standing in the rain.
- Water next to lava, or a lit furnace under water, gives off steam. Lava sometimes spits out a jet of flame.
- Waterfalls roar where they pour into water.
- Waves roll in at ocean shores and break with a splash and a sound. On full moon nights they glow, which the original's
  code asks for, though it didn't show in our 1.7.10 test (`waveFullMoonGlow=false` turns it off).
- Thunder plays from six other recordings.
- The camera shakes while you fall and when you land, and on some loud sounds such as the Wither's.
- Thrown potions, eggs, snowballs and ender pearls have a throwing sound instead of the bow's.
- Taking a screenshot makes a sound.
- With NEI Rewrite 1.5.0 or newer: sounds for adding and removing bookmarks, scrolling its lists and recipes, and
  giving, copying and deleting items, plus a heart that beats on a new bookmark.
- Off by default: grass and flowers wear down when walked through often enough, and a dead mob vanishes with a puff
  sound.

## Settings
Use the mod list's config button (NeoForge and Forge), or bind "Open settings" under Controls > An Extra Touch. The
file is `config/anextratouch.properties`, with the original's names and defaults. Lists can only be edited in the file.

Where another installed mod already has an effect, this one stays off: steam, lava jets and the waterfall sound with
Dynamic Surroundings (or its Rebirth fork), waves with Coastal Waves, thunder with
ImmersiveThunder. `yieldToOtherMods=false` turns them on anyway.

Trampling is decided by the server, so the server needs the mod for it. Everything else works with the mod on the
client only.

## Building
`tools/build.sh all` builds every version. The jars to test land in `dist/dev/`. `tools/build.sh 26.2` builds one.
The script runs Gradle offline, so on a fresh machine first run `python3 tools/sync.py <version>` and then
`./gradlew build` in `Versions/<version>`.

## License
GPL-3.0 (see COPYING). The sounds have their own terms, and two of the waterfall recordings may not be used
commercially. See THIRD_PARTY_NOTICES.md.
