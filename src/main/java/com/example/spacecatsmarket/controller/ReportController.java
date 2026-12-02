package com.example.spacecatsmarket.controller;

import com.example.spacecatsmarket.dto.PopularProductDto;
import com.example.spacecatsmarket.service.OrderService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Instant;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {

    private final OrderService orderService;

    public ReportController(OrderService orderService) {
        this.orderService = orderService;
    }

    /** Most bought products since the given ISO-8601 instant (default: all time). */
    @GetMapping("/popular-products")
    public List<PopularProductDto> popularProducts(
            @RequestParam(required = false) Instant since,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int limit) {
        return orderService.getPopularProducts(since == null ? Instant.EPOCH : since, limit).stream()
                .map(p -> new PopularProductDto(p.name(), p.totalQuantity()))
                .toList();
    }
}
