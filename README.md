# AEGIS Wiki

A small client-side Fabric mod for Minecraft Java 26.3. Press a key in game to open a searchable
mini-wiki with two tabs: **BendersMC** (your own advice and rule explanations) and **In-Game**
(practical Minecraft reference, such as the villager daily schedule).

It is a reader only. It does not send chat, press keys, read other players or connect to the internet.

## Build

Push the repo to GitHub. The `build` workflow compiles it with Java 25 and Gradle 9.5.1 and uploads
the jar as an artifact named `aegis-wiki`. No secrets or tokens are involved.

If you already have a working workflow in `aegis-afk-tracker`, you can copy that one instead.

## Using it

- Press **M** (rebind under Controls, "Open Wiki") to open the screen.
- Type to search both tabs, or click a tab to browse it. Click an article to read it.
- Mouse wheel, or the Up/Down buttons, scroll long articles. Escape goes back to the list.
- "Open on wiki" opens the full page through Minecraft's own link confirmation.

## Importing packs (.aegiswiki)

Drag a `.aegiswiki` file onto the open wiki screen. The mod checks it, keeps a copy in
`config/aegis-wiki/imports/` and adds its articles straight away. If dragging does nothing, copy the
file into that folder yourself and reopen the screen.

A pack is a plain zip file renamed to `.aegiswiki`:

```
pack.txt              name: My pack
                      format: 1
articles/anything.md  one article per file, same format as below
```

Packs can only contain text. They are read in memory, never unpacked to disk, and limited to 5 MB,
300 files and 128 KB per article. To remove a pack, delete its file from the imports folder.

Load order is built-in, then imported packs, then your own files. When two articles share an `id`, the
later one wins, so a pack can update a built-in article and your own file can override a pack.

## Writing your own articles

Click **Open folder** on the main screen, open `benders` or `ingame`, copy `_template.md`, rename the
copy (a `.md` or `.txt` file both work), edit it in any text editor, save, and reopen the wiki. The
template explains every option. Files starting with an underscore are never loaded, so use that for drafts.

Lines typed one under another join into one paragraph. End a line with a backslash to force a new
line, or add `linebreaks: keep` to the header to keep every line as typed. Article lists are sorted by title.

Icons can go anywhere in text, including table cells:

- `{heart}`, `{heart:half}`, `{heart:empty}` and `{shank}`, `{shank:half}`, `{shank:empty}`
- `{item:diamond}` for an item picture and `{block:obsidian}` for a block picture, using the
  lowercase texture name from your game

Icons come from your own game files and are never bundled. A pink and black square means the name is not
a texture in your game. Put a backslash in front of a token to show it as plain text. Add `staff: true`
to an article header to mark it STAFF ONLY.

## Adding articles

The mod creates `config/aegis-wiki/benders/` and `config/aegis-wiki/ingame/`. Drop `.md` files in
either. They are re-read every time the screen opens. An article with the same `id` as a built-in one
replaces it.

```
---
id: villager-schedule
title: Villager daily schedule
tab: ingame
tags: villager, schedule
verified: 26.3
source: Minecraft Wiki | https://minecraft.wiki/w/Villager
---
# Heading
Paragraph text. Lines in a row join into one paragraph.

- A bullet
> A highlighted note

::table
Phase | Ticks
Work | 2000 - 9000
::end

::timeline 24000
Work | 2000 | 9000
Sleep | 12000 | 24000
::end
```

Header fields: `title` and `tab` (`benders` or `ingame`) are required. `id` defaults to the file name.
`verified` is the game version the facts were last checked on; leave it empty if unchecked.
`source` must be `Name | https://...` and only https links are accepted.

Files that cannot be read are skipped and listed in the game log, and the screen shows how many.

## Version checking

In-Game articles carry a note under the title:

- **Verified for 26.3** when `verified` matches the running version.
- **Checked on X - may be outdated** when it does not.
- **Not verified for 26.3 yet** when it is empty.

BendersMC articles show no version note because they describe server rules, not game mechanics.

When you update the mod for a new Minecraft version, re-check the In-Game articles and update `verified`.

## Content and licensing

The built-in In-Game articles are written in our own words from facts on the Minecraft Wiki, with a
source line and link. The wiki's text is licensed CC BY-NC-SA 3.0 (confirm on minecraft.wiki before
copying any of it word for word, which would also carry its share-alike and non-commercial terms).
Wiki images and Mojang textures are not bundled. Keep verbatim wiki text out of the BendersMC pack.

## Safety notes

- No network code, tokens, webhooks or API keys anywhere in the mod.
- Reads only files inside its own config folder and its own jar.
- Keep staff-only guidelines out of any copy of the mod you share; real BendersMC articles belong in
  your local `config/aegis-wiki/benders/` folder, not in the repo.
- Built-in BendersMC articles are placeholders marked SAMPLE.

## Layout of the code

- `core`: article model, parser, pack importer, search, version badge, recents, library. No Minecraft code.
- `ui`: turns an article into scrollable rows through a small `Painter` interface. No Minecraft code.
- `client`: the screen, the keybind and the only code that touches Minecraft's renderer.
  `McCompat` holds the two calls whose names have changed between 26.x releases.

## If the build fails

This alpha was written without being able to compile against Minecraft 26.3. Paste the first compile
errors from the Actions log. Likely suspects, in order:

1. `WikiScreen`: `font`, `removeWidget`, `setInitialFocus`, `rebuildWidgets` or the `extractRenderState` signature.
2. `FontPainter`: `graphics.text(...)` or `graphics.fill(...)` parameters.
3. `AegisWikiClient`: `KeyMappingHelper.registerKeyMapping`, `KeyMapping.Category.MISC` or `InputConstants.KEY_M`.

Each is a one-line fix and none touches the article code.
