package com.example.spacecatsmarket.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.spacecatsmarket.TestcontainersConfig;
import com.example.spacecatsmarket.domain.Category;
import com.example.spacecatsmarket.domain.Order;
import com.example.spacecatsmarket.domain.OrderEntry;
import com.example.spacecatsmarket.domain.Product;
import com.example.spacecatsmarket.exception.OrderNotFoundException;
import com.example.spacecatsmarket.exception.UnknownReferenceException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;

@SpringBootTest
@Import(TestcontainersConfig.class)
@WithMockUser(roles = "ADMIN")
class OrderServiceIT {

    private static final UUID YARN = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Autowired
    private OrderService orderService;
    @Autowired
    private ProductService productService;

    @Test
    void placeGetAndDeleteOrder() {
        Product product = productService.createProduct(Product.builder()
                .name("Service Star " + UUID.randomUUID()).price(BigDecimal.TEN)
                .category(Category.builder().id(YARN).build()).build());

        Order placed = orderService.placeOrder(Order.builder()
                .entries(List.of(OrderEntry.builder().product(product).quantity(7).build())).build());

        assertThat(orderService.getOrder(placed.getId()).getEntries()).hasSize(1);
        assertThat(orderService.getPopularProducts(Instant.now().minusSeconds(60), 100))
                .anyMatch(p -> p.name().equals(product.getName()) && p.totalQuantity() == 7);

        orderService.deleteOrder(placed.getId());
        assertThatThrownBy(() -> orderService.getOrder(placed.getId())).isInstanceOf(OrderNotFoundException.class);
        assertThatThrownBy(() -> orderService.deleteOrder(placed.getId())).isInstanceOf(OrderNotFoundException.class);
    }

    @Test
    void orderWithUnknownProductFails() {
        Product ghost = Product.builder().id(UUID.randomUUID()).build();
        assertThatThrownBy(() -> orderService.placeOrder(Order.builder()
                .entries(List.of(OrderEntry.builder().product(ghost).quantity(1).build())).build()))
                .isInstanceOf(UnknownReferenceException.class);
    }
}
