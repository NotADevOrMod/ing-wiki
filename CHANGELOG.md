# Changelog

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
