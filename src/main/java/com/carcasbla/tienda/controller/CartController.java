package com.carcasbla.tienda.controller;

import com.carcasbla.tienda.dto.CartItem;
import com.carcasbla.tienda.model.AnalyticsEventType;
import com.carcasbla.tienda.model.Order;
import com.carcasbla.tienda.model.OrderItem;
import com.carcasbla.tienda.model.Product;
import com.carcasbla.tienda.repository.OrderRepository;
import com.carcasbla.tienda.repository.UserRepository;
import com.carcasbla.tienda.service.AnalyticsTrackingService;
import com.carcasbla.tienda.service.CartService;
import com.carcasbla.tienda.service.ProductService;
import jakarta.servlet.http.HttpServletRequest;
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

import java.security.Principal;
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
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final AnalyticsTrackingService analyticsTrackingService;

    public CartController(ProductService productService,
                          CartService cartService,
                          OrderRepository orderRepository,
                          UserRepository userRepository,
                          AnalyticsTrackingService analyticsTrackingService) {
        this.productService = productService;
        this.cartService = cartService;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.analyticsTrackingService = analyticsTrackingService;
    }

    @GetMapping({"", "/"})
    public String index(Model model, @RequestParam(defaultValue = "false") boolean unavailable) {
        boolean removedUnavailable = removeUnavailableCartItems();
        List<CartItem> items = buildCartItems();
        double totalCart = calculateSubtotal(items);

        model.addAttribute("items", items);
        model.addAttribute("totalCart", totalCart);
        model.addAttribute("availabilityMessage", unavailable || removedUnavailable
                ? "Hemos retirado del carrito los productos que ya no están disponibles."
                : null);
        return "cart";
    }

    @GetMapping("/checkout")
    public String checkout(Principal principal, Model model, HttpServletRequest request) {
        if (removeUnavailableCartItems()) {
            return "redirect:/cart?unavailable=true";
        }
        List<CartItem> items = buildCartItems();
        if (items.isEmpty()) {
            return "redirect:/cart";
        }

        analyticsTrackingService.record(request, AnalyticsEventType.CHECKOUT_STARTED, null);

        double subtotal = calculateSubtotal(items);
        double shipping = subtotal >= FREE_SHIPPING_THRESHOLD ? 0.0 : STANDARD_SHIPPING_COST;

        model.addAttribute("items", items);
        model.addAttribute("subtotal", subtotal);
        model.addAttribute("shipping", shipping);
        model.addAttribute("totalOrder", subtotal + shipping);
        model.addAttribute("defaultEmail", principal != null ? principal.getName() : "");
        return "checkout";
    }

    @PostMapping("/checkout")
    public String processCheckout(@RequestParam String name,
                                  @RequestParam String email,
                                  @RequestParam String address,
                                  @RequestParam String city,
                                  @RequestParam String postalCode,
                                  @RequestParam(defaultValue = "card") String paymentMethod,
                                  Model model,
                                  HttpServletRequest request) {
        if (removeUnavailableCartItems()) {
            return "redirect:/cart?unavailable=true";
        }
        List<CartItem> items = buildCartItems();
        if (items.isEmpty()) {
            return "redirect:/cart";
        }

        double subtotal = calculateSubtotal(items);
        double shipping = subtotal >= FREE_SHIPPING_THRESHOLD ? 0.0 : STANDARD_SHIPPING_COST;
        double totalOrder = subtotal + shipping;
        String orderRef = "PET-" + Long.toString(System.currentTimeMillis() % 1_000_000L, 36).toUpperCase();
        String normalizedEmail = email.trim().toLowerCase();
        String fullAddress = address.trim() + ", " + postalCode.trim() + " " + city.trim();

        Order order = new Order();
        order.setOrderRef(orderRef);
        order.setCustomerName(name.trim());
        order.setCustomerEmail(normalizedEmail);
        order.setCustomerAddress(fullAddress);
        order.setPaymentMethod(paymentMethod);
        order.setSubtotal(subtotal);
        order.setShipping(shipping);
        order.setTotalOrder(totalOrder);
        order.setUser(userRepository.findByEmail(normalizedEmail).orElse(null));

        for (CartItem item : items) {
            order.addItem(new OrderItem(item.id(), item.name(), item.price(), item.quantity()));
        }
        orderRepository.save(order);
        for (CartItem item : items) {
            analyticsTrackingService.record(request, AnalyticsEventType.PURCHASE, item.id());
        }

        cartService.clear();

        model.addAttribute("orderRef", orderRef);
        model.addAttribute("customerName", order.getCustomerName());
        model.addAttribute("customerEmail", order.getCustomerEmail());
        model.addAttribute("customerAddress", order.getCustomerAddress());
        model.addAttribute("paymentMethod", paymentMethod);
        model.addAttribute("items", items);
        model.addAttribute("subtotal", subtotal);
        model.addAttribute("shipping", shipping);
        model.addAttribute("totalOrder", totalOrder);
        return "checkout-success";
    }

    @PostMapping("/add")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> add(@RequestParam(required = false) Long id,
                                                   @RequestParam(defaultValue = "1") int quantity,
                                                   HttpServletRequest request) {
        Product product = productService.getProduct(id).orElse(null);
        if (product == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of());
        }
        if (!product.isAvailable()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "El producto ya no está disponible"));
        }

        cartService.add(id, quantity);
        analyticsTrackingService.record(request, AnalyticsEventType.ADD_TO_CART, product.getId());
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

    private boolean removeUnavailableCartItems() {
        boolean removed = false;
        for (Product product : productService.getFromCart()) {
            if (!product.isAvailable()) {
                cartService.delete(product.getId());
                removed = true;
            }
        }
        return removed;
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
