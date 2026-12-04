package ma.dentalPro.domain.users;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Entité représentant un médecin dentiste.
 */
@Data @NoArgsConstructor
public class Medecin extends Staff {

    private String specialite;
    private String numeroOrdre;
    private String grade;

    @Override
    public String toString() {
                             return """
                                       %s
                                    """.formatted(super.toString());
    }
}
