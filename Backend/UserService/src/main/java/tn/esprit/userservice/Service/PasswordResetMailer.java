package tn.esprit.userservice.Service;

import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;

/** Email "Réinitialisez votre mot de passe" (version texte + HTML) */
@Slf4j
@Component
public class PasswordResetMailer {

    private final JavaMailSender mailSender;
    private final String from;

    public PasswordResetMailer(JavaMailSender mailSender, @Value("${app.mail.from}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    /** false si l'email n'a pas pu partir (serveur SMTP injoignable…) */
    public boolean send(String to, String firstName, String link, long minutes) {

        String hello = firstName == null || firstName.isBlank() ? "Bonjour," : "Bonjour " + firstName + ",";
        String text = hello + "\n\n"
                + "Vous avez demandé à réinitialiser votre mot de passe Evolio.\n"
                + "Ouvrez ce lien pour en choisir un nouveau (valable " + minutes + " minutes, une seule fois) :\n\n"
                + link + "\n\n"
                + "Si vous n'êtes pas à l'origine de cette demande, ignorez cet email : votre mot de passe ne change pas.\n\n"
                + "L'équipe Evolio";

        String safeLink = HtmlUtils.htmlEscape(link);
        String html = """
                <div style="background:#f8faf8;padding:32px 16px;font-family:Arial,Helvetica,sans-serif;color:#142d2c">
                  <div style="max-width:520px;margin:0 auto;background:#ffffff;border:1px solid #e3ede7;border-radius:24px;overflow:hidden">
                    <div style="background:#108072;padding:22px 28px;font-size:24px;font-weight:800;color:#ffffff">
                      evolio<span style="color:#d4f259">.</span>
                    </div>
                    <div style="padding:28px">
                      <h1 style="margin:0 0 14px;font-size:22px">Réinitialisez votre mot de passe</h1>
                      <p style="margin:0 0 12px;line-height:1.6">%s</p>
                      <p style="margin:0 0 24px;line-height:1.6;color:#6b827e">Vous avez demandé à réinitialiser votre mot de passe Evolio. Cliquez sur le bouton pour en choisir un nouveau.</p>
                      <a href="%s" style="display:inline-block;background:#d4f259;color:#142d2c;text-decoration:none;font-weight:700;padding:14px 24px;border-radius:14px">Choisir un nouveau mot de passe</a>
                      <p style="margin:24px 0 0;font-size:13px;line-height:1.6;color:#6b827e">Ce lien est valable %d minutes et ne peut servir qu'une fois. Si vous n'êtes pas à l'origine de cette demande, ignorez cet email : votre mot de passe ne change pas.</p>
                      <p style="margin:16px 0 0;font-size:12px;color:#6b827e;word-break:break-all">Le bouton ne marche pas ? Copiez ce lien : %s</p>
                    </div>
                  </div>
                </div>""".formatted(HtmlUtils.htmlEscape(hello), safeLink, minutes, safeLink);

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject("Evolio — réinitialisation de votre mot de passe");
            helper.setText(text, html);
            mailSender.send(message);
            return true;
        } catch (MailAuthenticationException e) {
            log.error("SMTP login refused: check spring.mail.username / spring.mail.password in mail.properties ({})", e.getMessage());
            return false;
        } catch (MailException | MessagingException e) {
            // ex. expéditeur non validé chez Brevo, serveur injoignable, port bloqué…
            log.error("Password reset email to {} could not be sent (from {}): {}", to, from, e.getMessage());
            return false;
        }
    }
}
