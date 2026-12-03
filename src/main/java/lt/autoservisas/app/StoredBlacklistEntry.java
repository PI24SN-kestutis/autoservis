package lt.autoservisas.app;

import lt.autoservisas.domain.blacklist.BlacklistEntry;

public record StoredBlacklistEntry(int id, BlacklistEntry entry) {
}
