package com.example.spacecatsmarket.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.spacecatsmarket.TestcontainersConfig;
import com.example.spacecatsmarket.domain.Category;
import com.example.spacecatsmarket.domain.Order;
import com.example.spacecatsmarket.domain.OrderEntry;
import com.example.spacecatsmarket.domain.Product;
import com.example.spacecatsmarket.service.OrderService;
import com.example.spacecatsmarket.service.ProductService;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@Import(TestcontainersConfig.class)
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN")
class ReportControllerIT {

    private static final String URL = "/api/v1/reports/popular-products";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ProductService productService;
    @Autowired
    private OrderService orderService;

    @Test
    void reportListsMostBoughtProductFirst() throws Exception {
        Product product = productService.createProduct(Product.builder()
                .name("Report Star " + UUID.randomUUID()).price(BigDecimal.ONE)
                .category(Category.builder().id(UUID.fromString("11111111-1111-1111-1111-111111111111")).build())
                .build());
        // 1_000_000 beats whatever other tests left in the shared database
        orderService.placeOrder(Order.builder()
                .entries(List.of(OrderEntry.builder().product(product).quantity(1_000_000).build())).build());

        mockMvc.perform(get(URL).param("limit", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value(product.getName()))
                .andExpect(jsonPath("$[0].totalQuantity").value(1_000_000));
    }

    @Test
    void futureSinceGivesEmptyReport() throws Exception {
        mockMvc.perform(get(URL).param("since", "2999-01-01T00:00:00Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void rejectsOutOfRangeLimit() throws Exception {
        mockMvc.perform(get(URL).param("limit", "0")).andExpect(status().isBadRequest());
    }
}
