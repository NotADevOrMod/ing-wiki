# Changelog

## 1.1.0

**Added**
- Drag and drop import: drag a `.aegiswiki` file onto the wiki screen to add its articles. The result shows at the bottom of the screen.
- `.aegiswiki` packs: zip files with a `pack.txt` manifest and articles under `articles/`. They are validated before use, never unpacked to disk, and size-limited (5 MB per pack, 300 files, 128 KB per article).
- Imported packs are kept in `config/aegis-wiki/imports/`. Importing a file with the same name updates it, and deleting the file removes it. Packs copied into that folder by hand load too.
- 35 new built-in In-Game articles (37 in total): hunger, food, light, spawning, enchanting, anvils, XP, beacons, the Nether, piglins, villagers, brewing, redstone, farming, breeding, fuel, tools, armor, combat, ores, falling and drowning, sleeping, raids, mobs, the Warden, the Wither, the Ender Dragon, strongholds, netherite, fishing, bees, F3 shortcuts and inventory shortcuts.
- Load order is now: built-in, then imported packs, then your own files. A later article with the same id replaces an earlier one.

**Changed**
- The bottom line of the browse view shows import results, then paging and skipped-file counts, then a drag hint.

**Checked against**
- Minecraft 26.3, Fabric Loader 0.19.5, Fabric API 0.156.1+26.3, Loom 1.17-SNAPSHOT, Java 25.
- 1.0.0-alpha compiled and ran on 26.3 (reported by the maintainer).
- The Minecraft-free code (parsing, search, layout, recents, pack import) passed 98 automated checks here.
- The drag-and-drop hook (`onFilesDrop`) has not been run in game yet. If dropping does nothing, copy the file into `config/aegis-wiki/imports/` and report it.
- All built-in In-Game articles are unverified for 26.3 on purpose. They show a "Not verified" note until `verified: 26.3` is set.

## 1.0.0-alpha

First alpha of the AEGIS Wiki. Wiki only: no evidence capture or punishment templates yet.

**Added**
- Wiki screen opened with a keybind (default M, rebindable under Controls).
- Search across both tabs, a Recent row (last two articles opened) and two tabs: BendersMC and In-Game.
- Long articles with row-by-row scrolling (mouse wheel, Up/Down buttons).
- Article blocks: headings, paragraphs, bullets, callouts, tables and timelines.
- Version note on In-Game articles: verified, may be outdated, or not verified for the running game version.
- "Open on wiki" button on articles that have a source link (goes through the game's own link confirmation).
- Built-in articles: Villager daily schedule, Day and night cycle, plus two clearly marked BendersMC samples.
- Your own articles are read from `config/aegis-wiki/benders` and `config/aegis-wiki/ingame` every time the screen opens.

**Not in this alpha**
- Item icons inside articles (planned for 1.1 once the drawing call is confirmed on this version).
- Sending a snippet to the chat bar.
- Importing from other wikis.

**Checked against**
- Minecraft 26.3, Fabric Loader 0.19.5, Fabric API 0.156.1+26.3, Loom 1.17-SNAPSHOT, Java 25.
- The Minecraft-free code (article parsing, search, layout, recents) was compiled and run through 42 automated checks.
- The screen and entrypoint code has NOT been compiled against Minecraft yet. The first GitHub Actions build is the first real compile. See README, "If the build fails".
- Both built-in In-Game articles are unverified for 26.3 on purpose; confirm them on the wiki, then fill in `verified: 26.3`.
