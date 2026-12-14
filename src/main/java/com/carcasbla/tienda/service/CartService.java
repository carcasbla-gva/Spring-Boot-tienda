package com.carcasbla.tienda.service;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Carrito basado en sesion HTTP, igual que el CartService de Symfony.
 * El mapa guarda id de producto -> cantidad.
 */
@Service
public class CartService {

    private static final String KEY = "_cart";

    private final HttpSession session;

    public CartService(HttpSession session) {
        this.session = session;
    }

    @SuppressWarnings("unchecked")
    public Map<Long, Integer> getCart() {
        Object value = session.getAttribute(KEY);
        if (value instanceof Map<?, ?>) {
            return (Map<Long, Integer>) value;
        }
        Map<Long, Integer> cart = new LinkedHashMap<>();
        session.setAttribute(KEY, cart);
        return cart;
    }

    public void add(Long id, int quantity) {
        if (id == null) {
            return;
        }
        Map<Long, Integer> cart = getCart();
        cart.merge(id, quantity, Integer::sum);
        session.setAttribute(KEY, cart);
    }

    public void update(Long id, int quantity) {
        if (id == null) {
            return;
        }
        Map<Long, Integer> cart = getCart();
        if (quantity > 0) {
            cart.put(id, quantity);
        } else {
            cart.remove(id);
        }
        session.setAttribute(KEY, cart);
    }

    public void delete(Long id) {
        if (id == null) {
            return;
        }
        Map<Long, Integer> cart = getCart();
        cart.remove(id);
        session.setAttribute(KEY, cart);
    }

    /** Vacía el carrito de la sesión actual. */
    public void clear() {
        session.removeAttribute(KEY);
    }

    public int totalItems() {
        int total = 0;
        for (Integer quantity : getCart().values()) {
            total += quantity;
        }
        return total;
    }
}
