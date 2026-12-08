package ma.dentalPro.repository.api.documents;

import java.sql.SQLException;
import java.time.LocalDate;
import ma.dentalPro.domain.documents.*;
import ma.dentalPro.dto.documents.*;

public interface DocumentRepository {

    boolean allowed(long user, boolean clinical)
            throws SQLException;

    DocumentPage list(DocumentType type, String search,
                      int page, int size)
            throws SQLException;

    long save(DocumentType type, DocumentRequest r,
              long user)
            throws SQLException;

    void emit(DocumentType type, long id, long user)
            throws SQLException;

    void removePrescription(long id, long user)
            throws SQLException;

    String preview(DocumentType type, long id)
            throws SQLException;

    String indicators(LocalDate from, LocalDate to,
                      boolean doctor)
            throws SQLException;
}