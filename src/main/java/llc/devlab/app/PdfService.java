package llc.devlab.app;

import org.apache.pdfbox.multipdf.PDFMergerUtility;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;

@Service
public class PdfService {
    private final PdfDocumentRepository repository;
    private final Path storage;

    public PdfService(PdfDocumentRepository repository,
                      @Value("${pdfwizard.storage-dir:./storage}") String storageDir) throws IOException {
        this.repository = repository;
        this.storage = Paths.get(storageDir).toAbsolutePath().normalize();
        Files.createDirectories(storage);
    }

    @Transactional
    public PdfDocument create(CreatePdfRequest request) throws IOException {
        if (request == null || ((request.title() == null || request.title().isBlank()) && (request.lines() == null || request.lines().isEmpty())))
            throw new IllegalArgumentException("Provide a title or at least one line of content");
        String name = safeName(request.name() == null || request.name().isBlank() ? "document.pdf" : request.name());
        if (!name.toLowerCase(Locale.ROOT).endsWith(".pdf")) name += ".pdf";
        Path target = storage.resolve(UUID.randomUUID() + ".pdf");
        try (PDDocument pdf = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.LETTER);
            pdf.addPage(page);
            try (PDPageContentStream content = new PDPageContentStream(pdf, page)) {
                content.beginText();
                content.setFont(PDType1Font.HELVETICA, 12);
                content.newLineAtOffset(50, 740);
                if (request.title() != null && !request.title().isBlank()) {
                    content.setFont(PDType1Font.HELVETICA_BOLD, 18);
                    content.showText(plain(request.title()));
                    content.newLineAtOffset(0, -32);
                    content.setFont(PDType1Font.HELVETICA, 12);
                }
                for (String line : Optional.ofNullable(request.lines()).orElse(List.of())) {
                    content.showText(plain(line));
                    content.newLineAtOffset(0, -18);
                }
                content.endText();
            }
            pdf.save(target.toFile());
        } catch (RuntimeException | IOException e) {
            Files.deleteIfExists(target);
            throw new AppException("Failed to create PDF");
        }
        try {
            return repository.save(new PdfDocument(name, Files.size(target), target.toString(), request.userEmail()));
        } catch (RuntimeException e) {
            Files.deleteIfExists(target);
            throw new AppException("Failed to save PDF");
        }
    }

    @Transactional
    public List<PdfDocument> merge(List<MultipartFile> files) throws IOException {
        if (files == null || files.size() < 2) throw new AppException("Upload at least two PDF files");
        Path target = storage.resolve(UUID.randomUUID() + ".pdf");
        try {
            PDFMergerUtility merger = new PDFMergerUtility();
            for (MultipartFile file : files) {
                if (file.isEmpty()) throw new AppException("Uploaded PDF cannot be empty");
                merger.addSource(file.getInputStream());
            }
            merger.setDestinationFileName(target.toString());
            merger.mergeDocuments(null);
            return List.of(repository.save(new PdfDocument("merged.pdf",
                    Files.size(target), target.toString(), null)));
        } catch (Exception e) {
            Files.deleteIfExists(target);
            if (e instanceof IOException io) throw io;
            throw new AppException("Failed to merge PDFs");
        }
    }

    @Transactional
    public List<PdfDocument> split(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) throw new AppException("Upload a PDF file");
        List<PdfDocument> pages = new ArrayList<>();
        try (PDDocument source = PDDocument.load(file.getInputStream())) {
            for (int i = 0; i < source.getNumberOfPages(); i++) {
                Path target = storage.resolve(UUID.randomUUID() + ".pdf");
                try (PDDocument page = new PDDocument()) {
                    page.addPage(page.importPage(source.getPage(i)));
                    page.save(target.toFile());
                }
                try {
                    pages.add(repository.save(
                            new PdfDocument("page-%d.pdf".formatted(i + 1),
                                    Files.size(target), target.toString(), null)));
                } catch (RuntimeException e) {
                    Files.deleteIfExists(target);
                    throw new AppException("Failed to save PDF");
                }
            }
        } catch (IOException | RuntimeException e) {
            for (PdfDocument doc : pages) {
                Files.deleteIfExists(Path.of(doc.getStoragePath()));
                repository.delete(doc);
            }
            throw new AppException("Failed to create PDF");
        }
        return pages;
    }

    public PdfDocument get(String id) {
        return repository.findById(id).orElseThrow(() -> new AppException("PDF not found: " + id));
    }

    public Resource file(PdfDocument document) {
        Path path = checkedPath(document);
        if (!Files.isRegularFile(path)) throw new AppException("PDF file is missing");
        return new FileSystemResource(path);
    }

    @Transactional
    public void delete(String id) throws IOException {
        PdfDocument doc = get(id);
        Files.deleteIfExists(checkedPath(doc));
        repository.delete(doc);
    }

    public Page<PdfDocument> list(Pageable pageable) {
        return repository.findAll(pageable);
    }

    public Page<PdfDocument> search(String user, LocalDate date, Pageable pageable) {
        if (date == null)
            return user == null || user.isBlank()
                    ? repository.findAll(pageable)
                    : repository.findByUserEmailIgnoreCase(user, pageable);
        Instant start = date.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant end = date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        return user == null || user.isBlank()
                ? repository.findByCreatedAtBetween(start, end, pageable)
                : repository.findByUserEmailIgnoreCaseAndCreatedAtBetween(user, start, end, pageable);
    }

    @Transactional
    public int cleanup() throws IOException {
        List<PdfDocument> old = repository.findByCreatedAtBefore(Instant.now().minus(Duration.ofDays(7)));
        for (PdfDocument doc : old) Files.deleteIfExists(checkedPath(doc));
        repository.deleteAll(old);
        return old.size();
    }

    private Path checkedPath(PdfDocument doc) {
        Path path = Path.of(doc.getStoragePath()).toAbsolutePath().normalize();
        if (!path.startsWith(storage)) throw new AppException("Invalid storage path");
        return path;
    }

    private String safeName(String name) {
        String clean = Paths.get(name).getFileName().toString().replaceAll("[^A-Za-z0-9._-]", "_");
        return clean.isBlank() ? "document.pdf" : clean;
    }

    private String plain(String value) {
        return value == null
                ? ""
                : value.replaceAll("[^\\x20-\\x7E]", "?").replace('\\', '/');
    }
}
