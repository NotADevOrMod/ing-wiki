---
title: My article title
tab: {{tab}}
tags: words, that, help, the, search, find, it
---
# How to use this file
This is a template. Files whose names start with an underscore are never loaded, so this one never shows up in the wiki. To write an article: copy this file, give the copy a normal name such as my-article.md (a .txt file works too), edit it in any text editor, save it, then reopen the wiki. Edits show up without restarting the game.

# The header
The block between the two lines of three dashes at the top is the header. These fields are available:

- title: the name shown in lists and above the article. Required.
- tab: benders or ingame. Required.
- id: a short unique name. Defaults to the file name. Reusing an id replaces that article.
- tags: comma separated words that help search find it.
- staff: true marks it STAFF ONLY. The wiki shows a clear warning label on it.
- verified: the game version you last checked the facts on. Leave empty if unchecked. Only In-Game articles show a version note.
- source: a name, a bar, then an https link, for the Open on wiki button.
- linebreaks: keep makes every typed line its own line. The default is join.

# The body
Lines in a row join into one paragraph. A blank line starts a new one.

# Line breaks
Lines typed one under another are joined into one paragraph, the way text wraps in a book. To force a new line, end the line with a backslash. A blank line starts a new paragraph with a little space above it. If you would rather keep every line exactly as typed, add linebreaks: keep to the header.

First line, forced break\
Second line, forced break\
Third line

# This line is a heading because it starts with #
- This line is a bullet because it starts with a dash and a space.
> This line is a highlighted note because it starts with a greater-than sign.

# Tables
Start with ::table, put one row per line with cells separated by a bar, and finish with ::end. The first row is the header. Long cells wrap onto more lines.

::table
Offence | Punishment
Example offence | 7d ban
Another example | Perm ban + consult admin
::end

# Timelines
Start with ::timeline and a length in ticks. Each line is a name, a start and an end separated by bars. Finish with ::end.

::timeline 24000
Work | 2000 | 9000
Sleep | 12000 | 24000
::end

# Icons
Put an icon token anywhere in a line of text, including inside table cells. Icons are drawn from your own game, so they match your version and resource pack.

- {heart} full heart, {heart:half} half heart, {heart:empty} empty heart
- {shank} full hunger shank, {shank:half} half shank, {shank:empty} empty shank
- {item:diamond} an item picture. Use the item's texture name, lowercase with underscores.
- {block:obsidian} a block picture. Use the block's texture name.

To show a token as plain text instead of an icon, put a backslash in front of it. If a picture comes out as a pink and black square, the name does not match a texture in your game.
