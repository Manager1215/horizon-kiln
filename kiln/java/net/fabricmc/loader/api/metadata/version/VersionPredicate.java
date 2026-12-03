package net.fabricmc.loader.api.metadata.version;

import java.util.Collection;
import java.util.List;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;

/**
 * Kiln's stand-in for Fabric Loader's {@code VersionPredicate}: a requirement as a mod's fabric.mod.json writes it
 * ({@code >=26.1-}, {@code ~26.3}, {@code *}, terms with a space between), tested as Kiln tests a dependency
 * ({@link kiln.Versions#matches}). Mods ask it which game version they run on (Dirtmond's {@code Versions.atLeast}),
 * so an answer that is always false sends them down the code of another game. Its terms and interval are not made.
 */
public interface VersionPredicate extends java.util.function.Predicate<Version> {
    /** Not made: Kiln tests a requirement, it doesn't take it apart. */
    Collection<? extends PredicateTerm> getTerms();

    /** Not made. */
    VersionInterval getInterval();

    static VersionPredicate parse(String text) throws VersionParsingException {
        if (text == null) {
            throw new VersionParsingException("Version predicate must not be null!");
        }
        String requirement = text;
        return new VersionPredicate() {
            @Override
            public boolean test(Version version) {
                return kiln.Versions.matches(requirement, version);
            }

            @Override
            public Collection<? extends PredicateTerm> getTerms() {
                return List.of();
            }

            @Override
            public VersionInterval getInterval() {
                return null;
            }

            @Override
            public String toString() {
                return requirement;
            }
        };
    }

    public static interface PredicateTerm {
        VersionComparisonOperator getOperator();

        Version getReferenceVersion();
    }
}
