package com.carcasbla.tienda;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class WebSmokeTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void homeLoadsWithProductsAndTeam() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Pet Shop")))
                .andExpect(content().string(containsString("Alimento Premium para Perros")))
                .andExpect(content().string(containsString("Laura Gomez")));
    }

    @Test
    void productPageLoads() throws Exception {
        mockMvc.perform(get("/product"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Products For Your Best Friends")));
    }

    @Test
    void apiReturnsProductAsJson() throws Exception {
        mockMvc.perform(get("/api/productos/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Alimento Premium para Perros"))
                .andExpect(jsonPath("$.photo").value("product-1.png"));
    }

    @Test
    void apiReturns404ForUnknownProduct() throws Exception {
        mockMvc.perform(get("/api/productos/99999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void cartAddUpdateAndDelete() throws Exception {
        mockMvc.perform(post("/cart/add").param("id", "1").param("quantity", "2"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.quantity").value(2))
                .andExpect(jsonPath("$.totalItems").value(2));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/cart/update").param("id", "1").param("quantity", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(5));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .delete("/cart/delete").param("id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void checkoutRedirectsWhenCartIsEmptyAndCompletesOrderWhenNotEmpty() throws Exception {
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(get("/cart/checkout").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart"));

        mockMvc.perform(post("/cart/add").session(session).param("id", "1").param("quantity", "1"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/cart/checkout").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Finalizar pedido")))
                .andExpect(content().string(containsString("Alimento Premium para Perros")));

        mockMvc.perform(post("/cart/checkout").session(session)
                        .param("name", "Laura Gómez")
                        .param("email", "laura@ejemplo.com")
                        .param("address", "Calle Mayor 12")
                        .param("city", "Madrid")
                        .param("postalCode", "28013"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("¡Pedido confirmado!")))
                .andExpect(content().string(containsString("Laura Gómez")));

        mockMvc.perform(get("/cart/checkout").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart"));
    }

    @Test
    void adminRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/admin"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }
}
