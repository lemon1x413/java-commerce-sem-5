package com.example.spacecatsmarket.domain;

import java.util.UUID;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class Category {
    private UUID id;
    private String name;
}
