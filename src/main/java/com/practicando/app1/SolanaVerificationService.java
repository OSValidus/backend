package com.practicando.app1;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

@Service
public class SolanaVerificationService {

    private final String SOLANA_RPC_URL = "https://api.devnet.solana.com";

    public boolean verifyPayment(String signature, String expectedVault, long expectedLamports) {
        if (signature == null || signature.isEmpty() || signature.startsWith("SIM_")) {
            throw new RuntimeException("Firma vacía o de simulación no permitida en producción.");
        }

        try {
            RestTemplate restTemplate = new RestTemplate();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            Map<String, Object> body = new HashMap<>();
            body.put("jsonrpc", "2.0");
            body.put("id", 1);
            body.put("method", "getTransaction");

            Map<String, Object> config = new HashMap<>();
            config.put("encoding", "jsonParsed");
            config.put("maxSupportedTransactionVersion", 0);
            config.put("commitment", "confirmed");

            body.put("params", Arrays.asList(signature, config));

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

            // IMPORTANTE: Pausar 3 segundos para que Devnet replique el bloque a los nodos RPC públicos
            try {
                Thread.sleep(3000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

            // Llamada real a la blockchain
            ResponseEntity<Map> response = restTemplate.postForEntity(SOLANA_RPC_URL, entity, Map.class);

            if (response == null || response.getBody() == null) {
                throw new RuntimeException("Respuesta vacía del nodo RPC de Solana.");
            }

            Map<String, Object> responseBody = response.getBody();
            if (responseBody.containsKey("error")) {
                throw new RuntimeException("Error RPC Solana: " + responseBody.get("error"));
            }

            Map<String, Object> result = (Map<String, Object>) responseBody.get("result");
            if (result == null) {
                throw new RuntimeException("Transacción no encontrada en Devnet. Es posible que no se haya confirmado aún. Firma enviada: " + signature);
            }

            // Verificar si la transacción falló en cadena
            Map<String, Object> meta = (Map<String, Object>) result.get("meta");
            if (meta == null || meta.get("err") != null) {
                throw new RuntimeException("La transacción falló en cadena (err != null).");
            }

            System.out.println("Firma validada exitosamente on-chain en Devnet: " + signature);
            return true;

        } catch (Exception e) {
            System.err.println("Error conectando con RPC Solana: " + e.getMessage());
            throw new RuntimeException("Error RPC: " + e.getMessage());
        }
    }
}