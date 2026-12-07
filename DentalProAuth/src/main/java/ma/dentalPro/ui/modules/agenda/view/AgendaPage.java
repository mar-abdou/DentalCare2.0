package ma.dentalPro.ui.modules.agenda.view;

import java.time.LocalDate;
import java.util.List;
import javax.swing.JButton;
import ma.dentalPro.domain.enums.StatutRdv;
import ma.dentalPro.dto.agenda.request.IndisponibiliteCreateRequest;
import ma.dentalPro.dto.agenda.response.FileAttenteDto;
import ma.dentalPro.dto.agenda.response.IndisponibiliteDto;
import ma.dentalPro.dto.agenda.response.IndisponibiliteResultDto;
import ma.dentalPro.dto.agenda.response.MedecinOptionDto;
import ma.dentalPro.dto.agenda.response.RendezVousDto;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.ui.modules.agenda.controller.api.AgendaController;
import ma.dentalPro.ui.modules.patient.controller.api.PatientController;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;

/**
 * Page « Agenda » : relie l'écran AgendaView, les fenêtres (rendez-vous,
 * indisponibilités, file d'attente) et le contrôleur du module.
 */
public final class AgendaPage implements AgendaView.Actions {

    private final PatientController patientController;
    private final AgendaController agenda;
    private final AgendaView view;

    public AgendaPage(UserPrincipal principal, PatientController patientController,
                      AgendaController agenda) {
        this.patientController = patientController;
        this.agenda = agenda;
        this.view = new AgendaView(principal, this);
    }

    /** L'écran à afficher dans la zone centrale. */
    public AgendaView view() {
        return view;
    }

    /** Boutons du panneau « Actions rapides » de droite pendant que l'agenda est affiché. */
    public JButton[] contextButtons() {
        var nouveau = Theme.actionButton("Nouveau rendez-vous", Theme.Symbol.APPOINTMENT, true);
        var file = Theme.actionButton("File d'attente", Theme.Symbol.PATIENT, false);
        var indisponibilites = Theme.actionButton("Indisponibilités", Theme.Symbol.CLOCK, false);
        var refresh = Theme.actionButton("Actualiser", Theme.Symbol.REFRESH, false);

        nouveau.addActionListener(event -> {
            var idMedecin = view.getSelectedMedecinId();
            if (idMedecin == null) {
                Alert.warning(view, "Choisissez d'abord un médecin.");
                return;
            }
            planifier(idMedecin, view.getJour());
        });
        file.addActionListener(event -> ouvrirFileAttente());
        indisponibilites.addActionListener(event -> ouvrirIndisponibilites());
        refresh.addActionListener(event -> view.refresh());
        return new JButton[] {nouveau, file, indisponibilites, refresh};
    }

    // ------------------------- AgendaView.Actions -------------------------

    @Override
    public List<MedecinOptionDto> chargerMedecins() {
        return agenda.listerMedecins();
    }

    @Override
    public List<RendezVousDto> chargerJour(Long idMedecin, LocalDate jour) {
        return agenda.consulterJour(idMedecin, jour);
    }

    @Override
    public void planifier(Long idMedecin, LocalDate jour) {
        RendezVousFormDialog.showCreate(view, agenda.listerMedecins(), idMedecin, jour,
                patientController::findByNomLike,
                request -> {
                    agenda.planifier(request);
                    view.refresh();
                });
    }

    @Override
    public void deplacer(RendezVousDto rdv) {
        RendezVousFormDialog.showMove(view, agenda.listerMedecins(), rdv,
                request -> {
                    agenda.modifier(request);
                    view.refresh();
                });
    }

    @Override
    public RendezVousDto changerStatut(Long idRdv, StatutRdv nouveauStatut) {
        return agenda.changerStatut(idRdv, nouveauStatut);
    }

    // ------------------------- fenêtres secondaires -------------------------

    private void ouvrirFileAttente() {
        var medecin = medecinSelectionne();
        if (medecin == null) return;
        FileAttenteDialog.show(view, medecin, view.getJour(), new FileAttenteDialog.Actions() {
            @Override
            public List<FileAttenteDto> charger(Long idMedecin, LocalDate jour) {
                return agenda.consulterFileAttente(idMedecin, jour);
            }

            @Override
            public RendezVousDto demarrerConsultation(Long idRdv) {
                return agenda.demarrerConsultation(idRdv);
            }
        });
        // Après la fermeture, l'agenda reflète les consultations démarrées.
        view.refresh();
    }

    private void ouvrirIndisponibilites() {
        var medecin = medecinSelectionne();
        if (medecin == null) return;
        IndisponibilitesDialog.show(view, medecin, view.getJour(),
                new IndisponibilitesDialog.Actions() {
                    @Override
                    public List<IndisponibiliteDto> lister(Long idMedecin) {
                        return agenda.listerIndisponibilites(idMedecin);
                    }

                    @Override
                    public IndisponibiliteResultDto declarer(IndisponibiliteCreateRequest request) {
                        return agenda.declarerIndisponibilite(request);
                    }

                    @Override
                    public boolean supprimer(Long idIndisponibilite) {
                        return agenda.supprimerIndisponibilite(idIndisponibilite);
                    }
                });
        view.refresh();
    }

    private MedecinOptionDto medecinSelectionne() {
        var id = view.getSelectedMedecinId();
        if (id != null) {
            for (var medecin : agenda.listerMedecins()) {
                if (id.equals(medecin.id())) return medecin;
            }
        }
        Alert.warning(view, "Choisissez d'abord un médecin.");
        return null;
    }
}