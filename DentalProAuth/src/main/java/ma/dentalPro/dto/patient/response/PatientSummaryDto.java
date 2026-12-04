package ma.dentalPro.dto.patient.response;

import ma.dentalPro.domain.enums.Sexe;

/** Informations légères destinées aux listes et résultats de recherche. */
public record PatientSummaryDto(
        Long id,
        String nomComplet,
        Integer age,
        String telephone,
        String email,
        String numeroDossier,
        Sexe sexe,
        String ville
) { }
