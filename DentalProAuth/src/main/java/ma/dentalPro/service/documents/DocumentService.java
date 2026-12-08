package ma.dentalPro.service.documents;

import ma.dentalPro.domain.documents.*;
import ma.dentalPro.dto.documents.*;
import java.time.LocalDate;

public interface DocumentService {

    DocumentPage list(DocumentType t, String q,
                      int page, int size);

    long save(DocumentType t, DocumentRequest r);

    void emit(DocumentType t, long id);

    void removePrescription(long id);

    String preview(DocumentType t, long id);

    String indicators(LocalDate from, LocalDate to);
}
