package ma.dentalPro.repository.mySql.security;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.security.administration.AccountStatistics;
import ma.dentalPro.repository.api.security.AccountStatisticsRepo;
import ma.dentalPro.repository.jdbc.JdbcUtil;

public final class AccountStatisticsRepoImpl implements AccountStatisticsRepo {
    private final Connection connection;

    public AccountStatisticsRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override public AccountStatistics load() {
        // Même règle que UserRepoImpl.isActive : seul un membre du personnel désactivé est bloqué.
        String sql = """
                SELECT NULL AS role_type, COUNT(*) AS total, COUNT(CASE WHEN s.actif = FALSE THEN 1 END) AS disabled
                  FROM utilisateurs u LEFT JOIN staff s ON s.id_utilisateur = u.id_utilisateur
                UNION ALL
                SELECT r.type, COUNT(ur.id_utilisateur), COUNT(CASE WHEN s.actif = FALSE THEN 1 END)
                  FROM roles r LEFT JOIN utilisateur_roles ur ON ur.id_role = r.id_role
                  LEFT JOIN staff s ON s.id_utilisateur = ur.id_utilisateur
                 GROUP BY r.type ORDER BY role_type
                """;
        try (var statement = connection.prepareStatement(sql); var rows = statement.executeQuery()) {
            long total = 0;
            long disabled = 0;
            var roles = new ArrayList<AccountStatistics.RoleCount>();
            while (rows.next()) {
                String role = rows.getString("role_type");
                if (role == null) {
                    total = rows.getLong("total");
                    disabled = rows.getLong("disabled");
                } else {
                    roles.add(new AccountStatistics.RoleCount(RoleType.valueOf(role),
                            rows.getLong("total"), rows.getLong("disabled")));
                }
            }
            return new AccountStatistics(total, disabled, roles);
        } catch (SQLException ex) {
            throw JdbcUtil.dataAccessException("Impossible de charger les statistiques des comptes.", ex);
        }
    }
}
