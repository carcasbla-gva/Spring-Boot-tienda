package com.carcasbla.tienda.controller;

import com.carcasbla.tienda.dto.RegistrationForm;
import com.carcasbla.tienda.service.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class RegistrationController {

    private final UserService userService;

    public RegistrationController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/register")
    public String register(Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new RegistrationForm());
        }
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegistrationForm form, BindingResult binding) {
        if (userService.existsByEmail(form.getEmail())) {
            binding.rejectValue("email", "duplicate", "Ya existe una cuenta con ese email");
        }

        if (binding.hasErrors()) {
            return "register";
        }

        userService.register(form.getEmail(), form.getPassword());
        return "redirect:/login?registered";
    }
}
