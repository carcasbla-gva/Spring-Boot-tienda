package com.carcasbla.tienda.controller.admin;

import com.carcasbla.tienda.repository.OrderRepository;
import com.carcasbla.tienda.repository.ProductRepository;
import com.carcasbla.tienda.repository.TeamRepository;
import com.carcasbla.tienda.repository.UserRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin")
public class AdminDashboardController {

    private final ProductRepository productRepository;
    private final TeamRepository teamRepository;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;

    public AdminDashboardController(ProductRepository productRepository,
                                    TeamRepository teamRepository,
                                    UserRepository userRepository,
                                    OrderRepository orderRepository) {
        this.productRepository = productRepository;
        this.teamRepository = teamRepository;
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
    }

    @GetMapping({"", "/"})
    public String index(Model model) {
        model.addAttribute("productCount", productRepository.count());
        model.addAttribute("teamCount", teamRepository.count());
        model.addAttribute("userCount", userRepository.count());
        model.addAttribute("orderCount", orderRepository.count());
        model.addAttribute("latestProducts", productRepository.findAllByOrderByIdAsc());
        return "admin/dashboard";
    }
}
