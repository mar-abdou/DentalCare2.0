package ma.dentalPro.domain.documents;

import java.time.LocalDateTime;

public record Ordonnance(
        long id,
        long consultationId,
        StatutOrdonnance statut,
        LocalDateTime dateEmission
) {}