package admin.backend.service;

import admin.backend.event.ReservationCreatedEvent;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private ObjectProvider<JavaMailSender> mailSenderProvider;

    @Test
    void handleReservationCreated_shouldSendEmail_whenMailEnabled() throws Exception {
        MimeMessage mimeMessage = new MimeMessage((Session) null);
        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        MailService mailService = new MailService(mailSenderProvider, true, "loty@test.pl");
        mailService.handleReservationCreated(sampleEvent());

        verify(mailSender).send(mimeMessage);
        InternetAddress from = (InternetAddress) mimeMessage.getFrom()[0];
        assertThat(from.getAddress()).isEqualTo("loty@test.pl");
        assertThat(from.getPersonal()).isEqualTo("Stażysta Mateusz Skrzypek");
        assertThat(mimeMessage.getAllRecipients()[0].toString()).isEqualTo("jan@example.com");
        assertThat(mimeMessage.getSubject()).contains("RES-12345678");
    }

    @Test
    void handleReservationCreated_shouldNotSendEmail_whenMailDisabled() throws Exception {
        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);

        MailService mailService = new MailService(mailSenderProvider, false, "loty@test.pl");
        mailService.handleReservationCreated(sampleEvent());

        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    @Test
    void handleReservationCreated_shouldNotThrow_whenSmtpFails() throws Exception {
        MimeMessage mimeMessage = new MimeMessage((Session) null);
        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        doThrow(new RuntimeException("SMTP error")).when(mailSender).send(any(MimeMessage.class));

        MailService mailService = new MailService(mailSenderProvider, true, "loty@test.pl");

        assertThatCode(() -> mailService.handleReservationCreated(sampleEvent()))
                .doesNotThrowAnyException();
    }

    private ReservationCreatedEvent sampleEvent() {
        return new ReservationCreatedEvent(
                "jan@example.com",
                "Jan",
                "RES-12345678",
                "LO123",
                LocalDateTime.now().plusDays(10),
                "12A"
        );
    }
}