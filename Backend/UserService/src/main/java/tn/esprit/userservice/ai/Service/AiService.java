package tn.esprit.userservice.ai.Service;

import tn.esprit.userservice.Exceptions.ServiceUnavailableException;
import tn.esprit.userservice.ai.dto.ChatResponse;
import tn.esprit.userservice.ai.dto.OllamaChatRequest;
import tn.esprit.userservice.ai.DTO.OllamaChatResponse;
import tn.esprit.userservice.ai.dto.OllamaMessage;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
public class AiService {

    // Nombre de messages précédents envoyés à Ollama, et taille maximale de chacun
    static final int MAX_HISTORY = 20;
    static final int MAX_MESSAGE_LENGTH = 4000;

    // Consigne donnée au modèle avant chaque conversation
    static final String SYSTEM_PROMPT = """
            Tu es l'assistant d'Evolio, une plateforme d'apprentissage en ligne \
            (cours, quiz, compétences, certificats, portfolio).
            Réponds en français, sauf si l'utilisateur écrit dans une autre langue.
            Sois clair, bienveillant et concis. Aide à apprendre, à réviser, \
            à préparer un CV ou un portfolio et à choisir des compétences à développer.
            Si tu ne sais pas, dis-le simplement.""";

    private final RestClient restClient;
    private final String model;

    // Configuration du client HTTP
    @Autowired
    public AiService(
            @Value("${ollama.base-url:http://localhost:11434}") String ollamaBaseUrl,
            @Value("${ollama.model:llama3.2:3b}") String model,
            @Value("${ollama.timeout:120s}") Duration timeout
    ) {
        this(RestClient.builder().requestFactory(requestFactory(timeout)), ollamaBaseUrl, model);
    }

    // Utilisé par les tests pour simuler Ollama
    AiService(RestClient.Builder builder, String ollamaBaseUrl, String model) {
        this.restClient = builder.baseUrl(ollamaBaseUrl).build();
        this.model = model;
    }

    private static SimpleClientHttpRequestFactory requestFactory(Duration timeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(timeout); // un petit modèle local peut mettre du temps à répondre
        return factory;
    }

    // Envoyer une question seule à Ollama
    public ChatResponse askQuestion(String question) {
        return askQuestion(question, List.of());
    }

    // Envoyer une question à Ollama, avec les messages précédents de la conversation
    public ChatResponse askQuestion(String question, List<OllamaMessage> history) {

        OllamaChatRequest ollamaRequest = new OllamaChatRequest(
                model,
                buildMessages(question, history),
                false
        );

        try {

            // Envoyer la requête HTTP POST à Ollama
            OllamaChatResponse ollamaResponse = restClient.post()
                    .uri("/api/chat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(ollamaRequest)
                    .retrieve()
                    .body(OllamaChatResponse.class);

            // Vérifier la réponse
            if (ollamaResponse == null || ollamaResponse.message() == null
                    || ollamaResponse.message().content() == null
                    || ollamaResponse.message().content().isBlank()) {

                throw new ServiceUnavailableException(
                        "Ollama n'a pas retourné de réponse valide.", null
                );
            }

            // Retourner la réponse du modèle à notre API
            return new ChatResponse(question, ollamaResponse.message().content().trim());

        } catch (HttpClientErrorException.NotFound exception) {

            throw new ServiceUnavailableException(
                    "Le modèle " + model + " n'est pas installé. Lancez : ollama pull " + model,
                    exception
            );

        } catch (RestClientException exception) {

            throw new ServiceUnavailableException(
                    "Impossible de communiquer avec Ollama. Vérifiez qu'il est lancé (ollama serve).",
                    exception
            );
        }
    }

    // Consigne + derniers messages valides de la conversation + nouvelle question
    static List<OllamaMessage> buildMessages(String question, List<OllamaMessage> history) {

        List<OllamaMessage> previous = (history == null ? List.<OllamaMessage>of() : history).stream()
                .filter(Objects::nonNull)
                // seuls les rôles user et assistant viennent du navigateur : pas de fausse consigne "system"
                .filter(m -> "user".equals(m.role()) || "assistant".equals(m.role()))
                .filter(m -> m.content() != null && !m.content().isBlank())
                .map(m -> new OllamaMessage(m.role(), truncate(m.content())))
                .toList();

        List<OllamaMessage> messages = new ArrayList<>();
        messages.add(new OllamaMessage("system", SYSTEM_PROMPT));
        messages.addAll(previous.subList(Math.max(0, previous.size() - MAX_HISTORY), previous.size()));
        messages.add(new OllamaMessage("user", question.trim()));
        return messages;
    }

    private static String truncate(String text) {
        String value = text.trim();
        return value.length() <= MAX_MESSAGE_LENGTH ? value : value.substring(0, MAX_MESSAGE_LENGTH);
    }
}
