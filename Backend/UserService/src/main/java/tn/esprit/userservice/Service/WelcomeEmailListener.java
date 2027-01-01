package tn.esprit.userservice.Service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

/**
 * Envoie l'email de bienvenue après la création d'un compte.
 * En arrière-plan (@Async) : l'inscription répond tout de suite, et un échec
 * d'envoi (Brevo indisponible…) n'empêche jamais la création du compte.
 */
@Slf4j
@Component
public class WelcomeEmailListener {

    private final WelcomeMailer mailer;
    private final boolean enabled;

    public WelcomeEmailListener(WelcomeMailer mailer,
                                @Value("${app.mail.welcome.enabled:true}") boolean enabled) {
        this.mailer = mailer;
        this.enabled = enabled;
    }

    @Async
    @EventListener
    public void onAccountCreated(AccountCreatedEvent event) {
        if (!enabled) {
            return;
        }
        if (mailer.send(event.email(), event.firstName())) {
            log.info("Welcome email sent to {}", event.email());
        }
    }
}
