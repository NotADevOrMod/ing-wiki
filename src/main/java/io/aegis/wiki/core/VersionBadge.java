package io.aegis.wiki.core;

/**
 * The version note shown under an article title.
 *
 * <p>Only In-Game articles carry one: they describe game mechanics, which change between versions.
 * BendersMC articles describe server rules and are not tied to a game version.
 */
public record VersionBadge(Kind kind, String text) {

    public enum Kind { NONE, VERIFIED, OUTDATED, UNVERIFIED }

    public static VersionBadge of(Article article, String gameVersion) {
        if (article.tab() != Tab.INGAME) {
            return new VersionBadge(Kind.NONE, "");
        }
        String checked = article.verifiedFor();
        if (checked.isEmpty()) {
            return new VersionBadge(Kind.UNVERIFIED, "Not verified for " + gameVersion + " yet");
        }
        if (checked.equals(gameVersion)) {
            return new VersionBadge(Kind.VERIFIED, "Verified for " + gameVersion);
        }
        return new VersionBadge(Kind.OUTDATED, "Checked on " + checked + " - may be outdated on " + gameVersion);
    }
}
