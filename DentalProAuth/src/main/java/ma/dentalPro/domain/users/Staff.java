package ma.dentalPro.domain.users;

import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Entité représentant un membre du personnel (staff).
 * Classe parente uniquement pour les employés du cabinet : médecin et secrétaire.
 * Un administrateur système n'appartient pas au staff opérationnel.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Staff extends Utilisateur {

    private Double      salaire;
    private Double      prime;
    private LocalDate   dateRecrutement;
    private Integer     soldeConge;
    private String      matricule;
    private String      fonction;
    private Boolean     actif;

    @Override
    public String toString() {
                                String BOLD = "\033[1m";
                                String BLUE = "\033[34m";
                                String GREEN = "\033[32m";
                                String RESET = "\033[0m";
                                String salaireBlue = BOLD + BLUE + String.format("%.2f Dh", salaire) + RESET;
                                return """
                                       %s
                                       \t- salaire = %s
                                       \t- dateRecrutement = %s
                                       ——————————————————————————————————————————"""
                                        .formatted(super.toString() ,salaireBlue, dateRecrutement);
    }
}
