package io.aegis.wiki.core;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

/**
 * Reads {@code .aegiswiki} packs.
 *
 * <p>A pack is a zip file holding a {@code pack.txt} manifest and article files under
 * {@code articles/}. Packs are plain text only. Nothing inside a pack is ever extracted to disk or
 * run: entries are read into memory, size-checked and parsed with the normal article parser, and
 * entry names are used only as labels, never as paths.
 */
public final class PackImporter {

    public static final String EXTENSION = ".aegiswiki";
    public static final int SUPPORTED_FORMAT = 1;

    static final long MAX_PACK_BYTES = 5L * 1024 * 1024;
    static final long MAX_TOTAL_TEXT_BYTES = 4L * 1024 * 1024;
    static final int MAX_ARTICLE_BYTES = 128 * 1024;
    static final int MAX_MANIFEST_BYTES = 4 * 1024;
    static final int MAX_ENTRIES = 300;
    static final int MAX_NAME_LENGTH = 60;

    /** A pack that was read successfully. {@code skipped} lists articles that could not be used. */
    public record Pack(String name, List<Article> articles, List<String> skipped) {}

    private PackImporter() {}

    public static Pack read(Path file) throws PackFormatException {
        try {
            if (Files.size(file) > MAX_PACK_BYTES) {
                throw new PackFormatException("the file is larger than 5 MB");
            }
            try (ZipFile zip = new ZipFile(file.toFile())) {
                return readZip(zip);
            }
        } catch (ZipException e) {
            throw new PackFormatException("this is not a valid .aegiswiki file");
        } catch (IOException e) {
            throw new PackFormatException("the file could not be read");
        }
    }

    private static Pack readZip(ZipFile zip) throws IOException, PackFormatException {
        String manifest = null;
        List<ZipEntry> articleEntries = new ArrayList<>();

        int entries = 0;
        Enumeration<? extends ZipEntry> listing = zip.entries();
        while (listing.hasMoreElements()) {
            ZipEntry entry = listing.nextElement();
            if (entry.isDirectory()) {
                continue;
            }
            if (++entries > MAX_ENTRIES) {
                throw new PackFormatException("the pack has too many files (limit " + MAX_ENTRIES + ")");
            }
            String name = entry.getName();
            if (name.equals("pack.txt")) {
                manifest = readText(zip, entry, MAX_MANIFEST_BYTES, "pack.txt");
            } else if (name.startsWith("articles/") && name.endsWith(".md")) {
                articleEntries.add(entry);
            }
            // Anything else in the zip is ignored.
        }
        if (manifest == null) {
            throw new PackFormatException("pack.txt is missing, so this is not an AEGIS Wiki pack");
        }
        String packName = readManifest(manifest);

        List<Article> articles = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        long total = 0;
        for (ZipEntry entry : articleEntries) {
            String label = entry.getName().substring("articles/".length());
            String text;
            try {
                text = readText(zip, entry, MAX_ARTICLE_BYTES, label);
            } catch (PackFormatException e) {
                skipped.add(label + ": " + e.getMessage());
                continue;
            }
            total += text.length();
            if (total > MAX_TOTAL_TEXT_BYTES) {
                throw new PackFormatException("the pack is too large once unpacked");
            }
            try {
                String stem = label.substring(label.lastIndexOf('/') + 1).replaceFirst("\\.md$", "");
                Article article = ArticleParser.parse(text, stem);
                if (!seen.add(article.id())) {
                    skipped.add(label + ": duplicate id '" + article.id() + "'");
                    continue;
                }
                articles.add(article);
            } catch (ArticleFormatException e) {
                skipped.add(label + ": " + e.getMessage());
            }
        }
        if (articles.isEmpty()) {
            throw new PackFormatException("the pack has no readable articles");
        }
        return new Pack(packName, List.copyOf(articles), List.copyOf(skipped));
    }

    private static String readManifest(String manifest) throws PackFormatException {
        String name = "";
        int format = 0;
        for (String line : manifest.split("\\R")) {
            int colon = line.indexOf(':');
            if (colon <= 0) {
                continue;
            }
            String key = line.substring(0, colon).strip().toLowerCase(Locale.ROOT);
            String value = line.substring(colon + 1).strip();
            if (key.equals("name")) {
                name = value;
            } else if (key.equals("format")) {
                try {
                    format = Integer.parseInt(value);
                } catch (NumberFormatException e) {
                    throw new PackFormatException("pack.txt has an invalid format number");
                }
            }
        }
        if (name.isEmpty() || name.length() > MAX_NAME_LENGTH) {
            throw new PackFormatException("pack.txt needs a name of 1 to " + MAX_NAME_LENGTH + " characters");
        }
        if (format < 1) {
            throw new PackFormatException("pack.txt is missing a format number");
        }
        if (format > SUPPORTED_FORMAT) {
            throw new PackFormatException("this pack needs a newer AEGIS Wiki (format " + format + ")");
        }
        return name;
    }

    /** Reads an entry as UTF-8 text, refusing anything larger than the limit even if the zip lies about its size. */
    private static String readText(ZipFile zip, ZipEntry entry, int limit, String label)
            throws IOException, PackFormatException {
        try (InputStream in = zip.getInputStream(entry)) {
            byte[] bytes = in.readNBytes(limit + 1);
            if (bytes.length > limit) {
                throw new PackFormatException(label + " is larger than " + (limit / 1024) + " KB");
            }
            return new String(bytes, StandardCharsets.UTF_8);
        }
    }
}
