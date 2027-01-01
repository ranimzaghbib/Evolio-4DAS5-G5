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

/** Email "Bienvenue sur Evolio" envoyé après la création d'un compte (version texte + HTML) */
@Slf4j
@Component
public class WelcomeMailer {

    static final String SUBJECT = "Bienvenue sur Evolio !";

    private final JavaMailSender mailSender;
    private final String from;
    private final String frontendUrl;

    public WelcomeMailer(JavaMailSender mailSender,
                         @Value("${app.mail.from}") String from,
                         @Value("${app.frontend-url}") String frontendUrl) {
        this.mailSender = mailSender;
        this.from = from;
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
    }

    /** false si l'email n'a pas pu partir (serveur SMTP injoignable, identifiants refusés…) */
    public boolean send(String to, String firstName) {

        String hello = firstName == null || firstName.isBlank() ? "Bonjour," : "Bonjour " + firstName.trim() + ",";
        String coursesLink = frontendUrl + "/course-service/index.html";
        String profileLink = frontendUrl + "/user-service/index.html";

        String text = hello + "\n\n"
                + "Bienvenue sur Evolio ! Votre compte est prêt.\n\n"
                + "Pour bien commencer :\n"
                + "  1. Complétez votre profil : " + profileLink + "\n"
                + "  2. Explorez les formations : " + coursesLink + "\n"
                + "  3. Testez vos connaissances avec les quiz.\n\n"
                + "Vous vous connectez avec cette adresse email et le mot de passe choisi à l'inscription.\n\n"
                + "Bon apprentissage,\n"
                + "L'équipe Evolio";

        String html = """
                <div style="background:#f8faf8;padding:32px 16px;font-family:Arial,Helvetica,sans-serif;color:#142d2c">
                  <div style="max-width:520px;margin:0 auto;background:#ffffff;border:1px solid #e3ede7;border-radius:24px;overflow:hidden">
                    <div style="background:#108072;padding:22px 28px;font-size:24px;font-weight:800;color:#ffffff">
                      evolio<span style="color:#d4f259">.</span>
                    </div>
                    <div style="padding:28px">
                      <h1 style="margin:0 0 14px;font-size:22px">Bienvenue sur Evolio !</h1>
                      <p style="margin:0 0 12px;line-height:1.6">%s</p>
                      <p style="margin:0 0 20px;line-height:1.6;color:#6b827e">Votre compte est prêt. Apprenez à votre rythme, suivez votre progression et construisez votre portfolio.</p>
                      <table role="presentation" style="border-collapse:collapse;margin:0 0 24px">
                        <tr><td style="padding:6px 12px 6px 0;font-weight:700;color:#108072">1</td><td style="padding:6px 0;line-height:1.5">Complétez votre profil (spécialité, compétences, photo)</td></tr>
                        <tr><td style="padding:6px 12px 6px 0;font-weight:700;color:#108072">2</td><td style="padding:6px 0;line-height:1.5">Explorez les formations et inscrivez-vous</td></tr>
                        <tr><td style="padding:6px 12px 6px 0;font-weight:700;color:#108072">3</td><td style="padding:6px 0;line-height:1.5">Testez vos connaissances avec les quiz</td></tr>
                      </table>
                      <a href="%s" style="display:inline-block;background:#d4f259;color:#142d2c;text-decoration:none;font-weight:700;padding:14px 24px;border-radius:14px">Découvrir les formations</a>
                      <a href="%s" style="display:inline-block;margin-left:8px;color:#108072;text-decoration:none;font-weight:700;padding:14px 8px">Compléter mon profil</a>
                      <p style="margin:24px 0 0;font-size:13px;line-height:1.6;color:#6b827e">Vous vous connectez avec cette adresse email et le mot de passe choisi à l'inscription. Si vous n'avez pas créé de compte Evolio, ignorez cet email.</p>
                    </div>
                  </div>
                </div>""".formatted(HtmlUtils.htmlEscape(hello), HtmlUtils.htmlEscape(coursesLink), HtmlUtils.htmlEscape(profileLink));

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(SUBJECT);
            helper.setText(text, html);
            mailSender.send(message);
            return true;
        } catch (MailAuthenticationException e) {
            log.error("SMTP login refused: check spring.mail.username / spring.mail.password in mail.properties ({})", e.getMessage());
            return false;
        } catch (MailException | MessagingException e) {
            log.error("Welcome email to {} could not be sent (from {}): {}", to, from, e.getMessage());
            return false;
        }
    }
}
