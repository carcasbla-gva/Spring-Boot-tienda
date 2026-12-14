package com.carcasbla.tienda.model;

/**
 * Estados posibles de un pedido en la tienda.
 */
public enum OrderStatus {
    PENDIENTE("Pendiente"),
    PREPARANDO("Preparando"),
    ENVIADO("Enviado"),
    ENTREGADO("Entregado"),
    CANCELADO("Cancelado");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
