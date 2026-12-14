package com.carcasbla.tienda.controller;

import com.carcasbla.tienda.service.ProductService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/product")
    public String product(Model model) {
        model.addAttribute("products", productService.getProducts());
        return "product";
    }
}
