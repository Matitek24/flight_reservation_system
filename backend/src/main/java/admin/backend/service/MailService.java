package admin.backend.service;

import admin.backend.event.ReservationCreatedEvent;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;

@Slf4j
@Service
public class MailService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final JavaMailSender mailSender;
    private final boolean mailEnabled;
    private final String fromAddress;
    private final String ticketTemplate;

    public MailService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${app.mail.enabled:false}") boolean mailEnabled,
            @Value("${app.mail.from:no-reply@flight-reservation.local}") String fromAddress
    ) throws IOException {
        this.mailSender = mailSenderProvider.getIfAvailable();
        this.mailEnabled = mailEnabled;
        this.fromAddress = fromAddress;
        this.ticketTemplate = new ClassPathResource("templates/mail.html")
                .getContentAsString(StandardCharsets.UTF_8);
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleReservationCreated(ReservationCreatedEvent event) {
        String subject = "Potwierdzenie rezerwacji " + event.reservationNumber();
        String plainText = buildPlainText(event);

        if (!mailEnabled || mailSender == null) {
            log.info("[MAIL MOCK] Do: {} | Temat: {}\n\n{}", event.toEmail(), subject, plainText);
            return;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromAddress, "Stażysta Mateusz Skrzypek");
            helper.setTo(event.toEmail());
            helper.setSubject(subject);
            helper.setText(plainText, buildHtmlTicket(event));

            mailSender.send(message);
            log.info("Wysłano maila dla rezerwacji {} na adres {}", event.reservationNumber(), event.toEmail());
        } catch (Exception e) {
            log.error("Błąd wysyłki maila dla rezerwacji {}: {}", event.reservationNumber(), e.getMessage());
        }
    }

    private String buildPlainText(ReservationCreatedEvent event) {
        return "Cześć " + event.passengerName() + ",\n\n"
                + "Twoja rezerwacja została potwierdzona.\n\n"
                + "Numer rezerwacji: " + event.reservationNumber() + "\n"
                + "Numer lotu: " + event.flightNumber() + "\n"
                + "Data wylotu: " + event.departureTime().format(FORMATTER) + "\n"
                + "Miejsce: " + event.seatNumber() + "\n\n"
                + "Życzymy udanej podróży!";
    }

    private String buildHtmlTicket(ReservationCreatedEvent event) {
        return ticketTemplate
                .replace("{{passengerName}}", HtmlUtils.htmlEscape(event.passengerName()))
                .replace("{{reservationNumber}}", event.reservationNumber())
                .replace("{{flightNumber}}", event.flightNumber())
                .replace("{{departureTime}}", event.departureTime().format(FORMATTER))
                .replace("{{seatNumber}}", event.seatNumber());
    }
}