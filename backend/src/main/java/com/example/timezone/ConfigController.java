package com.example.timezone;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Runtime settings for the frontend, so the Google client id can change without a rebuild. */
@RestController
public class ConfigController {

    @Value("${app.google.client-id:}")
    private String googleClientId;

    @GetMapping("/api/config")
    public Map<String, String> config() {
        return Map.of("googleClientId", googleClientId);
    }
}
