package com.practicando.app1;

// IMPORTS NECESARIOS
import com.practicando.app1.dto.AgentResponse;
import com.practicando.app1.dto.ChatRequest;
import com.practicando.app1.dto.PaymentRequiredResponse;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/agent")
@CrossOrigin(origins = "*")
public class AgentController {

    @Value("${groq.api.key}")
    private String groqApiKey;
    
    private final String GROQ_URL = "https://api.groq.com/openai/v1/chat/completions";

    @Value("${elevenlabs.api.key}")
    private String elevenLabsApiKey;

    @Value("${elevenlabs.voice.id}")
    private String voiceId;

    @Autowired
    private SolanaVerificationService solanaService;

    @PostMapping("/ask")
    public ResponseEntity<?> askAgent(@RequestBody ChatRequest request) {

        String query = (request.getQuery() != null) ? request.getQuery() : "";

        // 1. LÓGICA PREMIUM: ¿Pregunta por la Antártida?
        if (query.toLowerCase().contains("in audio") || query.toLowerCase().contains("in audio")) {
            // Si NO ha enviado firma (pago), lanzamos el 402
            if (request.getSignature() == null || request.getSignature().isEmpty()) {
                return ResponseEntity.status(402)
                        .body(new PaymentRequiredResponse(
                                "RES_001",
                                0.005,
                                "Access to Antarctica Sensors required"));
            }

            // HITO B: Verificación on-chain en Solana Devnet
            try {
                boolean isTxValid = solanaService.verifyPayment(
                        request.getSignature(),
                        "DwkkmbrWr1z35JVxtLHH45rAyMVLyvML5jEcRnpnEAtd", // Bóveda (Vault)
                        5000000L // 0.005 SOL
                );
            } catch (Exception e) {
                return ResponseEntity.status(400)
                        .body(new AgentResponse("Error de Validación x402: " + e.getMessage(), null));
            }
            query = query.replace("in audio", "");
            // Si el pago es exitoso, generamos la data premium y su audio
            String textResponse = llamarGroq(query);
            byte[] audioContent = callElevenLabs(textResponse);

            String audioBase64 = audioContent != null
                    ? "data:audio/mpeg;base64," + java.util.Base64.getEncoder().encodeToString(audioContent)
                    : null;

            return ResponseEntity.ok(new AgentResponse(
                    textResponse,
                    audioBase64));
        }

        // 2. LÓGICA GRATIS: Consultar a la IA de Groq
        String respuestaIA = llamarGroq(query);
        return ResponseEntity.ok(new AgentResponse(respuestaIA, null));
    }

    // MÉTODO AUXILIAR PARA HABLAR CON LA IA
    private String llamarGroq(String userText) {
        try {
            RestTemplate restTemplate = new RestTemplate();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(groqApiKey);

            // Armamos el JSON para Groq
            Map<String, Object> body = new HashMap<>();
            body.put("model", "llama-3.1-8b-instant");

            Map<String, String> systemMessage = new HashMap<>();
            systemMessage.put("role", "system");
            systemMessage.put("content", "Eres un asistente de VNode. Responde de forma breve y profesional.");

            Map<String, String> userMessage = new HashMap<>();
            userMessage.put("role", "user");
            userMessage.put("content", userText);

            body.put("messages", Arrays.asList(systemMessage, userMessage));

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

            // Enviamos la petición
            Map responseBody = restTemplate.postForObject(GROQ_URL, entity, Map.class);

            // Extraemos el texto de la respuesta
            List<Map<String, Object>> choices = (List<Map<String, Object>>) responseBody.get("choices");
            Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");

            return (String) message.get("content");

        } catch (Exception e) {
            e.printStackTrace();
            return "Error al contactar con la IA de Groq: " + e.getMessage();
        }
    }

    // Auxiliar de audio
    private byte[] callElevenLabs(String text) {
        String url = "https://api.elevenlabs.io/v1/text-to-speech/" + voiceId;
        RestTemplate restTemplate = new RestTemplate();

        HttpHeaders headers = new HttpHeaders();
        headers.set("xi-api-key", elevenLabsApiKey);
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> body = new HashMap<>();
        body.put("text", text);
        body.put("model_id", "eleven_multilingual_v2");

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
        return restTemplate.postForObject(url, entity, byte[].class);
    }
}