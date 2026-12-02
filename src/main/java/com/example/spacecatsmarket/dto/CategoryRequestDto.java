package com.example.spacecatsmarket.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequestDto(@NotBlank @Size(min = 2, max = 100) String name) {
}
