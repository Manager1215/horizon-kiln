package kiln;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.loader.api.SemanticVersion;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;

/**
 * Versions as Fabric Loader reads them (D-253): a semantic version where the text is one ({@code 1.2.3-beta.1+build},
 * any number of numeric parts, a wildcard {@code x} only where a range allows it), else a plain string version that
 * compares as text. Mods cast the game's version to {@link SemanticVersion} (Carpet) and compare their own.
 */
public final class Versions {
    private Versions() {}

    /** Fabric's {@code Version.parse}: a semantic version, else a string version; an empty text is an error. */
    public static Version parse(String text) throws VersionParsingException {
        if (text == null || text.isEmpty()) {
            throw new VersionParsingException("Version must be a non-empty string!");
        }
        try {
            return semantic(text, false);
        } catch (VersionParsingException e) {
            return new Plain(text);
        }
    }

    /** A mod's version as its fabric.mod.json writes it: never an error, a string version where it isn't semantic. */
    public static Version of(String text) {
        try {
            return parse(text);
        } catch (VersionParsingException e) {
            return new Plain(text == null ? "" : text);
        }
    }

    /** Fabric's {@code SemanticVersion.parse}; {@code wildcards}: an {@code x} part stands for any (a range's). */
    public static SemanticVersion semantic(String text, boolean wildcards) throws VersionParsingException {
        if (text == null || text.isEmpty()) {
            throw new VersionParsingException("Version must be a non-empty string!");
        }
        String rest = text, build = null, prerelease = null;
        int plus = rest.indexOf('+');
        if (plus >= 0) {
            build = rest.substring(plus + 1);
            rest = rest.substring(0, plus);
            check(build, "build", text);
        }
        int dash = rest.indexOf('-');
        if (dash >= 0) {
            prerelease = rest.substring(dash + 1);
            rest = rest.substring(0, dash);
            check(prerelease, "pre-release", text);
        }
        if (rest.isEmpty() || rest.startsWith(".") || rest.endsWith(".")) {
            throw new VersionParsingException("Did not provide version numbers: " + text);
        }
        String[] parts = rest.split("\\.");
        int[] components = new int[parts.length];
        boolean wildcard = false;
        for (int i = 0; i < parts.length; i++) {
            String p = parts[i];
            if (wildcards && (p.equals("x") || p.equals("X") || p.equals("*"))) {
                components[i] = SemanticVersion.COMPONENT_WILDCARD;
                wildcard = true;
                continue;
            }
            if (p.isEmpty() || !p.chars().allMatch(c -> c >= '0' && c <= '9')) {
                throw new VersionParsingException("Could not parse version number component '" + p + "': " + text);
            }
            if (wildcard) {
                throw new VersionParsingException("Interjacent wildcard (1.x.2) are disallowed: " + text);
            }
            try {
                components[i] = Integer.parseInt(p);
            } catch (NumberFormatException e) {
                throw new VersionParsingException("Could not parse version number component '" + p + "': " + text);
            }
        }
        if (wildcard && prerelease != null) {
            throw new VersionParsingException("Pre-release versions are not allowed to use X-ranges: " + text);
        }
        return new Semantic(text, components, prerelease, build);
    }

    private static void check(String part, String what, String text) throws VersionParsingException {
        if (part.isEmpty() || !part.chars().allMatch(c -> Character.isLetterOrDigit(c) && c < 128 || c == '-' || c == '.')) {
            throw new VersionParsingException("Invalid " + what + " in version: " + text);
        }
    }

    /** Fabric's order: semantic versions by their parts, then their pre-release; others as text. */
    public static int compare(Version a, Version b) {
        if (a instanceof SemanticVersion x && b instanceof SemanticVersion y) {
            int n = Math.max(x.getVersionComponentCount(), y.getVersionComponentCount());
            for (int i = 0; i < n; i++) {
                int p = x.getVersionComponent(i), q = y.getVersionComponent(i);
                if (p == SemanticVersion.COMPONENT_WILDCARD || q == SemanticVersion.COMPONENT_WILDCARD) {
                    break;
                }
                if (p != q) {
                    return Integer.compare(p, q);
                }
            }
            Optional<String> pa = x.getPrereleaseKey(), pb = y.getPrereleaseKey();
            if (pa.isEmpty() || pb.isEmpty()) {
                return pa.isPresent() ? -1 : pb.isPresent() ? 1 : 0;
            }
            String[] sa = pa.get().split("\\."), sb = pb.get().split("\\.");
            for (int i = 0; i < Math.min(sa.length, sb.length); i++) {
                boolean na = numeric(sa[i]), nb = numeric(sb[i]);
                int c = na && nb ? Long.compare(Long.parseLong(sa[i]), Long.parseLong(sb[i]))
                        : na ? -1 : nb ? 1 : sa[i].compareTo(sb[i]);
                if (c != 0) {
                    return c;
                }
            }
            return Integer.compare(sa.length, sb.length);
        }
        return a.getFriendlyString().compareTo(b.getFriendlyString());
    }

    private static boolean numeric(String s) {
        return !s.isEmpty() && s.length() < 19 && s.chars().allMatch(c -> c >= '0' && c <= '9');
    }

    /**
     * Whether {@code version} meets a fabric.mod.json requirement: {@code *}, or terms all met (space between them),
     * each {@code =}, {@code >=}, {@code >}, {@code <=}, {@code <}, {@code ~} (same minor), {@code ^} (same major) or a
     * version with {@code x} parts. A requirement Kiln can't read is met: Kiln doesn't refuse mods by version.
     */
    public static boolean matches(String requirement, Version version) {
        String r = requirement.trim();
        if (r.isEmpty() || r.equals("*")) {
            return true;
        }
        for (String term : r.split("\\s+")) {
            try {
                if (!term(term, version)) {
                    return false;
                }
            } catch (VersionParsingException e) {
                // Met, as said.
            }
        }
        return true;
    }

    /**
     * A requirement's version. {@code 26.1-} (a dash and no pre-release) is Fabric's idiom for the lowest pre-release of
     * 26.1: before every release and pre-release of it, so {@code >=26.1-} holds for 26.1 and everything after.
     */
    private static SemanticVersion reference(String text, boolean wildcards) throws VersionParsingException {
        if (text.length() > 1 && text.endsWith("-") && text.indexOf('+') < 0) {
            SemanticVersion base = semantic(text.substring(0, text.length() - 1), wildcards);
            int[] parts = new int[base.getVersionComponentCount()];
            for (int i = 0; i < parts.length; i++) {
                parts[i] = base.getVersionComponent(i);
            }
            return new Semantic(text, parts, "", null);
        }
        return semantic(text, wildcards);
    }

    private static boolean term(String term, Version version) throws VersionParsingException {
        String op = "";
        for (String o : new String[] {">=", "<=", ">", "<", "=", "~", "^"}) {
            if (term.startsWith(o)) {
                op = o;
                break;
            }
        }
        String text = term.substring(op.length());
        if (!(version instanceof SemanticVersion v)) {
            return op.isEmpty() || op.equals("=") ? version.getFriendlyString().equals(text) : true;
        }
        SemanticVersion ref = reference(text, op.isEmpty());
        int c = compare(v, ref);
        switch (op) {
            case ">=": return c >= 0;
            case "<=": return c <= 0;
            case ">": return c > 0;
            case "<": return c < 0;
            case "=": return c == 0;
            case "~": return c >= 0 && v.getVersionComponent(0) == ref.getVersionComponent(0)
                    && v.getVersionComponent(1) == ref.getVersionComponent(1);
            case "^": return c >= 0 && v.getVersionComponent(0) == ref.getVersionComponent(0);
            default:
                if (ref.hasWildcard()) {
                    for (int i = 0; i < ref.getVersionComponentCount(); i++) {
                        int p = ref.getVersionComponent(i);
                        if (p == SemanticVersion.COMPONENT_WILDCARD) {
                            return true;
                        }
                        if (p != v.getVersionComponent(i)) {
                            return false;
                        }
                    }
                    return true;
                }
                return c == 0;
        }
    }

    /** A semantic version: its parts, pre-release and build, and the text it was read from. */
    static final class Semantic implements SemanticVersion {
        private final String text;
        private final int[] components;
        private final String prerelease, build;

        Semantic(String text, int[] components, String prerelease, String build) {
            this.text = text;
            this.components = components;
            this.prerelease = prerelease;
            this.build = build;
        }

        @Override
        public int getVersionComponentCount() {
            return components.length;
        }

        @Override
        public int getVersionComponent(int pos) {
            if (pos < 0) {
                throw new IllegalArgumentException("Tried to access negative version number component!");
            }
            if (pos < components.length) {
                return components[pos];
            }
            return components[components.length - 1] == COMPONENT_WILDCARD ? COMPONENT_WILDCARD : 0;
        }

        @Override
        public Optional<String> getPrereleaseKey() {
            return Optional.ofNullable(prerelease);
        }

        @Override
        public Optional<String> getBuildKey() {
            return Optional.ofNullable(build);
        }

        @Override
        public boolean hasWildcard() {
            for (int c : components) {
                if (c == COMPONENT_WILDCARD) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public String getFriendlyString() {
            return text;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Semantic s && compare(this, s) == 0 && java.util.Objects.equals(build, s.build);
        }

        @Override
        public int hashCode() {
            List<Integer> c = new ArrayList<>();
            for (int i : components) {
                c.add(i);
            }
            return java.util.Objects.hash(c, prerelease, build);
        }

        @Override
        public String toString() {
            return text;
        }
    }

    /** A version that isn't semantic: its text, compared as text. */
    record Plain(String text) implements Version {
        @Override
        public String getFriendlyString() {
            return text;
        }

        @Override
        public String toString() {
            return text;
        }
    }
}
