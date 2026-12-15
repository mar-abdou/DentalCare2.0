package ma.dentalPro.repository.api.security;


import java.time.LocalDateTime;
import ma.dentalPro.domain.users.Utilisateur;
import ma.dentalPro.repository.api.CrudRepo;

public interface UserRepo extends CrudRepo<Utilisateur, Long>
{
        Utilisateur findByLogin(String login);

        /** Indique si le compte existe et si son statut autorise une session. */
        boolean isActive(Long userId);

        default boolean isActiveWithPasswordHash(Long userId, String hash) {
            var user = findById(userId);
            return user != null && hash.equals(user.getMotDePasse()) && isActive(userId);
        }

        boolean updateLastLogin(Long userId, LocalDateTime lastLogin);

        /** Modifie les coordonnées personnelles sans toucher au compte ni à ses rôles. */
        boolean updateProfile(Utilisateur user);

        /** Remplace le hash si le mot de passe n'a pas changé depuis sa vérification. */
        boolean updatePassword(Long userId, String currentHash, String newHash);

        /**
         * @deprecated utiliser findByLogin puis PasswordEncoder.matches dans le service.
         */
        @Deprecated
        Utilisateur findByLoginAndPassword(String login, String encodedPassword);

}
