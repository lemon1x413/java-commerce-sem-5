package com.example.spacecatsmarket.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.spacecatsmarket.TestcontainersConfig;
import com.example.spacecatsmarket.domain.Category;
import com.example.spacecatsmarket.domain.Product;
import com.example.spacecatsmarket.service.ProductService;
import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@Import(TestcontainersConfig.class)
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN")
class OrderControllerIT {

    private static final String URL = "/api/v1/orders";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ProductService productService;

    @Test
    void createGetUpdateDeleteRoundTrip() throws Exception {
        Product first = newProduct();
        Product second = newProduct();

        // the same product twice is merged into one line: 2 + 3 = 5
        String response = place(line(first, 2), line(first, 3))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString(URL + "/")))
                .andExpect(jsonPath("$.lines", hasSize(1)))
                .andExpect(jsonPath("$.lines[0].quantity").value(5))
                .andExpect(jsonPath("$.lines[0].productName").value(first.getName()))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(response, "$.id");

        mockMvc.perform(get(URL + "/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.lines[0].quantity").value(5));

        // replacing the lines may reuse the same product: must not clash with the old row
        mockMvc.perform(put(URL + "/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content(body(line(first, 1), line(second, 4))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lines", hasSize(2)));

        mockMvc.perform(delete(URL + "/{id}", id)).andExpect(status().isNoContent());
        mockMvc.perform(get(URL + "/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void unknownProductReturns400() throws Exception {
        place("{\"productId\":\"" + UUID.randomUUID() + "\",\"quantity\":1}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/unknown-product"));
    }

    @Test
    void invalidBodyIsRejected() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{\"lines\":[]}"))
                .andExpect(status().isBadRequest());
        place("{\"productId\":\"" + UUID.randomUUID() + "\",\"quantity\":0}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("quantity")));
    }

    @Test
    void unknownOrderReturns404() throws Exception {
        UUID unknown = UUID.randomUUID();
        mockMvc.perform(get(URL + "/{id}", unknown)).andExpect(status().isNotFound());
        mockMvc.perform(put(URL + "/{id}", unknown).contentType(MediaType.APPLICATION_JSON)
                .content(body("{\"productId\":\"" + UUID.randomUUID() + "\",\"quantity\":1}")))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete(URL + "/{id}", unknown)).andExpect(status().isNotFound());
    }

    private Product newProduct() {
        return productService.createProduct(Product.builder()
                .name("Order Star " + UUID.randomUUID()).price(BigDecimal.TEN)
                .category(Category.builder().id(UUID.fromString("11111111-1111-1111-1111-111111111111")).build())
                .build());
    }

    private static String line(Product product, int quantity) {
        return "{\"productId\":\"" + product.getId() + "\",\"quantity\":" + quantity + "}";
    }

    private static String body(String... lines) {
        return "{\"lines\":[" + String.join(",", lines) + "]}";
    }

    private ResultActions place(String... lines) throws Exception {
        return mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(body(lines)));
    }
}
