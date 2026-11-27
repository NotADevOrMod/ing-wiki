---
id: redstone-basics
title: Redstone basics
tab: ingame
tags: redstone, repeater, comparator, piston, observer, power, signal
verified:
source: Minecraft Wiki | https://minecraft.wiki/w/Redstone_circuits
---
# Signal strength
Redstone power has a strength from 0 to 15. Dust carries a signal about 15 blocks before it fades out, and a repeater boosts it back to full.

::table
Component | What it does
Redstone dust | Carries a signal, weakening by 1 per block.
Repeater | Refreshes a signal, and adds a delay of 1 to 4 redstone ticks.
Comparator | Compares or subtracts signals, and reads how full a container is.
Observer | Gives a short pulse when the block it faces changes.
Piston | Pushes up to 12 blocks.
Sticky piston | Pushes and also pulls one block back.
Redstone torch | Inverts a signal, and powers the block it sits on.
Hopper | Moves items between containers.
::end

# Timing
One redstone tick is 2 game ticks, which is 0.1 seconds. Almost all circuit timing is measured in redstone ticks.

# Good habits
- Build and test circuits in a creative world before putting them in survival.
- Leave a gap or use a solid block to stop dust from connecting where you do not want it to.
- Check the wiki for quirks, since some redstone behaviour differs between Java and Bedrock.
