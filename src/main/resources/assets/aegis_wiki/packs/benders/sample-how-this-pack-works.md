---
id: sample-how-this-pack-works
title: SAMPLE - How the BendersMC pack works
tab: benders
tags: sample, help, format, articles
---
# This is a sample
This article ships with the mod so the BendersMC tab is never empty and so you can see long text, scrolling and tables working. It contains no real server information. Your own articles go in the config folder and appear here next to it.

# Adding your own articles
- Create a folder called aegis-wiki inside your Minecraft config folder. The mod makes it for you the first time it runs.
- Put plain text files ending in .md into its benders folder for BendersMC advice, or its ingame folder for general game advice.
- Press the wiki key again after saving a file. Articles are re-read every time the screen opens, so you do not need to restart the game.
- Give an article the same id as a built-in one to replace it.

# What an article looks like
Every file starts with a small header between two lines of three dashes. The header needs a title and a tab, and may also have an id, tags, a verified game version and a source.

::table
Header line | Meaning
title | The name shown in lists and at the top of the article.
tab | Either benders or ingame.
id | A short unique name. Defaults to the file name.
tags | Comma separated words that help the search find the article.
verified | The game version the facts were last checked on. Leave empty if unchecked.
source | A name, a bar, then an https link, for the Open on wiki button.
::end

# Writing the body
Below the header you write the article itself. A blank line starts a new paragraph, and lines in a row are joined into one paragraph. These line starts do something special:

- A line starting with # is a heading.
- A line starting with a dash and a space is a bullet point.
- A line starting with > is a highlighted note.
- A table starts with ::table, then one row per line with cells separated by a bar, and ends with ::end. The first row is the header.
- A timeline starts with ::timeline and a length in ticks, then one line per stretch written as name, start and end separated by bars, and ends with ::end.

> Only In-Game articles show a version note. BendersMC articles describe server rules, which are not tied to a game version.

# Keeping content safe
Keep staff-only guidelines out of any copy of this mod that you share. The wiki only ever reads files from your own config folder and from inside the mod, and it never connects to the internet by itself.
