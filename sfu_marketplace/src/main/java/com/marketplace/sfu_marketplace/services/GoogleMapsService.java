package com.marketplace.sfu_marketplace.services;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

@Service
public class GoogleMapsService {

    @Value("${google.maps.api-key}")
    private String apiKey;

    private final HttpClient httpClient;
    private final JsonMapper objectMapper;

    public GoogleMapsService(JsonMapper objectMapper) {
        this.httpClient = HttpClient.newHttpClient();
        this.objectMapper = objectMapper;
    }

    public double[] geocodeAddress(String address)
            throws IOException, InterruptedException {

        String encodedAddress =
                URLEncoder.encode(address, StandardCharsets.UTF_8);

        String url =
                "https://geocode.googleapis.com/v4/geocode/address/"
                + encodedAddress;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("X-Goog-Api-Key", apiKey)
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() != 200) {
            throw new IOException(
                    "Google Geocoding API returned status "
                    + response.statusCode()
            );
        }

        JsonNode root = objectMapper.readTree(response.body());
        JsonNode results = root.path("results");

        if (!results.isArray() || results.isEmpty()) {
            throw new IOException(
                    "Google could not find that location."
            );
        }

        JsonNode location = results.get(0).path("location");

        if (!location.has("latitude")
                || !location.has("longitude")) {
            throw new IOException(
                    "Google did not return coordinates."
            );
        }

        double latitude = location.get("latitude").asDouble();
        double longitude = location.get("longitude").asDouble();

        return new double[] { latitude, longitude };
    }
}
