package ma.dentalPro.dto.documents;

import java.util.List;

public record DocumentPage(
        List<String> columns,
        List<List<Object>> rows,
        long total
) {}