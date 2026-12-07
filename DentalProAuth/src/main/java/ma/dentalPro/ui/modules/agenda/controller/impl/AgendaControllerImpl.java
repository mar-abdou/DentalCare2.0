
package ma.dentalPro.ui.modules.agenda.controller.impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import ma.dentalPro.domain.enums.StatutRdv;
import ma.dentalPro.dto.agenda.request.IndisponibiliteCreateRequest;
import ma.dentalPro.dto.agenda.request.RendezVousCreateRequest;
import ma.dentalPro.dto.agenda.request.RendezVousUpdateRequest;
import ma.dentalPro.dto.agenda.response.FileAttenteDto;
import ma.dentalPro.dto.agenda.response.IndisponibiliteDto;
import ma.dentalPro.dto.agenda.response.IndisponibiliteResultDto;
import ma.dentalPro.dto.agenda.response.MedecinOptionDto;
import ma.dentalPro.dto.agenda.response.RendezVousDto;
import ma.dentalPro.service.agenda.api.FileAttenteService;
import ma.dentalPro.service.agenda.api.IndisponibiliteService;
import ma.dentalPro.service.agenda.api.RendezVousService;
import ma.dentalPro.ui.modules.agenda.controller.api.AgendaController;

@AllArgsConstructor
public class AgendaControllerImpl implements AgendaController {

    private final RendezVousService rendezVousService;
    private final IndisponibiliteService indisponibiliteService;
    private final FileAttenteService fileAttenteService;

    @Override
    public List<MedecinOptionDto> listerMedecins() {
        return rendezVousService.listerMedecins();
    }

    @Override
    public RendezVousDto planifier(RendezVousCreateRequest request) {
        return rendezVousService.planifier(request);
    }

    @Override
    public RendezVousDto modifier(RendezVousUpdateRequest request) {
        return rendezVousService.modifier(request);
    }

    @Override
    public RendezVousDto changerStatut(Long idRdv, StatutRdv nouveauStatut) {
        return rendezVousService.changerStatut(idRdv, nouveauStatut);
    }

    @Override
    public List<RendezVousDto> consulterAgenda(
            Long idMedecin, LocalDateTime debut, LocalDateTime fin) {
        return rendezVousService.consulterAgenda(idMedecin, debut, fin);
    }

    @Override
    public List<RendezVousDto> consulterJour(Long idMedecin, LocalDate jour) {
        var date = jour == null ? LocalDate.now() : jour;
        return rendezVousService.consulterAgenda(
                idMedecin,
                date.atStartOfDay(),
                date.plusDays(1).atStartOfDay()
        );
    }

    @Override
    public IndisponibiliteResultDto declarerIndisponibilite(
            IndisponibiliteCreateRequest request) {
        return indisponibiliteService.declarer(request);
    }

    @Override
    public List<IndisponibiliteDto> listerIndisponibilites(Long idMedecin) {
        return indisponibiliteService.lister(idMedecin);
    }

    @Override
    public boolean supprimerIndisponibilite(Long idIndisponibilite) {
        return indisponibiliteService.supprimer(idIndisponibilite);
    }

    @Override
    public RendezVousDto enregistrerArrivee(Long idRdv) {
        return fileAttenteService.enregistrerArrivee(idRdv);
    }

    @Override
    public RendezVousDto demarrerConsultation(Long idRdv) {
        return fileAttenteService.demarrerConsultation(idRdv);
    }

    @Override
    public List<FileAttenteDto> consulterFileAttente(Long idMedecin, LocalDate jour) {
        return fileAttenteService.consulterFile(idMedecin, jour);
    }
}

