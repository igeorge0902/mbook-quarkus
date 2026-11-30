package com.jeet.broadcasting;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@ApplicationScoped
public class ActiveSessionResolver {
    @ConfigProperty(name = "active-sessions.url")
    String url;

    @ConfigProperty(name = "active-sessions.path")
    String path;

    @Inject
    ObjectMapper mapper;

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();

    /**
     * Fresh device-to-distinct-user snapshot. An unreachable endpoint, non-200 status or unparsable
     * JSON fails closed; rows without a nonblank deviceId and user are skipped.
     */
    public Map<String, Set<String>> deviceUsers() {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url + path)).timeout(Duration.ofSeconds(2)).GET().build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IllegalStateException("Active sessions HTTP " + response.statusCode());
            }
            JsonNode root = mapper.readTree(response.body());
            Map<String, Set<String>> result = new HashMap<>();
            for (JsonNode row : root) {
                String device = row.path("deviceId").asText("");
                String user = row.path("user").asText("");
                if (!device.isBlank() && !user.isBlank()) {
                    result.computeIfAbsent(device, ignored -> new HashSet<>()).add(user);
                }
            }
            return result;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Active sessions lookup interrupted", e);
        } catch (IOException | IllegalArgumentException e) {
            throw new IllegalStateException("Active sessions lookup failed", e);
        }
    }
}
