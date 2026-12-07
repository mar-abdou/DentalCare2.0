package ma.dentalPro.dto.agenda.request;

import java.time.LocalDateTime;

/** Données nécessaires à la déclaration d'une indisponibilité. */
public record IndisponibiliteCreateRequest(
        Long idMedecin,
        LocalDateTime debut,
        LocalDateTime fin,
        String motif
) { }