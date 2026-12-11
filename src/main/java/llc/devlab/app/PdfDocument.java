package llc.devlab.app;

import jakarta.persistence.*;
import lombok.Getter;

import java.time.Instant;

@Getter
@Entity
@Table(name = "pdf_documents")
public class PdfDocument {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;
    @Column(nullable = false)
    private String name;
    @Column(nullable = false)
    private long size;
    @Column(nullable = false, length = 2048)
    private String storagePath;
    private String userEmail;
    @Column(nullable = false)
    private Instant createdAt;

    protected PdfDocument() {
    }

    public PdfDocument(String name, long size, String storagePath, String userEmail) {
        this.name = name;
        this.size = size;
        this.storagePath = storagePath;
        this.userEmail = userEmail;
        this.createdAt = Instant.now();
    }

}
