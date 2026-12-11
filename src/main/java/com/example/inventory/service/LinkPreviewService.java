package com.example.inventory.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Map;

@Service
public class LinkPreviewService {

    private final RestTemplate restTemplate;
    private final List<String> allowedHosts;

    public LinkPreviewService(RestTemplate restTemplate,
                              @Value("${inventory.preview.allowed-hosts:example.com}") List<String> allowedHosts) {
        this.restTemplate = restTemplate;
        this.allowedHosts = allowedHosts;
    }

    public Map<String, Object> preview(String url) {
        URI parsed;
        try {
            parsed = new URI(url);
        } catch (URISyntaxException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid URL");
        }
        String requestedHost = parsed.getHost();
        if (!"https".equalsIgnoreCase(parsed.getScheme()) || requestedHost == null || parsed.getUserInfo() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "URL not allowed");
        }
        String safeHost = allowedHosts.stream()
                .filter(h -> h.equalsIgnoreCase(requestedHost))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "URL host not allowed"));
        URI target = UriComponentsBuilder.newInstance()
                .scheme("https")
                .host(safeHost)
                .build()
                .toUri();
        String body = restTemplate.getForObject(target, String.class);
        String snippet = body == null ? "" : body.substring(0, Math.min(body.length(), 200));
        return Map.of("url", url, "length", body == null ? 0 : body.length(), "snippet", snippet);
    }
}
