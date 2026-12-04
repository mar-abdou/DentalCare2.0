package ma.dentalPro.service.patient.impl;

import ma.dentalPro.config.ApplicationContext;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.service.shared.exception.ServiceException;

final class PatientAccess {

    private PatientAccess() {
    }

    // Vérifier si l'utilisateur connecté est un médecin
    static boolean isDoctor() {

        var principal = ApplicationContext
                .getInstance()
                .getBean(AuthService.class)
                .getCurrentPrincipal();

        return principal != null
                && principal.role() == RoleType.MEDECIN;
    }

    // Vérifier l'accès aux données administratives
    static void requireAdministrative() {

        var principal = ApplicationContext
                .getInstance()
                .getBean(AuthService.class)
                .getCurrentPrincipal();

        if (principal == null
                || (principal.role() != RoleType.MEDECIN
                && principal.role() != RoleType.SECRETAIRE)) {

            throw new ServiceException(
                    "Accès patient non autorisé"
            );
        }
    }

    // Vérifier l'accès aux données cliniques
    static void requireClinical() {

        if (!isDoctor()) {

            throw new ServiceException(
                    "Accès clinique réservé au médecin"
            );
        }
    }
}