package llc.devlab.app;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface PdfDocumentRepository extends JpaRepository<PdfDocument, String> {
    Page<PdfDocument> findByUserEmailIgnoreCase(String userEmail, Pageable pageable);

    List<PdfDocument> findByCreatedAtBefore(Instant cutoff);

    Page<PdfDocument> findByCreatedAtBetween(Instant start, Instant end, Pageable pageable);

    Page<PdfDocument> findByUserEmailIgnoreCaseAndCreatedAtBetween(String email, Instant start, Instant end, Pageable pageable);
}
