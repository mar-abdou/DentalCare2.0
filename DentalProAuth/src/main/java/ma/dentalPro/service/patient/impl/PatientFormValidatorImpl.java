package ma.dentalPro.service.patient.impl;

import java.time.LocalDate;
import java.time.Period;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

import ma.dentalPro.dto.patient.request.PatientCreateRequest;
import ma.dentalPro.dto.patient.request.PatientUpdateRequest;
import ma.dentalPro.service.patient.api.PatientFormValidator;

/**
 * Service de validation des informations administratives
 * lors de la création et de la modification d'un patient.
 */
public class PatientFormValidatorImpl
        implements PatientFormValidator {

    // Expressions régulières

    private static final Pattern EMAIL = Pattern.compile(
            "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"
    );

    private static final Pattern TELEPHONE = Pattern.compile(
            "^\\+?[0-9]{8,15}$"
    );

    private static final Pattern CIN = Pattern.compile(
            "^[A-Za-z0-9]{4,20}$"
    );

    private static final Pattern PASSEPORT = Pattern.compile(
            "^[A-Za-z0-9]{4,20}$"
    );

    // Validation de la création d'un patient

    @Override
    public Map<String, String> validate(
            PatientCreateRequest request
    ) {

        if (request == null) {

            return Map.of(
                    "_global",
                    "Le formulaire est obligatoire"
            );
        }

        return validateFields(

                request.nom(),

                request.prenom(),

                request.age(),

                request.dateNaissance(),

                request.cin(),

                request.passeport(),

                request.email(),

                request.telephone(),

                request.contactUrgenceNom(),

                request.contactUrgenceTelephone()
        );
    }

    // Validation de la modification d'un patient

    @Override
    public Map<String, String> validate(
            PatientUpdateRequest request
    ) {

        if (request == null) {

            return Map.of(
                    "_global",
                    "Le formulaire est obligatoire"
            );
        }

        var errors = validateFields(

                request.nom(),

                request.prenom(),

                request.age(),

                request.dateNaissance(),

                request.cin(),

                request.passeport(),

                request.email(),

                request.telephone(),

                request.contactUrgenceNom(),

                request.contactUrgenceTelephone()
        );

        // Vérification de l'identifiant du patient

        if (request.idPatient() == null
                || request.idPatient() <= 0) {

            errors.put(
                    "idPatient",
                    "Identifiant du patient invalide"
            );
        }

        return errors;
    }

    // Validation des champs communs

    private Map<String, String> validateFields(

            String nom,

            String prenom,

            Integer age,

            LocalDate dateNaissance,

            String cin,

            String passeport,

            String email,

            String telephone,

            String contactUrgenceNom,

            String contactUrgenceTelephone

    ) {

        var errors =
                new LinkedHashMap<String, String>();

        // Validation du nom

        validateName(
                errors,
                "nom",
                "Le nom",
                nom
        );

        // Validation du prénom

        validateName(
                errors,
                "prenom",
                "Le prénom",
                prenom
        );

        // Validation de la date de naissance

        validateDateNaissance(
                errors,
                dateNaissance
        );

        // Validation de l'âge

        validateAge(
                errors,
                age,
                dateNaissance
        );

        // Validation de la CIN

        if (!isBlank(cin)
                && !CIN.matcher(cin.trim()).matches()) {

            errors.put(
                    "cin",
                    "Numéro de CIN invalide"
            );
        }

        // Validation du passeport

        if (!isBlank(passeport)
                && !PASSEPORT.matcher(
                passeport.trim()
        ).matches()) {

            errors.put(
                    "passeport",
                    "Numéro de passeport invalide"
            );
        }

        // Validation de l'adresse email

        if (!isBlank(email)
                && !EMAIL.matcher(
                email.trim()
        ).matches()) {

            errors.put(
                    "email",
                    "Adresse email invalide"
            );
        }

        // Validation du téléphone

        validateTelephone(
                errors,
                "telephone",
                telephone
        );

        // Validation du contact d'urgence

        if (!isBlank(contactUrgenceNom)
                && contactUrgenceNom.trim().length() > 100) {

            errors.put(
                    "contactUrgenceNom",
                    "Le nom du contact est trop long"
            );
        }

        // Validation du téléphone d'urgence

        validateTelephone(
                errors,
                "contactUrgenceTelephone",
                contactUrgenceTelephone
        );

        return errors;
    }

    // Validation du nom et du prénom

    private void validateName(

            Map<String, String> errors,

            String key,

            String label,

            String value

    ) {

        if (isBlank(value)) {

            errors.put(
                    key,
                    label + " est obligatoire"
            );

            return;
        }

        if (value.trim().length() > 100) {

            errors.put(
                    key,
                    label + " ne doit pas dépasser 100 caractères"
            );

            return;
        }

        if (value.codePoints()
                .noneMatch(Character::isLetter)) {

            errors.put(
                    key,
                    label + " doit contenir des lettres"
            );

            return;
        }

        if (value.codePoints()
                .anyMatch(Character::isDigit)) {

            errors.put(
                    key,
                    label + " ne doit pas contenir de chiffres"
            );
        }
    }

    // Validation de la date de naissance

    private void validateDateNaissance(

            Map<String, String> errors,

            LocalDate dateNaissance

    ) {

        if (dateNaissance == null) {

            errors.put(
                    "dateNaissance",
                    "La date de naissance est obligatoire"
            );

            return;
        }

        LocalDate today = LocalDate.now();

        if (dateNaissance.isAfter(today)) {

            errors.put(
                    "dateNaissance",
                    "La date de naissance ne peut pas être future"
            );

            return;
        }

        if (Period.between(
                dateNaissance,
                today
        ).getYears() > 130) {

            errors.put(
                    "dateNaissance",
                    "La date de naissance est invalide"
            );
        }
    }

    // Validation de l'âge

    private void validateAge(

            Map<String, String> errors,

            Integer age,

            LocalDate dateNaissance

    ) {

        // L'âge reste facultatif

        if (age == null) {

            return;
        }

        if (age < 0 || age > 130) {

            errors.put(
                    "age",
                    "L'âge doit être compris entre 0 et 130 ans"
            );

            return;
        }

        // Vérification de la cohérence entre
        // l'âge et la date de naissance

        if (dateNaissance != null
                && !dateNaissance.isAfter(LocalDate.now())) {

            int ageCalcule = Period.between(
                    dateNaissance,
                    LocalDate.now()
            ).getYears();

            if (age != ageCalcule) {

                errors.put(
                        "age",
                        "L'âge doit correspondre à la date de naissance : "
                                + ageCalcule
                                + " ans"
                );
            }
        }
    }

    // Validation des numéros de téléphone

    private void validateTelephone(

            Map<String, String> errors,

            String key,

            String telephone

    ) {

        if (isBlank(telephone)) {

            return;
        }

        String normalized = telephone
                .trim()
                .replaceAll("[\\s().-]", "");

        if (!TELEPHONE.matcher(normalized).matches()) {

            errors.put(
                    key,
                    "Numéro de téléphone invalide"
            );
        }
    }

    // Vérification des chaînes vides

    private boolean isBlank(String value) {

        return value == null || value.isBlank();
    }
}