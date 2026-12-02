package com.example.spacecatsmarket.dto;

import com.example.spacecatsmarket.domain.Order;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record OrderDto(UUID id, LocalDateTime createdAt, List<Line> lines) {

    public record Line(UUID productId, String productName, int quantity) {
    }

    public static OrderDto from(Order order) {
        return new OrderDto(order.getId(), order.getCreatedAt(), order.getEntries().stream()
                .map(e -> new Line(e.getProduct().getId(), e.getProduct().getName(), e.getQuantity()))
                .toList());
    }
}
