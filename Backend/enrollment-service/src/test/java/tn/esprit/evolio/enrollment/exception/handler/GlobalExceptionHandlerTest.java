package tn.esprit.evolio.enrollment.exception.handler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tn.esprit.evolio.enrollment.controller.PaymentController;
import tn.esprit.evolio.enrollment.service.PaymentService;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests du mapping HTTP de GlobalExceptionHandler sur la couche controller.
 *
 * Stratégie : MockMvc standalone (aucun contexte Spring, aucune base de données),
 * avec PaymentController réel et PaymentService mocké. Le GlobalExceptionHandler
 * est branché via setControllerAdvice(), reproduisant le comportement du
 * @RestControllerAdvice en production.
 *
 * Contexte : avant l'ajout des handlers dédiés, un GET /api/payments sans
 * learnerId (ou avec un UUID malformé) était intercepté par le filet de
 * sécurité @ExceptionHandler(Exception.class) et renvoyait un HTTP 500
 * trompeur au lieu d'un 400.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("GlobalExceptionHandler — paramètres de requête invalides")
class GlobalExceptionHandlerTest {

    private static final String LEARNER_ID = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa";

    @Mock
    private PaymentService paymentService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new PaymentController(paymentService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    // =========================================================================
    // Contrôle positif — câblage du controller et du handler
    // =========================================================================

    @Test
    @DisplayName("OK-01 : learnerId valide et fourni → 200, le service est appelé")
    void getPayments_withValidLearnerId_returns200() throws Exception {
        when(paymentService.getPaymentsByLearner(any(UUID.class))).thenReturn(List.of());

        mockMvc.perform(get("/api/payments").param("learnerId", LEARNER_ID))
                .andExpect(status().isOk());

        verify(paymentService).getPaymentsByLearner(any(UUID.class));
    }

    // =========================================================================
    // MissingServletRequestParameterException → 400
    // =========================================================================

    @Test
    @DisplayName("MP-01 : GET /api/payments sans learnerId → 400 (et non 500), service jamais appelé")
    void getPayments_withoutLearnerId_returns400() throws Exception {
        mockMvc.perform(get("/api/payments"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(
                        "Paramètre obligatoire manquant : learnerId"));

        verify(paymentService, never()).getPaymentsByLearner(any(UUID.class));
    }

    // =========================================================================
    // MethodArgumentTypeMismatchException → 400
    // =========================================================================

    @Test
    @DisplayName("TM-01 : learnerId non UUID → 400 (et non 500), service jamais appelé")
    void getPayments_withMalformedLearnerId_returns400() throws Exception {
        mockMvc.perform(get("/api/payments").param("learnerId", "not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(
                        "Valeur invalide pour le paramètre : learnerId"));

        verify(paymentService, never()).getPaymentsByLearner(any(UUID.class));
    }

    @Test
    @DisplayName("TM-02 : {id} non UUID sur GET /api/payments/{id} → 400 (et non 500)")
    void getPaymentById_withMalformedId_returns400() throws Exception {
        mockMvc.perform(get("/api/payments/not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(
                        "Valeur invalide pour le paramètre : id"));

        verify(paymentService, never()).getPaymentById(any(UUID.class));
    }
}
