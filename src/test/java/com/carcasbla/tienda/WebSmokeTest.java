package com.carcasbla.tienda;

import com.carcasbla.tienda.model.AnalyticsEvent;
import com.carcasbla.tienda.model.AnalyticsEventType;
import com.carcasbla.tienda.model.Order;
import com.carcasbla.tienda.model.OrderStatus;
import com.carcasbla.tienda.model.Product;
import com.carcasbla.tienda.model.User;
import com.carcasbla.tienda.repository.AnalyticsEventRepository;
import com.carcasbla.tienda.repository.OrderRepository;
import com.carcasbla.tienda.repository.ProductRepository;
import com.carcasbla.tienda.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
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

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AnalyticsEventRepository analyticsEventRepository;

    @Test
    void homeLoadsWithProductsAndTeam() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Pet Shop")))
                .andExpect(content().string(containsString("Alimento Premium para Perros")))
                .andExpect(content().string(containsString("Aceptar analítica")))
                .andExpect(content().string(containsString("Puede interesarte")))
                .andExpect(content().string(containsString("Laura Gomez")));
    }

    @Test
    void productPageLoads() throws Exception {
        mockMvc.perform(get("/product"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Products For Your Best Friends")))
                .andExpect(content().string(containsString("Solo disponibles")));
    }

    @Test
    void productPageFiltersByCategoryAndPriceRange() throws Exception {
        var result = mockMvc.perform(get("/product")
                        .param("category", "Gatos")
                        .param("minPrice", "20")
                        .param("maxPrice", "30"))
                .andExpect(status().isOk())
                .andReturn();

        @SuppressWarnings("unchecked")
        List<Product> products = (List<Product>) result.getModelAndView().getModel().get("products");
        assertThat(products).extracting(Product::getName).containsExactly("Rascador para Gatos");
    }

    @Test
    void adminProductFormShowsCategoryOptions() throws Exception {
        mockMvc.perform(get("/admin/products/new").with(user("admin@tienda.com").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Categoría")))
                .andExpect(content().string(containsString("Disponible para la venta")))
                .andExpect(content().string(containsString("value=\"Gatos\"")))
                .andExpect(content().string(containsString("value=\"Otros\"")));
    }

    @Test
    void unavailableProductsCanBeFilteredAndAreRemovedFromCartBeforeCheckout() throws Exception {
        Product product = productRepository.findById(1L).orElseThrow();
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/cart/add").session(session).param("id", "1"))
                .andExpect(status().isCreated());

        try {
            product.setAvailable(false);
            productRepository.saveAndFlush(product);

            var result = mockMvc.perform(get("/product").param("availableOnly", "true"))
                    .andExpect(status().isOk())
                    .andReturn();
            @SuppressWarnings("unchecked")
            List<Product> products = (List<Product>) result.getModelAndView().getModel().get("products");
            assertThat(products).extracting(Product::getId).doesNotContain(1L);

            mockMvc.perform(post("/cart/add").session(new MockHttpSession()).param("id", "1"))
                    .andExpect(status().isConflict());
            mockMvc.perform(get("/cart/checkout").session(session))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/cart?unavailable=true"));
            mockMvc.perform(get("/cart?unavailable=true").session(session))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("retirado del carrito")));
        } finally {
            product.setAvailable(true);
            productRepository.saveAndFlush(product);
        }
    }

    @Test
    void productPageShowsErrorForInvertedPriceRange() throws Exception {
        var result = mockMvc.perform(get("/product").param("minPrice", "30").param("maxPrice", "10"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("El precio mínimo no puede superar al máximo.")))
                .andReturn();

        @SuppressWarnings("unchecked")
        List<Product> products = (List<Product>) result.getModelAndView().getModel().get("products");
        assertThat(products).isEmpty();
    }

    @Test
    void apiReturnsProductAsJson() throws Exception {
        mockMvc.perform(get("/api/productos/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Alimento Premium para Perros"))
                .andExpect(jsonPath("$.photo").value("product-1.png"))
                .andExpect(jsonPath("$.category").value("Perros"))
                .andExpect(jsonPath("$.available").value(true));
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
    void analyticsRequiresConsentTracksFunnelAndStopsAfterRevocation() throws Exception {
        MockHttpSession session = new MockHttpSession();
        long initialEvents = analyticsEventRepository.count();

        mockMvc.perform(get("/api/productos/1").session(session))
                .andExpect(status().isOk());
        assertThat(analyticsEventRepository.count()).isEqualTo(initialEvents);

        mockMvc.perform(post("/api/analytics/consent").session(session).param("accepted", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accepted").value(true));
        mockMvc.perform(get("/api/productos/1").session(session))
                .andExpect(status().isOk());
        mockMvc.perform(post("/cart/add").session(session).param("id", "1").param("quantity", "1"))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/cart/checkout").session(session))
                .andExpect(status().isOk());
        mockMvc.perform(post("/cart/checkout").session(session)
                        .param("name", "Cliente de prueba")
                        .param("email", "analytics@example.com")
                        .param("address", "Calle 1")
                        .param("city", "Madrid")
                        .param("postalCode", "28001"))
                .andExpect(status().isOk());

        String sessionKey = (String) session.getAttribute("analyticsSessionKey");
        assertThat(sessionKey).isNotBlank();
        List<AnalyticsEventType> eventTypes = analyticsEventRepository.findAll().stream()
                .filter(event -> sessionKey.equals(event.getSessionKey()))
                .map(AnalyticsEvent::getEventType)
                .toList();
        assertThat(eventTypes).contains(AnalyticsEventType.PRODUCT_VIEW, AnalyticsEventType.ADD_TO_CART,
                AnalyticsEventType.CHECKOUT_STARTED, AnalyticsEventType.PURCHASE);

        mockMvc.perform(get("/admin").with(user("admin@tienda.com").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Recorrido de compra")))
                .andExpect(content().string(containsString("Conversión registrada")));

        long eventsBeforeRevocation = analyticsEventRepository.count();
        mockMvc.perform(post("/api/analytics/consent").session(session).param("accepted", "false"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/productos/1").session(session))
                .andExpect(status().isOk());
        assertThat(analyticsEventRepository.count()).isEqualTo(eventsBeforeRevocation);

        mockMvc.perform(post("/api/analytics/consent/reset").session(session))
                .andExpect(status().isOk());
        mockMvc.perform(get("/").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aceptar analítica")));
    }

    @Test
    void checkoutLinksOrderToUserByEmailAndAdminCanUpdateStatus() throws Exception {
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(post("/cart/add").session(session).param("id", "1").param("quantity", "2"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/cart/checkout").session(session)
                        .param("name", "Usuario Prueba")
                        .param("email", "user@tienda.com")
                        .param("address", "Calle Sol 5")
                        .param("city", "Madrid")
                        .param("postalCode", "28001"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("¡Pedido confirmado!")));

        Order saved = orderRepository.findAllByOrderByCreatedAtDesc().get(0);
        assertThat(saved.getUser()).isNotNull();
        assertThat(saved.getUser().getEmail()).isEqualTo("user@tienda.com");
        assertThat(saved.getStatus()).isEqualTo(OrderStatus.PENDIENTE);

        mockMvc.perform(get("/admin/orders")
                        .with(user("admin@tienda.com").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(saved.getOrderRef())))
                .andExpect(content().string(containsString("user@tienda.com")));

        mockMvc.perform(get("/admin/orders")
                        .with(user("admin@tienda.com").roles("ADMIN"))
                        .param("email", "user@tienda.com")
                        .param("date", saved.getCreatedAt().toLocalDate().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(saved.getOrderRef())));

        mockMvc.perform(get("/admin/orders")
                        .with(user("admin@tienda.com").roles("ADMIN"))
                        .param("email", "noexiste@tienda.com"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString(saved.getOrderRef()))));

        mockMvc.perform(post("/admin/orders/" + saved.getId() + "/status")
                        .with(user("admin@tienda.com").roles("ADMIN"))
                        .with(csrf())
                        .param("status", "ENVIADO"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/orders"));

        Order updated = orderRepository.findById(saved.getId()).orElseThrow();
        assertThat(updated.getStatus()).isEqualTo(OrderStatus.ENVIADO);
    }

    @Test
    void adminCanListAndFilterUsers() throws Exception {
        mockMvc.perform(get("/admin/users")
                        .with(user("admin@tienda.com").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("admin@tienda.com")))
                .andExpect(content().string(containsString("user@tienda.com")));

        mockMvc.perform(get("/admin/users")
                        .with(user("admin@tienda.com").roles("ADMIN"))
                        .param("q", "user@"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-email=\"user@tienda.com\"")))
                .andExpect(content().string(not(containsString("data-email=\"admin@tienda.com\""))));

        mockMvc.perform(get("/admin/users")
                        .with(user("admin@tienda.com").roles("ADMIN"))
                        .param("role", "ROLE_ADMIN"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-email=\"admin@tienda.com\"")))
                .andExpect(content().string(not(containsString("data-email=\"user@tienda.com\""))));
    }

    @Test
    void adminCanCreateEditAndDeleteUser() throws Exception {
        mockMvc.perform(post("/admin/users/save")
                        .with(user("admin@tienda.com").roles("ADMIN"))
                        .with(csrf())
                        .param("email", "nuevo@tienda.com")
                        .param("password", "secret123")
                        .param("admin", "false"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"));

        User created = userRepository.findByEmail("nuevo@tienda.com").orElseThrow();
        assertThat(created.getRoles()).containsExactly("ROLE_USER");

        mockMvc.perform(post("/admin/users/save")
                        .with(user("admin@tienda.com").roles("ADMIN"))
                        .with(csrf())
                        .param("id", created.getId().toString())
                        .param("email", "editado@tienda.com")
                        .param("password", "")
                        .param("admin", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"));

        User updated = userRepository.findById(created.getId()).orElseThrow();
        assertThat(updated.getEmail()).isEqualTo("editado@tienda.com");
        assertThat(updated.getRoles()).contains("ROLE_USER", "ROLE_ADMIN");

        mockMvc.perform(post("/admin/users/" + updated.getId() + "/delete")
                        .with(user("admin@tienda.com").roles("ADMIN"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"));

        assertThat(userRepository.findById(updated.getId())).isEmpty();
    }

    @Test
    void adminRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/admin"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }
}
