package ma.dentalPro.ui.modules.documents;

import ma.dentalPro.service.documents.DocumentService;
import ma.dentalPro.domain.documents.*;
import ma.dentalPro.dto.documents.*;

import java.time.LocalDate;

public record DocumentController(
        DocumentService service
) {

    public DocumentPage list(
            DocumentType t, String q, int p) {

        return service.list(t, q, p, 20);
    }

    public long save(
            DocumentType t, DocumentRequest r) {

        return service.save(t, r);
    }

    public void emit(DocumentType t, long id) {
        service.emit(t, id);
    }

    public void remove(long id) {
        service.removePrescription(id);
    }

    public String preview(DocumentType t, long id) {
        return service.preview(t, id);
    }

    public String indicators(LocalDate a, LocalDate b) {
        return service.indicators(a, b);
    }
}