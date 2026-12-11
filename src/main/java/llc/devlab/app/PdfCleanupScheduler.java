package llc.devlab.app;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class PdfCleanupScheduler {
    private static final Logger log = LoggerFactory.getLogger(PdfCleanupScheduler.class);
    private final PdfService service;

    public PdfCleanupScheduler(PdfService service) {
        this.service = service;
    }

    @Scheduled(cron = "${pdfwizard.cleanup-cron:0 0 3 * * *}")
    public void cleanup() {
        try {
            int count = service.cleanup();
            if (count > 0) log.info("Removed {} expired PDF documents", count);
        } catch (Exception e) {
            log.error("PDF cleanup failed", e);
        }
    }
}
