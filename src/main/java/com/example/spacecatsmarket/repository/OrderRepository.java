package com.example.spacecatsmarket.repository;

import com.example.spacecatsmarket.domain.Order;
import com.example.spacecatsmarket.domain.OrderEntry;
import com.example.spacecatsmarket.domain.PopularProduct;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepository {

    Order save(Order order);

    Optional<Order> findByNumber(UUID number);

    /** Replaces all lines of the order. Returns empty when no order has this number. */
    Optional<Order> replaceEntries(UUID number, List<OrderEntry> entries);

    boolean deleteByNumber(UUID number);

    /** Best-selling products since {@code since}, most bought first. */
    List<PopularProduct> findPopularProducts(Instant since, int limit);
}
