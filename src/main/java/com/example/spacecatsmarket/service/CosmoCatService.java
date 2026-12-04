package com.example.spacecatsmarket.service;

import com.example.spacecatsmarket.feature.FeatureToggle;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class CosmoCatService {

    @FeatureToggle("cosmoCats")
    public List<String> getCosmoCats() {
        return List.of("Nebula", "Comet", "Pulsar");
    }
}
