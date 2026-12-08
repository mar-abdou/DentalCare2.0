package ma.dentalPro.domain.documents;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record Certificat(
        long id,
        long consultationId,
        LocalDate debut,
        LocalDate fin,
        String motif,
        StatutCertificat statut,
        LocalDateTime dateEmission
) {}