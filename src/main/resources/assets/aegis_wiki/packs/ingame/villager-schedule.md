---
id: villager-schedule
title: Villager daily schedule
tab: ingame
tags: villager, schedule, trading, bell, bed, workstation, restock
verified:
source: Minecraft Wiki | https://minecraft.wiki/w/Villager
---
# Overview
Villagers follow a routine that repeats every 24,000-tick day. Knowing where a villager should be at each point of the day explains most of the "why is it not working?" problems.

> The tick boundaries below are the commonly cited values. They have not been checked against this game version yet, so confirm them on the wiki page before relying on them.

# The daily routine
::timeline 24000
Wake and wander | 0 | 2000
Work | 2000 | 9000
Gather at the bell | 9000 | 11000
Wind down | 11000 | 12000
Sleep | 12000 | 24000
::end

::table
Phase | Ticks | Clock | What the villager does
Wake and wander | 0 - 2000 | 6:00 AM - 8:00 AM | Gets up and moves around freely.
Work | 2000 - 9000 | 8:00 AM - 3:00 PM | Goes to its workstation. Restocking trades needs the villager to reach it.
Gather at the bell | 9000 - 11000 | 3:00 PM - 5:00 PM | Heads to the village meeting point to socialise.
Wind down | 11000 - 12000 | 5:00 PM - 6:00 PM | Free time before bed.
Sleep | 12000 - 24000 | 6:00 PM - 6:00 AM | Goes to its claimed bed.
::end

# Practical notes
- A villager can only restock at a workstation it can actually reach during the work window. A blocked or missing workstation means no restock.
- Villagers need an available bed to sleep. A bed that is missing or blocked leaves them unable to follow the night routine.
- The bell is the village meeting point, so the gathering phase happens around it.
- To test a schedule, /time set jumps the clock. Day is tick 1000, noon is 6000 and night is 13000.
