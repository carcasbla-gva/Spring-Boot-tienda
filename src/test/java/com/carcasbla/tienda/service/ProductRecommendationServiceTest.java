package com.carcasbla.tienda.service;

import com.carcasbla.tienda.model.AnalyticsEvent;
import com.carcasbla.tienda.model.AnalyticsEventType;
import com.carcasbla.tienda.model.Order;
import com.carcasbla.tienda.model.OrderItem;
import com.carcasbla.tienda.model.OrderStatus;
import com.carcasbla.tienda.model.Product;
import com.carcasbla.tienda.repository.AnalyticsEventRepository;
import com.carcasbla.tienda.repository.OrderRepository;
import com.carcasbla.tienda.repository.ProductRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProductRecommendationServiceTest {

    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final AnalyticsEventRepository eventRepository = mock(AnalyticsEventRepository.class);
    private final ProductRecommendationService recommendationService = new ProductRecommendationService(
            productRepository, orderRepository, eventRepository);

    @Test
    void ranksProductsBoughtTogetherWithSessionInterestAndExcludesPurchasedProducts() {
        when(productRepository.findAllByOrderByIdAsc()).thenReturn(products(1L, 2L, 3L, 4L));
        when(eventRepository.findTop100BySessionKeyAndCreatedAtAfterOrderByCreatedAtDesc(
                anyString(), any())).thenReturn(List.of(
                new AnalyticsEvent("session", AnalyticsEventType.PRODUCT_VIEW, 1L),
                new AnalyticsEvent("session", AnalyticsEventType.PURCHASE, 4L)));
        when(orderRepository.findAllWithItemsByOrderByCreatedAtDesc()).thenReturn(List.of(
                order(new OrderItem(1L, "Producto 1", 10, 1), new OrderItem(2L, "Producto 2", 10, 1)),
                order(new OrderItem(1L, "Producto 1", 10, 1), new OrderItem(2L, "Producto 2", 10, 1)),
                order(new OrderItem(3L, "Producto 3", 10, 100))));

        List<Product> recommendations = recommendationService.recommend("session", Set.of(), 3);

        assertThat(recommendations).extracting(Product::getId).containsExactly(2L, 3L, 1L);
        assertThat(recommendations).extracting(Product::getId).doesNotContain(4L);
    }

    @Test
    void fallsBackToSalesPopularityAndIgnoresCancelledOrders() {
        when(productRepository.findAllByOrderByIdAsc()).thenReturn(products(1L, 2L, 3L));
        when(orderRepository.findAllWithItemsByOrderByCreatedAtDesc()).thenReturn(List.of(
                order(new OrderItem(1L, "Producto 1", 10, 1)),
                order(new OrderItem(2L, "Producto 2", 10, 5)),
                cancelledOrder(new OrderItem(3L, "Producto 3", 10, 100))));

        List<Product> recommendations = recommendationService.recommend(null, Set.of(), 3);

        assertThat(recommendations).extracting(Product::getId).containsExactly(2L, 1L, 3L);
    }

    @Test
    void neverRecommendsItemsAlreadyInCart() {
        when(productRepository.findAllByOrderByIdAsc()).thenReturn(products(1L, 2L, 3L));
        when(orderRepository.findAllWithItemsByOrderByCreatedAtDesc()).thenReturn(List.of(
                order(new OrderItem(1L, "Producto 1", 10, 1), new OrderItem(2L, "Producto 2", 10, 1))));

        List<Product> recommendations = recommendationService.recommend(null, Set.of(2L), 3);

        assertThat(recommendations).extracting(Product::getId).containsExactly(1L, 3L);
    }

    @Test
    void neverRecommendsUnavailableProducts() {
        List<Product> products = products(1L, 2L);
        products.get(1).setAvailable(false);
        when(productRepository.findAllByOrderByIdAsc()).thenReturn(products);
        when(orderRepository.findAllWithItemsByOrderByCreatedAtDesc()).thenReturn(List.of());

        List<Product> recommendations = recommendationService.recommend(null, Set.of(), 2);

        assertThat(recommendations).extracting(Product::getId).containsExactly(1L);
    }

    private List<Product> products(Long... ids) {
        return java.util.Arrays.stream(ids).map(id -> {
            Product product = new Product("Producto " + id, "foto.png", 10);
            product.setId(id);
            return product;
        }).toList();
    }

    private Order order(OrderItem... items) {
        Order order = new Order();
        for (OrderItem item : items) {
            order.addItem(item);
        }
        return order;
    }

    private Order cancelledOrder(OrderItem... items) {
        Order order = order(items);
        order.setStatus(OrderStatus.CANCELADO);
        return order;
    }
}