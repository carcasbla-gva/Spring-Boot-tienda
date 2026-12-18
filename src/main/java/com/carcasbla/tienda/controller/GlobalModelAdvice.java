package com.carcasbla.tienda.controller;

import com.carcasbla.tienda.service.CartService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Deja disponibles en todas las vistas el carrito y la ruta actual
 * (equivalente al global "cart" de twig.yaml y a app.request.attributes).
 */
@ControllerAdvice
public class GlobalModelAdvice {

    private final CartService cart;

    public GlobalModelAdvice(CartService cart) {
        this.cart = cart;
    }

    @ModelAttribute("cart")
    public CartService cart() {
        return cart;
    }

    @ModelAttribute("currentPath")
    public String currentPath(HttpServletRequest request) {
        return request.getRequestURI();
    }

    @ModelAttribute("analyticsConsentChosen")
    public Boolean analyticsConsentChosen(HttpServletRequest request) {
        if (request.getSession(false) == null) {
            return null;
        }
        Object consent = request.getSession(false).getAttribute("analyticsConsent");
        return consent instanceof Boolean ? (Boolean) consent : null;
    }
}
