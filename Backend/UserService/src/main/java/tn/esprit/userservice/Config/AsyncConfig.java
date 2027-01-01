package tn.esprit.userservice.Config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/** Active @Async : l'email de bienvenue part en arrière-plan, sans ralentir l'inscription. */
@Configuration
@EnableAsync
public class AsyncConfig {
}
