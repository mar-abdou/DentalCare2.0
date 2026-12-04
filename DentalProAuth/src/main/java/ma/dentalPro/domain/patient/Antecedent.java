package ma.dentalPro.domain.patient;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.dentalPro.domain.enums.PrioriteAntecedent;
import ma.dentalPro.domain.enums.TypeAntecedent;

/**
 * Élément du référentiel des antécédents pouvant être sélectionnés
 * lors de l'enregistrement ou de la modification d'un patient.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Antecedent {

    private Long idAntecedent;
    private String code;
    private TypeAntecedent type;
    private String libelle;
    private String description;
    @Builder.Default
    private PrioriteAntecedent priorite = PrioriteAntecedent.MOYENNE; // par défaut c'est moyenne
    @Builder.Default
    private boolean actif = true; // Par défaut c'est True
}
