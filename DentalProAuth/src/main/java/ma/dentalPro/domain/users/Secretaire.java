package ma.dentalPro.domain.users;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Entité représentant une secrétaire du cabinet.
 */
@Data  @NoArgsConstructor
public class Secretaire extends Staff {

    private String poste;
    private String niveauEtude;
    private String langues;

    @Override
    public String toString() {
                             return """
                                       %s
                                    """.formatted(super.toString());
    }

}
