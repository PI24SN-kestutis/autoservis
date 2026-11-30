package lt.autoservisas.domain.blacklist;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Result of a blacklist check: all active entries that matched. */
public record BlacklistVerdict(List<BlacklistEntry> matches) {

    public BlacklistVerdict {
        matches = List.copyOf(matches);
    }

    public static BlacklistVerdict clear() {
        return new BlacklistVerdict(List.of());
    }

    /** The strictest level among the matches, empty if nothing matched. */
    public Optional<BlacklistLevel> level() {
        return matches.stream().map(BlacklistEntry::level).max(Comparator.naturalOrder());
    }

    public boolean isBlocked() {
        return level().filter(BlacklistLevel.BLOCKED::equals).isPresent();
    }

    public List<String> reasons() {
        return matches.stream().map(BlacklistEntry::reason).toList();
    }
}
