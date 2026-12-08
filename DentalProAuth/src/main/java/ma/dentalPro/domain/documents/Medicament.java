package ma.dentalPro.domain.documents;

public record Medicament(
        long id,
        String nom,
        String dosage,
        String forme,
        boolean actif
) {}