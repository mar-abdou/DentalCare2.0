package ma.dentalPro.dto.security.administration;

import java.util.List;
import ma.dentalPro.domain.enums.RoleType;

/** Un utilisateur peut avoir plusieurs rôles. Le total compte chaque compte une fois. */
public record AccountStatistics(long total, long disabled, List<RoleCount> roles) {
    public AccountStatistics {
        roles = List.copyOf(roles);
    }

    public long active() { return total - disabled; }

    public record RoleCount(RoleType role, long total, long disabled) {}
}
