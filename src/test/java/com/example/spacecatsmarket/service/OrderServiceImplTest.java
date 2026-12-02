package com.example.spacecatsmarket.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.example.spacecatsmarket.domain.Order;
import com.example.spacecatsmarket.domain.OrderEntry;
import com.example.spacecatsmarket.domain.PopularProduct;
import com.example.spacecatsmarket.domain.Product;
import com.example.spacecatsmarket.exception.OrderNotFoundException;
import com.example.spacecatsmarket.repository.OrderRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("OrderServiceImpl")
class OrderServiceImplTest {

    private static final UUID ORDER_ID = UUID.randomUUID();

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private OrderServiceImpl orderService;

    @Test
    void placeOrderAssignsNewIdAndCreationTime() {
        List<OrderEntry> entries = List.of(OrderEntry.builder()
                .product(Product.builder().id(UUID.randomUUID()).build()).quantity(2).build());
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        Order placed = orderService.placeOrder(Order.builder().entries(entries).build());

        assertThat(placed.getId()).isNotNull();
        assertThat(placed.getCreatedAt()).isNotNull();
        assertThat(placed.getEntries()).isEqualTo(entries);
    }

    @Test
    void getOrderReturnsFoundOrder() {
        Order order = Order.builder().id(ORDER_ID).build();
        when(orderRepository.findByNumber(ORDER_ID)).thenReturn(Optional.of(order));

        assertThat(orderService.getOrder(ORDER_ID)).isSameAs(order);
    }

    @Test
    void getOrderThrowsWhenMissing() {
        when(orderRepository.findByNumber(ORDER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.getOrder(ORDER_ID)).isInstanceOf(OrderNotFoundException.class);
    }

    @Test
    void updateOrderReplacesEntries() {
        List<OrderEntry> entries = List.of(OrderEntry.builder()
                .product(Product.builder().id(UUID.randomUUID()).build()).quantity(1).build());
        Order updated = Order.builder().id(ORDER_ID).entries(entries).build();
        when(orderRepository.replaceEntries(ORDER_ID, entries)).thenReturn(Optional.of(updated));

        assertThat(orderService.updateOrder(ORDER_ID, Order.builder().entries(entries).build()))
                .isSameAs(updated);
    }

    @Test
    void updateOrderThrowsWhenMissing() {
        when(orderRepository.replaceEntries(ORDER_ID, List.of())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.updateOrder(ORDER_ID, Order.builder().entries(List.of()).build()))
                .isInstanceOf(OrderNotFoundException.class);
    }

    @Test
    void deleteOrderThrowsWhenMissing() {
        when(orderRepository.deleteByNumber(ORDER_ID)).thenReturn(false);

        assertThatThrownBy(() -> orderService.deleteOrder(ORDER_ID)).isInstanceOf(OrderNotFoundException.class);
    }

    @Test
    void deleteOrderSucceedsWhenFound() {
        when(orderRepository.deleteByNumber(ORDER_ID)).thenReturn(true);

        orderService.deleteOrder(ORDER_ID);
    }

    @Test
    void popularProductsAreDelegatedToRepository() {
        Instant since = Instant.now();
        List<PopularProduct> top = List.of(new PopularProduct("Star Ball", 3));
        when(orderRepository.findPopularProducts(since, 5)).thenReturn(top);

        assertThat(orderService.getPopularProducts(since, 5)).isEqualTo(top);
    }
}
