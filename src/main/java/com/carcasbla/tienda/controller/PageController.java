package com.carcasbla.tienda.controller;

import com.carcasbla.tienda.service.ProductService;
import com.carcasbla.tienda.service.TeamService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {

    private final ProductService productService;
    private final TeamService teamService;

    public PageController(ProductService productService, TeamService teamService) {
        this.productService = productService;
        this.teamService = teamService;
    }

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("team", teamService.getTeam());
        model.addAttribute("products", productService.getProducts());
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
