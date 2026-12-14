package com.carcasbla.tienda.controller.admin;

import com.carcasbla.tienda.dto.AdminUserForm;
import com.carcasbla.tienda.model.User;
import com.carcasbla.tienda.repository.OrderRepository;
import com.carcasbla.tienda.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Controller
@RequestMapping("/admin/users")
public class AdminUserController {

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminUserController(UserRepository userRepository,
                               OrderRepository orderRepository,
                               PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping({"", "/"})
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) String role,
                       Model model) {
        String query = q != null ? q.trim() : "";
        String selectedRole = role != null ? role.trim() : "";

        List<User> users = query.isEmpty()
                ? userRepository.findAllByOrderByIdAsc()
                : userRepository.findByEmailContainingIgnoreCaseOrderByIdAsc(query);

        if (!selectedRole.isEmpty()) {
            users = users.stream()
                    .filter(u -> u.getRoles().contains(selectedRole))
                    .toList();
        }

        Map<Long, Long> orderCounts = new HashMap<>();
        for (Object[] row : orderRepository.countOrdersGroupedByUserId()) {
            orderCounts.put((Long) row[0], (Long) row[1]);
        }

        model.addAttribute("users", users);
        model.addAttribute("orderCounts", orderCounts);
        model.addAttribute("q", query);
        model.addAttribute("selectedRole", selectedRole);
        return "admin/users";
    }

    @GetMapping("/new")
    public String create(Model model) {
        model.addAttribute("form", new AdminUserForm());
        model.addAttribute("isEdit", false);
        return "admin/user-form";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model model) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        AdminUserForm form = new AdminUserForm();
        form.setId(user.getId());
        form.setEmail(user.getEmail());
        form.setAdmin(user.getRoles().contains("ROLE_ADMIN"));

        model.addAttribute("form", form);
        model.addAttribute("isEdit", true);
        return "admin/user-form";
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("form") AdminUserForm form,
                       BindingResult binding,
                       Model model,
                       RedirectAttributes redirectAttributes) {
        boolean isEdit = form.getId() != null;
        model.addAttribute("isEdit", isEdit);

        String normalizedEmail = form.getEmail() != null ? form.getEmail().trim().toLowerCase() : "";
        if (!normalizedEmail.isEmpty()) {
            Optional<User> existing = userRepository.findByEmail(normalizedEmail);
            if (existing.isPresent() && !existing.get().getId().equals(form.getId())) {
                binding.rejectValue("email", "duplicate", "Ya existe un usuario con ese correo");
            }
        }

        String rawPassword = form.getPassword() != null ? form.getPassword() : "";
        if (!isEdit && rawPassword.length() < 6) {
            binding.rejectValue("password", "minlength", "La contraseña debe tener al menos 6 caracteres");
        } else if (isEdit && !rawPassword.isEmpty() && rawPassword.length() < 6) {
            binding.rejectValue("password", "minlength", "La contraseña debe tener al menos 6 caracteres");
        }

        if (binding.hasErrors()) {
            return "admin/user-form";
        }

        User user = isEdit
                ? userRepository.findById(form.getId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND))
                : new User();

        user.setEmail(normalizedEmail);
        if (!rawPassword.isEmpty()) {
            user.setPassword(passwordEncoder.encode(rawPassword));
        }

        Set<String> roles = new HashSet<>();
        roles.add("ROLE_USER");
        if (form.isAdmin()) {
            roles.add("ROLE_ADMIN");
        }
        user.setRoles(roles);

        userRepository.save(user);
        redirectAttributes.addFlashAttribute("message", "Usuario guardado correctamente.");
        return "redirect:/admin/users";
    }

    @PostMapping("/{id}/delete")
    @Transactional
    public String delete(@PathVariable Long id,
                         Principal principal,
                         RedirectAttributes redirectAttributes) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        if (principal != null && principal.getName().equalsIgnoreCase(user.getEmail())) {
            redirectAttributes.addFlashAttribute("error", "No puedes borrar tu propio usuario administrador.");
            return "redirect:/admin/users";
        }

        orderRepository.clearUserReference(id);
        userRepository.delete(user);
        redirectAttributes.addFlashAttribute("message", "Usuario eliminado.");
        return "redirect:/admin/users";
    }
}
