package com.carcasbla.tienda.controller;

import com.carcasbla.tienda.dto.CartItem;
import com.carcasbla.tienda.model.Product;
import com.carcasbla.tienda.service.CartService;
import com.carcasbla.tienda.service.ProductService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/cart")
public class CartController {

    private final ProductService productService;
    private final CartService cartService;

    public CartController(ProductService productService, CartService cartService) {
        this.productService = productService;
        this.cartService = cartService;
    }

    @GetMapping({"", "/"})
    public String index(Model model) {
        Map<Long, Integer> cart = cartService.getCart();

        Map<Long, Product> productsById = cart.isEmpty()
                ? Map.of()
                : productService.getFromCart().stream()
                        .collect(Collectors.toMap(Product::getId, Function.identity()));

        List<CartItem> items = new ArrayList<>();
        double totalCart = 0;

        for (Map.Entry<Long, Integer> entry : cart.entrySet()) {
            Product product = productsById.get(entry.getKey());
            if (product == null) {
                continue;
            }
            int quantity = entry.getValue();
            totalCart += quantity * product.getPrice();
            items.add(new CartItem(product.getId(), product.getName(), product.getPhoto(),
                    product.getPrice(), quantity));
        }

        model.addAttribute("items", items);
        model.addAttribute("totalCart", totalCart);
        return "cart";
    }

    @PostMapping("/add")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> add(@RequestParam(required = false) Long id,
                                                   @RequestParam(defaultValue = "1") int quantity) {
        Product product = productService.getProduct(id).orElse(null);
        if (product == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of());
        }

        cartService.add(id, quantity);
        int currentQuantity = cartService.getCart().getOrDefault(id, 0);

        Map<String, Object> data = productService.toCartItem(product, currentQuantity);
        data.put("totalItems", cartService.totalItems());

        return ResponseEntity.status(HttpStatus.CREATED).body(data);
    }

    @PatchMapping("/update")
    @ResponseBody
    public Map<String, Object> update(@RequestParam(required = false) Long id,
                                      @RequestParam(defaultValue = "0") int quantity) {
        cartService.update(id, quantity);
        return totals();
    }

    @DeleteMapping("/delete")
    @ResponseBody
    public Map<String, Object> delete(@RequestParam(required = false) Long id) {
        cartService.delete(id);
        return totals();
    }

    private Map<String, Object> totals() {
        Map<Long, Integer> cart = cartService.getCart();

        Map<Long, Product> productsById = cart.isEmpty()
                ? Map.of()
                : productService.getFromCart().stream()
                        .collect(Collectors.toMap(Product::getId, Function.identity()));

        double totalCart = 0;
        for (Map.Entry<Long, Integer> entry : cart.entrySet()) {
            Product product = productsById.get(entry.getKey());
            if (product != null) {
                totalCart += entry.getValue() * product.getPrice();
            }
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("totalCart", totalCart);
        data.put("totalItems", cartService.totalItems());
        return data;
    }
}
