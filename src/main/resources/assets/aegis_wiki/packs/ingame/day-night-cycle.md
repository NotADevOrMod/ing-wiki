---
id: day-night-cycle
title: Day and night cycle
tab: ingame
tags: time, day, night, ticks, noon, midnight, sunset, mobs
verified:
source: Minecraft Wiki | https://minecraft.wiki/w/Daylight_cycle
---
# Overview
One full day lasts 24,000 ticks, which is 20 real minutes at normal game speed. Tick 0 is sunrise and shows as 6:00 AM on the in-game clock.

> These values have not been checked against this game version yet. Confirm them on the wiki page before relying on them.

# A day at a glance
::timeline 24000
Day | 0 | 12000
Sunset | 12000 | 13000
Night | 13000 | 23000
Sunrise | 23000 | 24000
::end

::table
Tick | Clock | What happens
0 | 6:00 AM | A new day begins.
6000 | 12:00 PM | Noon, the sun is at its highest.
12000 | 6:00 PM | Sunset begins and the sky starts to darken.
13000 | 7:00 PM | Night. Hostile mobs can spawn on the surface.
18000 | 12:00 AM | Midnight, the darkest point.
23000 | 5:00 AM | Sunrise begins.
::end

# Useful commands
- /time set day sets the time to tick 1000.
- /time set noon sets the time to tick 6000.
- /time set night sets the time to tick 13000.
