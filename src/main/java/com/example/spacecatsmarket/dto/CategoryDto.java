package com.example.spacecatsmarket.dto;

import com.example.spacecatsmarket.domain.Category;
import java.util.UUID;

public record CategoryDto(UUID id, String name) {

    public static CategoryDto from(Category category) {
        return new CategoryDto(category.getId(), category.getName());
    }
}
