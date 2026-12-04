package ma.dentalPro.domain.users;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.dentalPro.domain.enums.Sexe;

@Data  @NoArgsConstructor  @AllArgsConstructor
public class Utilisateur {

    private Long        id;
    private String      nom,        prenom, email;
    private String      adresse,    cin,    tel;
    private Sexe sexe;
    private String      login, motDePasse;
    private LocalDate dateNaissance;
    private LocalDateTime lastLoginDate;
    private String      avatar;

    private Role        role;

    @Override
    public String toString() {
                            String BOLD = "\033[1m";
                            String GREEN = "\033[32m";
                            String RESET = "\033[0m";
                            String roleType = role != null && role.getType() != null
                                             ? role.getType().name()
                                             : "AUCUN_ROLE";

                            String roleTypeBold = BOLD + roleType + RESET;
                            String loginGreen = BOLD + GREEN + login + RESET;
        String str = """
                                    
                                    ——————————————————————————————————————————
                                    \tUtilisateur :: %s
                                    ——————————————————————————————————————————
                                    \t- id = %d
                                    \t- nom = '%s'
                                    \t- email = '%s'
                                    \t- login = '%s'
                                    ——————————————————————————————————————————""";
                            return str.formatted(roleTypeBold, id, nom, email, loginGreen);
    }
}
