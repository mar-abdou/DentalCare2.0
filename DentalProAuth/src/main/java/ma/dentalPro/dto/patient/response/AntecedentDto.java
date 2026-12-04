package ma.dentalPro.dto.patient.response;

import ma.dentalPro.domain.enums.PrioriteAntecedent;
import ma.dentalPro.domain.enums.TypeAntecedent;

/** Antécédent présentable dans une liste ou un formulaire de sélection. */
public record AntecedentDto(
        Long id,
        String code,
        TypeAntecedent type,
        String libelle,
        String description,
        PrioriteAntecedent priorite,
        boolean actif
) { }
