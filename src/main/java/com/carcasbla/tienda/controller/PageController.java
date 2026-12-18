package com.carcasbla.tienda.controller;

import com.carcasbla.tienda.service.AnalyticsTrackingService;
import com.carcasbla.tienda.service.CartService;
import com.carcasbla.tienda.service.ProductRecommendationService;
import com.carcasbla.tienda.service.ProductService;
import com.carcasbla.tienda.service.TeamService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {

    private final ProductService productService;
    private final TeamService teamService;
    private final CartService cartService;
    private final AnalyticsTrackingService analyticsTrackingService;
    private final ProductRecommendationService recommendationService;

    public PageController(ProductService productService, TeamService teamService, CartService cartService,
                          AnalyticsTrackingService analyticsTrackingService,
                          ProductRecommendationService recommendationService) {
        this.productService = productService;
        this.teamService = teamService;
        this.cartService = cartService;
        this.analyticsTrackingService = analyticsTrackingService;
        this.recommendationService = recommendationService;
    }

    @GetMapping("/")
    public String index(Model model, HttpServletRequest request) {
        model.addAttribute("team", teamService.getTeam());
        model.addAttribute("products", productService.getProducts());
        model.addAttribute("recommendedProducts", recommendationService.recommend(
                analyticsTrackingService.getSessionKey(request), cartService.getCart().keySet(), 4));
        return "index";
    }

    @GetMapping("/about")
    public String about(Model model) {
        model.addAttribute("team", teamService.getTeam());
        return "about";
    }

    @GetMapping("/service")
    public String service() {
        return "service";
    }

    @GetMapping("/price")
    public String price() {
        return "price";
    }

    @GetMapping("/team")
    public String team(Model model) {
        model.addAttribute("team", teamService.getTeam());
        return "team";
    }

    @GetMapping("/testimonial")
    public String testimonial() {
        return "testimonial";
    }

    @GetMapping("/contact")
    public String contact() {
        return "contact";
    }
}
