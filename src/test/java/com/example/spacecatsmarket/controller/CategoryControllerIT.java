package com.example.spacecatsmarket.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.spacecatsmarket.TestcontainersConfig;
import com.jayway.jsonpath.JsonPath;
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
class CategoryControllerIT {

    private static final String URL = "/api/v1/categories";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void listReturnsSeededCategories() throws Exception {
        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(3))));
    }

    @Test
    void createGetRenameDeleteRoundTrip() throws Exception {
        String name = "Moon Rocks " + UUID.randomUUID();
        String response = create(name).andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString(URL + "/")))
                .andExpect(jsonPath("$.name").value(name))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(response, "$.id");

        mockMvc.perform(get(URL + "/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(name));

        mockMvc.perform(put(URL + "/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content(json("Renamed " + UUID.randomUUID())))
                .andExpect(status().isOk());

        mockMvc.perform(delete(URL + "/{id}", id)).andExpect(status().isNoContent());
        mockMvc.perform(get(URL + "/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void duplicateNameReturns409() throws Exception {
        String name = "Dup Category " + UUID.randomUUID();
        create(name).andExpect(status().isCreated());
        create(name).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("already exists")));
    }

    @Test
    void deletingCategoryWithProductsReturns409() throws Exception {
        mockMvc.perform(delete(URL + "/{id}", "11111111-1111-1111-1111-111111111111"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("has products")));
    }

    @Test
    void blankNameIsRejected() throws Exception {
        create(" ").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("Field 'name'")));
    }

    @Test
    void unknownIdReturns404() throws Exception {
        UUID unknown = UUID.randomUUID();
        mockMvc.perform(get(URL + "/{id}", unknown)).andExpect(status().isNotFound());
        mockMvc.perform(put(URL + "/{id}", unknown).contentType(MediaType.APPLICATION_JSON)
                .content(json("Whatever Name"))).andExpect(status().isNotFound());
        mockMvc.perform(delete(URL + "/{id}", unknown)).andExpect(status().isNotFound());
    }

    private ResultActions create(String name) throws Exception {
        return mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(json(name)));
    }

    private static String json(String name) {
        return "{\"name\":\"" + name + "\"}";
    }
}
