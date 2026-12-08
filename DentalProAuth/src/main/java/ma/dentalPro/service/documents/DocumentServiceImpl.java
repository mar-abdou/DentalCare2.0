package ma.dentalPro.service.documents;

import ma.dentalPro.domain.documents.*;
import ma.dentalPro.dto.documents.*;
import ma.dentalPro.repository.api.documents.*;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;
import ma.dentalPro.domain.enums.RoleType;

import java.time.*;

public final class DocumentServiceImpl
        implements DocumentService {

    private final DocumentRepository repo;
    private final AuthService auth;
    private final JdbcTransactionManager tx;

    public DocumentServiceImpl(
            DocumentRepository r,
            AuthService a,
            JdbcTransactionManager t) {

        repo = r;
        auth = a;
        tx = t;
    }

    private long user(boolean clinical)
            throws java.sql.SQLException {

        var p = auth.getCurrentPrincipal();

        if (p == null
                || p.sessionStartedAt() == null
                || p.sessionStartedAt().plusMinutes(30)
                .isBefore(LocalDateTime.now())
                || (clinical
                ? p.role() != RoleType.MEDECIN
                : p.role() != RoleType.MEDECIN
                  && p.role() != RoleType.SECRETAIRE)
                || !repo.allowed(p.id(), clinical)) {

            throw new IllegalArgumentException(
                    "Accès non autorisé");
        }

        return p.id();
    }

    private void text(String s, int max) {

        if (s == null || s.isBlank()
                || s.length() > max) {

            throw new IllegalArgumentException(
                    "Champ obligatoire ou trop long (max "
                            + max + ")");
        }
    }

    public synchronized DocumentPage list(
            DocumentType t, String q,
            int page, int size) {

        return tx.execute(() -> {

            user(true);

            if (page < 0 || size < 1 || size > 100) {
                throw new IllegalArgumentException(
                        "Pagination invalide");
            }

            return repo.list(
                    t, q == null ? "" : q, page, size);
        });
    }

    public synchronized long save(
            DocumentType t, DocumentRequest r) {

        return tx.execute(() -> {

            long u = user(true);

            if (r.id() < 0) {
                throw new IllegalArgumentException(
                        "ID invalide");
            }

            switch (t) {

                case MEDICAMENT -> {
                    text(r.nom(), 150);
                    text(r.dosage(), 100);
                    text(r.forme(), 100);
                }

                case PRESCRIPTION -> {
                    text(r.frequence(), 150);

                    if (r.quantite() <= 0
                            || r.duree() <= 0) {

                        throw new IllegalArgumentException(
                                "Quantité et durée positives requises");
                    }
                }

                case CERTIFICAT -> {
                    text(r.motif(), 500);

                    if (r.debut() == null
                            || r.fin() == null
                            || r.fin().isBefore(r.debut())) {

                        throw new IllegalArgumentException(
                                "Dates incohérentes");
                    }
                }

                default -> {}
            }

            return repo.save(t, r, u);
        });
    }

    public synchronized void emit(
            DocumentType t, long id) {

        tx.execute(() -> {
            repo.emit(t, id, user(true));
            return null;
        });
    }

    public synchronized void removePrescription(
            long id) {

        tx.execute(() -> {
            repo.removePrescription(id, user(true));
            return null;
        });
    }

    public synchronized String preview(
            DocumentType t, long id) {

        return tx.execute(() -> {
            user(true);
            return repo.preview(t, id);
        });
    }

    public synchronized String indicators(
            LocalDate a, LocalDate b) {

        return tx.execute(() -> {

            user(false);

            if (a == null || b == null
                    || b.isBefore(a)) {

                throw new IllegalArgumentException(
                        "Période invalide");
            }

            return repo.indicators(a, b,
                    auth.getCurrentPrincipal().role()
                            == RoleType.MEDECIN);
        });
    }
}
