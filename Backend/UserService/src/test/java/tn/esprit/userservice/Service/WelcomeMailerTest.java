package tn.esprit.userservice.Service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;

import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;

class WelcomeMailerTest {

    private JavaMailSender sender;
    private WelcomeMailer mailer;

    @BeforeEach
    void setUp() {
        sender = mock(JavaMailSender.class);
        when(sender.createMimeMessage()).thenAnswer(i -> new MimeMessage((Session) null));
        mailer = new WelcomeMailer(sender, "Evolio <no-reply@evolio.local>", "http://localhost:5500/");
    }

    private String sentContent() throws Exception {
        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(sender).send(captor.capture());
        MimeMessage message = captor.getValue();
        message.saveChanges();
        return message.getSubject() + "\n" + message.getAllRecipients()[0] + "\n" + text(message.getContent());
    }

    /** Texte décodé de toutes les parties (version texte + version HTML) */
    private static String text(Object content) throws Exception {
        if (content instanceof Multipart multipart) {
            StringBuilder all = new StringBuilder();
            for (int i = 0; i < multipart.getCount(); i++) {
                all.append(text(multipart.getBodyPart(i).getContent())).append('\n');
            }
            return all.toString();
        }
        return String.valueOf(content);
    }

    @Test
    void sendsWelcomeEmailWithFirstNameAndLinks() throws Exception {
        assertThat(mailer.send("ranim@example.com", "Ranim")).isTrue();

        String content = sentContent();
        assertThat(content).contains(WelcomeMailer.SUBJECT, "ranim@example.com", "Bonjour Ranim,",
                "http://localhost:5500/course-service/index.html", "http://localhost:5500/user-service/index.html");
    }

    @Test
    void escapesTheFirstNameInTheHtmlVersion() throws Exception {
        mailer.send("x@example.com", "<b>Eve</b>");

        assertThat(sentContent()).contains("&lt;b&gt;Eve&lt;/b&gt;").doesNotContain("Bonjour <b>Eve</b>,</p>");
    }

    @Test
    void returnsFalseWhenTheSmtpServerFails() {
        doThrow(new MailSendException("connection refused")).when(sender).send(any(MimeMessage.class));

        assertThat(mailer.send("x@example.com", "X")).isFalse();
    }

    @Test
    void listenerSendsOnlyWhenEnabled() {
        WelcomeMailer mocked = mock(WelcomeMailer.class);

        new WelcomeEmailListener(mocked, false).onAccountCreated(new AccountCreatedEvent("a@example.com", "A"));
        verify(mocked, never()).send(any(), any());

        new WelcomeEmailListener(mocked, true).onAccountCreated(new AccountCreatedEvent("a@example.com", "A"));
        verify(mocked).send("a@example.com", "A");
    }
}
