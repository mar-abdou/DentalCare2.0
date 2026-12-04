package ma.dentalPro.domain.users;

import java.time.LocalDate;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Entité représentant un administrateur du système.
 */
@Data
@NoArgsConstructor
public class Admin extends Utilisateur {

    private String niveauAcces;
    private String perimetreAdministration;
    private LocalDate dateNomination;

    @Override
    public String toString() {
                             return """
                                       %s
                                    """.formatted(super.toString());
    }
}
