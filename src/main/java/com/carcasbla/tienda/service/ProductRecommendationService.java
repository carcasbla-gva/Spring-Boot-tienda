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
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ProductRecommendationService {

    private static final int SIGNAL_DAYS = 30;
    private static final double VIEW_WEIGHT = 1.0;
    private static final double CART_WEIGHT = 3.0;
    private static final double POPULARITY_WEIGHT = 0.1;

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final AnalyticsEventRepository eventRepository;

    public ProductRecommendationService(ProductRepository productRepository,
                                        OrderRepository orderRepository,
                                        AnalyticsEventRepository eventRepository) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.eventRepository = eventRepository;
    }

    public List<Product> recommend(String sessionKey, Collection<Long> excludedProductIds, int limit) {
        if (limit <= 0) {
            return List.of();
        }

        LocalDateTime since = LocalDateTime.now().minusDays(SIGNAL_DAYS);
        Set<Long> excluded = new HashSet<>(excludedProductIds);
        Map<Long, Double> interests = new HashMap<>();
        if (sessionKey != null) {
            for (AnalyticsEvent event : eventRepository
                    .findTop100BySessionKeyAndCreatedAtAfterOrderByCreatedAtDesc(sessionKey, since)) {
                if (event.getProductId() == null) {
                    continue;
                }
                if (event.getEventType() == AnalyticsEventType.PURCHASE) {
                    excluded.add(event.getProductId());
                    continue;
                }
                double signalWeight = switch (event.getEventType()) {
                    case PRODUCT_VIEW -> VIEW_WEIGHT;
                    case ADD_TO_CART -> CART_WEIGHT;
                    default -> 0.0;
                };
                if (signalWeight > 0) {
                    long daysOld = Math.max(0, ChronoUnit.DAYS.between(event.getCreatedAt(), LocalDateTime.now()));
                    double recencyWeight = 1.0 / (1.0 + daysOld / 7.0);
                    interests.merge(event.getProductId(), signalWeight * recencyWeight,
                            (current, added) -> Math.min(6.0, current + added));
                }
            }
        }

        Map<Long, Long> sales = new HashMap<>();
        Map<Long, Long> ordersContainingProduct = new HashMap<>();
        Map<Long, Map<Long, Long>> coPurchases = new HashMap<>();
        for (Order order : orderRepository.findAllWithItemsByOrderByCreatedAtDesc()) {
            if (order.getStatus() == OrderStatus.CANCELADO) {
                continue;
            }
            Map<Long, Integer> quantitiesByProduct = new HashMap<>();
            for (OrderItem item : order.getItems()) {
                quantitiesByProduct.merge(item.getProductId(), item.getQuantity(), Integer::sum);
            }
            Set<Long> productsInOrder = quantitiesByProduct.keySet();
            for (Map.Entry<Long, Integer> item : quantitiesByProduct.entrySet()) {
                sales.merge(item.getKey(), item.getValue().longValue(), Long::sum);
                ordersContainingProduct.merge(item.getKey(), 1L, Long::sum);
                for (Long coProductId : productsInOrder) {
                    if (!coProductId.equals(item.getKey())) {
                        coPurchases.computeIfAbsent(item.getKey(), ignored -> new HashMap<>())
                                .merge(coProductId, 1L, Long::sum);
                    }
                }
            }
        }

        List<Product> candidates = new ArrayList<>(productRepository.findAllByOrderByIdAsc());
        candidates.removeIf(product -> excluded.contains(product.getId()) || !product.isAvailable());
        if (interests.isEmpty()) {
            candidates.sort(popularityOrder(sales));
        } else {
            candidates.sort(Comparator
                    .comparingDouble((Product product) -> score(product.getId(), interests, sales,
                            ordersContainingProduct, coPurchases)).reversed()
                    .thenComparing(popularityOrder(sales)));
        }
        return candidates.stream().limit(limit).toList();
    }

    private double score(Long productId, Map<Long, Double> interests, Map<Long, Long> sales,
                         Map<Long, Long> ordersContainingProduct, Map<Long, Map<Long, Long>> coPurchases) {
        double score = POPULARITY_WEIGHT * Math.log1p(sales.getOrDefault(productId, 0L));
        for (Map.Entry<Long, Double> interest : interests.entrySet()) {
            long seedOrderCount = ordersContainingProduct.getOrDefault(interest.getKey(), 0L);
            if (seedOrderCount == 0) {
                continue;
            }
            long pairOrderCount = coPurchases.getOrDefault(interest.getKey(), Map.of())
                    .getOrDefault(productId, 0L);
            score += interest.getValue() * pairOrderCount / seedOrderCount;
        }
        return score;
    }

    private Comparator<Product> popularityOrder(Map<Long, Long> sales) {
        return Comparator.comparingLong((Product product) -> sales.getOrDefault(product.getId(), 0L))
                .reversed()
                .thenComparing(Product::getId);
    }
}