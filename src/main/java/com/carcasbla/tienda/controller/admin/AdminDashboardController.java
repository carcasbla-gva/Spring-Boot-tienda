package com.carcasbla.tienda.controller.admin;

import com.carcasbla.tienda.model.AnalyticsEventType;
import com.carcasbla.tienda.repository.AnalyticsEventRepository;
import com.carcasbla.tienda.repository.OrderRepository;
import com.carcasbla.tienda.repository.ProductRepository;
import com.carcasbla.tienda.repository.TeamRepository;
import com.carcasbla.tienda.repository.UserRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.time.LocalDateTime;
import java.util.Locale;

@Controller
@RequestMapping("/admin")
public class AdminDashboardController {

    private final ProductRepository productRepository;
    private final TeamRepository teamRepository;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final AnalyticsEventRepository analyticsEventRepository;

    public AdminDashboardController(ProductRepository productRepository,
                                    TeamRepository teamRepository,
                                    UserRepository userRepository,
                                    OrderRepository orderRepository,
                                    AnalyticsEventRepository analyticsEventRepository) {
        this.productRepository = productRepository;
        this.teamRepository = teamRepository;
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.analyticsEventRepository = analyticsEventRepository;
    }

    @GetMapping({"", "/"})
    public String index(Model model) {
        model.addAttribute("productCount", productRepository.count());
        model.addAttribute("teamCount", teamRepository.count());
        model.addAttribute("userCount", userRepository.count());
        model.addAttribute("orderCount", orderRepository.count());
        model.addAttribute("latestProducts", productRepository.findAllByOrderByIdAsc());
        LocalDateTime since = LocalDateTime.now().minusDays(30);
        long sessions = analyticsEventRepository.countDistinctSessionsSince(since);
        long productViews = analyticsEventRepository.countDistinctSessionsByEventSince(
                AnalyticsEventType.PRODUCT_VIEW, since);
        long cartAdds = analyticsEventRepository.countDistinctSessionsByEventSince(
                AnalyticsEventType.ADD_TO_CART, since);
        long checkoutStarts = analyticsEventRepository.countDistinctSessionsByEventSince(
                AnalyticsEventType.CHECKOUT_STARTED, since);
        long purchases = analyticsEventRepository.countDistinctSessionsByEventSince(
                AnalyticsEventType.PURCHASE, since);
        model.addAttribute("analyticsSessions", sessions);
        model.addAttribute("productViewSessions", productViews);
        model.addAttribute("cartAddSessions", cartAdds);
        model.addAttribute("checkoutSessions", checkoutStarts);
        model.addAttribute("purchaseSessions", purchases);
        model.addAttribute("purchaseConversionRate", sessions == 0 ? "0.0" :
                String.format(Locale.ROOT, "%.1f", purchases * 100.0 / sessions));
        return "admin/dashboard";
    }
}
