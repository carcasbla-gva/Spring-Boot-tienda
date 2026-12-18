package com.carcasbla.tienda.controller;

import com.carcasbla.tienda.model.AnalyticsEventType;
import com.carcasbla.tienda.model.Product;
import com.carcasbla.tienda.service.AnalyticsTrackingService;
import com.carcasbla.tienda.service.ProductService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/productos")
public class ApiController {

    private final ProductService productService;
    private final AnalyticsTrackingService analyticsTrackingService;

    public ApiController(ProductService productService, AnalyticsTrackingService analyticsTrackingService) {
        this.productService = productService;
        this.analyticsTrackingService = analyticsTrackingService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> get(@PathVariable Long id, HttpServletRequest request) {
        return productService.getProduct(id)
                .<ResponseEntity<?>>map(product -> {
                    analyticsTrackingService.record(request, AnalyticsEventType.PRODUCT_VIEW, product.getId());
                    return ResponseEntity.ok(productService.toArray(product));
                })
                .orElseGet(() -> ResponseEntity.status(404).body(List.of()));
    }
}
