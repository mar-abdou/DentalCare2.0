package ma.dentalPro.dto.patient.request;

/** Données autorisées lors de la modification d'un dossier médical. */
public record DossierMedicalUpdateRequest(
        Long idDossier,
        String numeroDossier,
        Long medecinCreateurId
) { }
