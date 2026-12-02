package com.example.spacecatsmarket.dto;

import com.example.spacecatsmarket.domain.Order;
import com.example.spacecatsmarket.domain.OrderEntry;
import com.example.spacecatsmarket.domain.Product;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record OrderRequestDto(@NotEmpty @Valid List<Line> lines) {

    public record Line(@NotNull UUID productId, @Min(1) @Max(10_000) int quantity) {
    }

    /** The same product listed twice becomes one line with the summed quantity. */
    public Order toDomain() {
        Map<UUID, Integer> quantities = new LinkedHashMap<>();
        lines.forEach(l -> quantities.merge(l.productId(), l.quantity(), Integer::sum));
        return Order.builder()
                .entries(quantities.entrySet().stream()
                        .map(e -> OrderEntry.builder()
                                .product(Product.builder().id(e.getKey()).build())
                                .quantity(e.getValue()).build())
                        .toList())
                .build();
    }
}
