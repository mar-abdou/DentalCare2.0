
package ma.dentalPro.dto.agenda.response;

import java.util.List;

/** Résultat d'une déclaration d'indisponibilité : elle-même et les RDV existants à déplacer (CA-16). */
public record IndisponibiliteResultDto(
        IndisponibiliteDto indisponibilite,
        List<RendezVousDto> rdvAReplanifier
) { }
