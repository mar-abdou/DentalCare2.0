
package ma.dentalPro.ui.modules.agenda.controller.api;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import ma.dentalPro.domain.enums.StatutRdv;
import ma.dentalPro.dto.agenda.request.IndisponibiliteCreateRequest;
import ma.dentalPro.dto.agenda.request.RendezVousCreateRequest;
import ma.dentalPro.dto.agenda.request.RendezVousUpdateRequest;
import ma.dentalPro.dto.agenda.response.FileAttenteDto;
import ma.dentalPro.dto.agenda.response.IndisponibiliteDto;
import ma.dentalPro.dto.agenda.response.IndisponibiliteResultDto;
import ma.dentalPro.dto.agenda.response.MedecinOptionDto;
import ma.dentalPro.dto.agenda.response.RendezVousDto;

public interface AgendaController {

    List<MedecinOptionDto> listerMedecins();

    RendezVousDto planifier(RendezVousCreateRequest request);

    RendezVousDto modifier(RendezVousUpdateRequest request);

    RendezVousDto changerStatut(Long idRdv, StatutRdv nouveauStatut);

    List<RendezVousDto> consulterAgenda(Long idMedecin, LocalDateTime debut, LocalDateTime fin);

    List<RendezVousDto> consulterJour(Long idMedecin, LocalDate jour);

    IndisponibiliteResultDto declarerIndisponibilite(IndisponibiliteCreateRequest request);

    List<IndisponibiliteDto> listerIndisponibilites(Long idMedecin);

    boolean supprimerIndisponibilite(Long idIndisponibilite);

    RendezVousDto enregistrerArrivee(Long idRdv);

    RendezVousDto demarrerConsultation(Long idRdv);

    List<FileAttenteDto> consulterFileAttente(Long idMedecin, LocalDate jour);
}
