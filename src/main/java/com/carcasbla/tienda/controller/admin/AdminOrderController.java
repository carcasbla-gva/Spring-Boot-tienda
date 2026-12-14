package com.carcasbla.tienda.controller.admin;

import com.carcasbla.tienda.model.Order;
import com.carcasbla.tienda.model.OrderStatus;
import com.carcasbla.tienda.repository.OrderRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/admin/orders")
public class AdminOrderController {

    private final OrderRepository orderRepository;

    public AdminOrderController(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @GetMapping({"", "/"})
    public String list(@RequestParam(required = false) String email,
                       @RequestParam(required = false)
                       @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                       Model model) {
        String emailQuery = email != null ? email.trim() : "";
        String emailLower = emailQuery.toLowerCase();

        List<Order> orders = orderRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(order -> {
                    if (emailLower.isEmpty()) {
                        return true;
                    }
                    boolean matchesCustomer = order.getCustomerEmail() != null
                            && order.getCustomerEmail().toLowerCase().contains(emailLower);
                    boolean matchesUser = order.getUser() != null
                            && order.getUser().getEmail() != null
                            && order.getUser().getEmail().toLowerCase().contains(emailLower);
                    return matchesCustomer || matchesUser;
                })
                .filter(order -> date == null || order.getCreatedAt().toLocalDate().equals(date))
                .toList();

        model.addAttribute("orders", orders);
        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("email", emailQuery);
        model.addAttribute("date", date);
        return "admin/orders";
    }

    @PostMapping("/{id}/status")
    public String updateStatus(@PathVariable Long id,
                               @RequestParam OrderStatus status,
                               RedirectAttributes redirectAttributes) {
        Order order = orderRepository.findById(id).orElse(null);
        if (order != null) {
            order.setStatus(status);
            orderRepository.save(order);
            redirectAttributes.addFlashAttribute("message",
                    "Estado del pedido " + order.getOrderRef() + " actualizado a " + status.getLabel() + ".");
        }
        return "redirect:/admin/orders";
    }
}
