package com.flowforge.worker.service.handler;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.flowforge.worker.dto.TaskCommand;

@Component
public class HttpTaskHandler implements TaskHandler {

    private final RestClient restClient;

    public HttpTaskHandler(RestClient.Builder builder) {
        this.restClient = builder.build();
    }

    @Override
    public String getSupportedType() {
        return "HTTP";
    }

    @Override
    public Map<String, Object> execute(TaskCommand command) {

        Map<String, Object> config = command.configuration();

        String url = (String) config.get("url");
        String method = (String) config.getOrDefault("method", "GET");

        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("HTTP node URL is required");
        }

        HttpMethod httpMethod = HttpMethod.valueOf(method.toUpperCase());

        Object response = restClient.method(httpMethod)
                .uri(url)
                .retrieve()
                .body(Object.class);

        Map<String, Object> output = new HashMap<>();
        output.put("status", "SUCCESS");
        output.put("response", response);

        return output;
    }
}

// This is our initial HTTP handler.
// Later we'll add request headers, body, timeouts, authentication and SSRF protection.
