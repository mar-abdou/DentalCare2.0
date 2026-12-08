package ma.dentalPro.dto.documents;

import java.time.LocalDate;

public record DocumentRequest(
        long id,
        long parentId,
        long medicamentId,
        String nom,
        String dosage,
        String forme,
        boolean actif,
        int quantite,
        String frequence,
        int duree,
        LocalDate debut,
        LocalDate fin,
        String motif
) {}