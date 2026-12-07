package ma.dentalPro.domain.enums;

/**
 * Cycle de vie d'un rendez-vous.
 * Seuls les statuts « actifs » bloquent un créneau dans l'agenda du médecin.
 */
public enum StatutRdv {
    PLANIFIE, CONFIRME, ARRIVE, EN_COURS, TERMINE, ANNULE, ABSENT;

    /** Vrai si le rendez-vous occupe encore le créneau (RG-05). */
    public boolean estActif() {
        return this == PLANIFIE || this == CONFIRME || this == ARRIVE || this == EN_COURS;
    }

    /** Vrai si le patient est dans la file d'attente (arrivé, pas encore en consultation). */
    public boolean estEnAttente() {
        return this == ARRIVE;
    }

    /** Vrai si le rendez-vous peut encore être déplacé ou modifié (patient pas encore arrivé). */
    public boolean peutEtreModifie() {
        return this == PLANIFIE || this == CONFIRME;
    }

    /** Transitions autorisées du cycle de vie (décision à faire valider par l'équipe : D-03). */
    public boolean peutPasserA(StatutRdv cible) {
        return switch (this) {
            case PLANIFIE -> cible == CONFIRME || cible == ARRIVE || cible == ANNULE || cible == ABSENT;
            case CONFIRME -> cible == ARRIVE || cible == ANNULE || cible == ABSENT;
            case ARRIVE -> cible == EN_COURS || cible == ANNULE;
            case EN_COURS -> cible == TERMINE;
            case TERMINE, ANNULE, ABSENT -> false;
        };
    }
}