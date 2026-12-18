package com.carcasbla.tienda.model;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public enum ProductCategory {

    DOGS("Perros"),
    CATS("Gatos"),
    FOOD("Alimentación"),
    TOYS("Juguetes"),
    REST("Descanso"),
    WALK("Paseo"),
    TRAVEL("Viaje"),
    OTHER("Otros");

    private final String label;

    ProductCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static List<String> labels() {
        return Arrays.stream(values()).map(ProductCategory::getLabel).toList();
    }

    public static boolean containsLabel(String label) {
        return Arrays.stream(values()).anyMatch(category -> category.label.equals(label));
    }

    public static ProductCategory forProductName(String name) {
        String normalized = name == null ? "" : name.toLowerCase(Locale.ROOT);
        if (normalized.contains("perro")) {
            return DOGS;
        }
        if (normalized.contains("gato")) {
            return CATS;
        }
        if (normalized.contains("comida") || normalized.contains("alimento") || normalized.contains("snack")) {
            return FOOD;
        }
        if (normalized.contains("juguete")) {
            return TOYS;
        }
        if (normalized.contains("cama")) {
            return REST;
        }
        if (normalized.contains("correa")) {
            return WALK;
        }
        if (normalized.contains("transport")) {
            return TRAVEL;
        }
        return OTHER;
    }
}