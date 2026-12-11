package llc.devlab.app;

import lombok.RequiredArgsConstructor;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MailService {
    private final PdfService service;
    private final JavaMailSender mailSender;

    public void sendEmail(String id, String email) {
        PdfDocument document = service.get(id);
        try {
            var message = mailSender.createMimeMessage();
            var helper = new MimeMessageHelper(message, true);
            helper.setTo(email);
            helper.setSubject("PDF document: " + document.getName());
            helper.setText("Please find your PDF document attached.");
            helper.addAttachment(document.getName(), service.file(document));
            mailSender.send(message);
        } catch (org.springframework.mail.MailException | jakarta.mail.MessagingException e) {
            throw new IllegalStateException("Could not send PDF email", e);
        }
    }
}
