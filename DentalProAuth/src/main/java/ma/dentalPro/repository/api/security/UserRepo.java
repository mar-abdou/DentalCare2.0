package ma.dentalPro.repository.api.security;


import ma.dentalPro.domain.users.Utilisateur;
import ma.dentalPro.repository.api.CrudRepo;

public interface UserRepo extends CrudRepo<Utilisateur, Long>
{
        Utilisateur findByLogin(String login);

        /**
         * @deprecated utiliser findByLogin puis PasswordEncoder.matches dans le service.
         */
        @Deprecated
        Utilisateur findByLoginAndPassword(String login, String encodedPassword);

}
