package com.carcasbla.tienda.controller;

import com.carcasbla.tienda.service.AnalyticsTrackingService;
import com.carcasbla.tienda.service.CartService;
import com.carcasbla.tienda.service.ProductRecommendationService;
import com.carcasbla.tienda.service.ProductService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
public class ProductController {

    private final ProductService productService;
    private final CartService cartService;
    private final AnalyticsTrackingService analyticsTrackingService;
    private final ProductRecommendationService recommendationService;

    public ProductController(ProductService productService, CartService cartService,
                             AnalyticsTrackingService analyticsTrackingService,
                             ProductRecommendationService recommendationService) {
        this.productService = productService;
        this.cartService = cartService;
        this.analyticsTrackingService = analyticsTrackingService;
        this.recommendationService = recommendationService;
    }

    @GetMapping("/product")
    public String product(Model model, HttpServletRequest request,
                          @RequestParam(required = false) String category,
                          @RequestParam(required = false) Double minPrice,
                          @RequestParam(required = false) Double maxPrice,
                          @RequestParam(defaultValue = "false") boolean availableOnly) {
        boolean invalidPriceRange = minPrice != null && maxPrice != null && minPrice > maxPrice;
        model.addAttribute("categories", productService.getCategories());
        model.addAttribute("selectedCategory", category == null ? "" : category);
        model.addAttribute("minPrice", minPrice);
        model.addAttribute("maxPrice", maxPrice);
        model.addAttribute("availableOnly", availableOnly);
        model.addAttribute("filterError", invalidPriceRange ? "El precio mínimo no puede superar al máximo." : null);
        model.addAttribute("products", invalidPriceRange ? List.of()
                : productService.getProducts(category, minPrice, maxPrice, availableOnly));
        model.addAttribute("recommendedProducts", recommendationService.recommend(
                analyticsTrackingService.getSessionKey(request), cartService.getCart().keySet(), 4));
        return "product";
    }
}
