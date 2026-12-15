package ma.dentalPro.repository.api.security;

import ma.dentalPro.dto.security.administration.AccountStatistics;

@FunctionalInterface
public interface AccountStatisticsRepo {
    AccountStatistics load();
}
