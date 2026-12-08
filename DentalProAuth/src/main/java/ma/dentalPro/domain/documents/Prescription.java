package ma.dentalPro.domain.documents;

public record Prescription(
        long id,
        long ordonnanceId,
        long medicamentId,
        String nomSnapshot,
        int quantite,
        String frequence,
        int dureeJours
) {}