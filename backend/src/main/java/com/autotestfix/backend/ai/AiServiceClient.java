package com.autotestfix.backend.ai;

import com.autotestfix.backend.ai.AiDtos.AiRequest;
import com.autotestfix.backend.ai.AiDtos.DiagnosisResponse;
import com.autotestfix.backend.ai.AiDtos.PatchResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;

/** Calls the Python AI service. The address can be changed with autotestfix.ai.base-url. */
@Component
public class AiServiceClient {

    private final RestClient restClient;
    private final String baseUrl;

    public AiServiceClient(@Value("${autotestfix.ai.base-url:http://localhost:8000}") String baseUrl) {
        this.baseUrl = baseUrl;
        // HTTP/1.1 only: it avoids upgrade problems with uvicorn.
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(90));
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    public DiagnosisResponse diagnose(AiRequest request) {
        return post("/diagnose", request, DiagnosisResponse.class);
    }

    public PatchResponse patch(AiRequest request) {
        return post("/patch", request, PatchResponse.class);
    }

    private <T> T post(String path, Object body, Class<T> type) {
        try {
            T result = restClient.post()
                    .uri(path)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(type);
            if (result == null) {
                throw new AiServiceException("The AI service returned an empty response.", null);
            }
            return result;
        } catch (RestClientException e) {
            throw new AiServiceException("Could not use the AI service at " + baseUrl
                    + ". Is it running? (" + e.getMessage() + ")", e);
        }
    }
}