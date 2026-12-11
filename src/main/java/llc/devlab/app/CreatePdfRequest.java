package llc.devlab.app;

import java.util.List;

public record CreatePdfRequest(String name,
                               String title,
                               String userEmail,
                               String watermark,
                               List<String> lines) {
}
