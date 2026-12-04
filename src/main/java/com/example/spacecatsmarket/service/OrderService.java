package com.example.spacecatsmarket.service;

import org.springframework.security.access.prepost.PreAuthorize;
import com.example.spacecatsmarket.domain.Order;
import com.example.spacecatsmarket.domain.PopularProduct;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface OrderService {

    Order placeOrder(Order order);

    Order getOrder(UUID id);

    /** Replaces the order's lines with those of {@code changes}. */
    Order updateOrder(UUID id, Order changes);

    @PreAuthorize("hasRole('ADMIN')")
    void deleteOrder(UUID id);

    List<PopularProduct> getPopularProducts(Instant since, int limit);
}
