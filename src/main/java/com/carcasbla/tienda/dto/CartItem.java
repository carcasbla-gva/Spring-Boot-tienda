package com.carcasbla.tienda.dto;

/**
 * Linea del carrito tal y como se muestra en la vista /cart.
 */
public record CartItem(
        Long id,
        String name,
        String photo,
        double price,
        int quantity
) {
}
