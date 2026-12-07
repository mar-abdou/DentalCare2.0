package ma.dentalPro.service.agenda.api;

import java.time.LocalDate;
import java.util.List;
import ma.dentalPro.dto.agenda.response.FileAttenteDto;
import ma.dentalPro.dto.agenda.response.RendezVousDto;

/** Cas d'utilisation de la file d'attente (BF-19). */
public interface FileAttenteService {

    /** Enregistre l'arrivée du patient : le RDV passe à ARRIVE avec l'heure courante. */
    RendezVousDto enregistrerArrivee(Long idRdv);

    /** Le patient entre en consultation : le RDV passe à EN_COURS et quitte la file. */
    RendezVousDto demarrerConsultation(Long idRdv);

    /** Patients arrivés et pas encore en consultation, numérotés par heure d'arrivée. */
    List<FileAttenteDto> consulterFile(Long idMedecin, LocalDate jour);
}