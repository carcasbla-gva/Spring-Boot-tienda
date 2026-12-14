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

    private static final double FREE_SHIPPING_THRESHOLD = 40.0;
    private static final double STANDARD_SHIPPING_COST = 4.90;

    private final ProductService productService;
    private final CartService cartService;

    public CartController(ProductService productService, CartService cartService) {
        this.productService = productService;
        this.cartService = cartService;
    }

    @GetMapping({"", "/"})
    public String index(Model model) {
        List<CartItem> items = buildCartItems();
        double totalCart = calculateSubtotal(items);

        model.addAttribute("items", items);
        model.addAttribute("totalCart", totalCart);
        return "cart";
    }

    @GetMapping("/checkout")
    public String checkout(Model model) {
        List<CartItem> items = buildCartItems();
        if (items.isEmpty()) {
            return "redirect:/cart";
        }

        double subtotal = calculateSubtotal(items);
        double shipping = subtotal >= FREE_SHIPPING_THRESHOLD ? 0.0 : STANDARD_SHIPPING_COST;

        model.addAttribute("items", items);
        model.addAttribute("subtotal", subtotal);
        model.addAttribute("shipping", shipping);
        model.addAttribute("totalOrder", subtotal + shipping);
        return "checkout";
    }

    @PostMapping("/checkout")
    public String processCheckout(@RequestParam String name,
                                  @RequestParam String email,
                                  @RequestParam String address,
                                  @RequestParam String city,
                                  @RequestParam String postalCode,
                                  @RequestParam(defaultValue = "card") String paymentMethod,
                                  Model model) {
        List<CartItem> items = buildCartItems();
        if (items.isEmpty()) {
            return "redirect:/cart";
        }

        double subtotal = calculateSubtotal(items);
        double shipping = subtotal >= FREE_SHIPPING_THRESHOLD ? 0.0 : STANDARD_SHIPPING_COST;
        String orderRef = "PET-" + Long.toString(System.currentTimeMillis() % 1_000_000L, 36).toUpperCase();

        cartService.clear();

        model.addAttribute("orderRef", orderRef);
        model.addAttribute("customerName", name.trim());
        model.addAttribute("customerEmail", email.trim());
        model.addAttribute("customerAddress", address.trim() + ", " + postalCode.trim() + " " + city.trim());
        model.addAttribute("paymentMethod", paymentMethod);
        model.addAttribute("items", items);
        model.addAttribute("subtotal", subtotal);
        model.addAttribute("shipping", shipping);
        model.addAttribute("totalOrder", subtotal + shipping);
        return "checkout-success";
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

    private List<CartItem> buildCartItems() {
        Map<Long, Integer> cart = cartService.getCart();
        if (cart.isEmpty()) {
            return List.of();
        }

        Map<Long, Product> productsById = productService.getFromCart().stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        List<CartItem> items = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : cart.entrySet()) {
            Product product = productsById.get(entry.getKey());
            if (product == null) {
                continue;
            }
            items.add(new CartItem(product.getId(), product.getName(), product.getPhoto(),
                    product.getPrice(), entry.getValue()));
        }
        return items;
    }

    private double calculateSubtotal(List<CartItem> items) {
        double total = 0;
        for (CartItem item : items) {
            total += item.quantity() * item.price();
        }
        return total;
    }

    private Map<String, Object> totals() {
        double totalCart = calculateSubtotal(buildCartItems());

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("totalCart", totalCart);
        data.put("totalItems", cartService.totalItems());
        return data;
    }
}
