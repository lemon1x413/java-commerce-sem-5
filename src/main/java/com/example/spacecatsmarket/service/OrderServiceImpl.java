package com.example.spacecatsmarket.service;

import com.example.spacecatsmarket.domain.Order;
import com.example.spacecatsmarket.domain.PopularProduct;
import com.example.spacecatsmarket.exception.OrderNotFoundException;
import com.example.spacecatsmarket.repository.OrderRepository;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;

    @Override
    @Transactional
    public Order placeOrder(Order order) {
        return orderRepository.save(Order.builder()
                .id(UUID.randomUUID())
                .entries(order.getEntries())
                .createdAt(LocalDateTime.now(ZoneOffset.UTC))
                .build());
    }

    @Override
    public Order getOrder(UUID id) {
        return orderRepository.findByNumber(id).orElseThrow(() -> new OrderNotFoundException(id));
    }

    @Override
    @Transactional
    public Order updateOrder(UUID id, Order changes) {
        return orderRepository.replaceEntries(id, changes.getEntries())
                .orElseThrow(() -> new OrderNotFoundException(id));
    }

    @Override
    @Transactional
    public void deleteOrder(UUID id) {
        if (!orderRepository.deleteByNumber(id)) {
            throw new OrderNotFoundException(id);
        }
    }

    @Override
    public List<PopularProduct> getPopularProducts(Instant since, int limit) {
        return orderRepository.findPopularProducts(since, limit);
    }
}
