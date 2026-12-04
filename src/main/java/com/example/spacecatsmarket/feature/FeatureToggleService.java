package com.example.spacecatsmarket.feature;

import java.util.HashMap;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@ConfigurationProperties
public class FeatureToggleService {

    // bound from feature.<name>.enabled
    private Map<String, Flag> feature = new HashMap<>();

    public Map<String, Flag> getFeature() {
        return feature;
    }

    public void setFeature(Map<String, Flag> feature) {
        this.feature = feature;
    }

    // a missing flag means off; names ignore case because env vars arrive lowercased
    public boolean isEnabled(String name) {
        return feature.entrySet().stream()
                .anyMatch(e -> e.getKey().equalsIgnoreCase(name) && e.getValue().enabled());
    }

    public record Flag(boolean enabled) {
    }
}
