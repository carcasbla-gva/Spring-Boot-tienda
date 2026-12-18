package com.carcasbla.tienda.service;

import com.carcasbla.tienda.model.Product;
import com.carcasbla.tienda.model.ProductCategory;
import com.carcasbla.tienda.repository.ProductRepository;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class ProductService {

    private final ProductRepository repository;
    private final CartService cart;

    public ProductService(ProductRepository repository, CartService cart) {
        this.repository = repository;
        this.cart = cart;
    }

    public List<Product> getProducts() {
        return repository.findAllByOrderByIdAsc();
    }

    public List<Product> getProducts(String category, Double minPrice, Double maxPrice) {
        return getProducts(category, minPrice, maxPrice, false);
    }

    public List<Product> getProducts(String category, Double minPrice, Double maxPrice, boolean availableOnly) {
        return getProducts().stream()
                .filter(product -> category == null || category.isBlank() || category.equals(product.getCategory()))
                .filter(product -> minPrice == null || product.getPrice() >= minPrice)
                .filter(product -> maxPrice == null || product.getPrice() <= maxPrice)
                .filter(product -> !availableOnly || product.isAvailable())
                .toList();
    }

    public List<String> getCategories() {
        return ProductCategory.labels();
    }

    public Optional<Product> getProduct(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return repository.findById(id);
    }

    /** Equivalente a ProductService::toArray de Symfony. */
    public Map<String, Object> toArray(Product product) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", product.getId());
        data.put("name", product.getName());
        data.put("price", product.getPrice());
        data.put("photo", product.getPhoto());
        data.put("category", product.getCategory());
        data.put("available", product.isAvailable());
        return data;
    }

    /** Equivalente a ProductService::toCartItem. */
    public Map<String, Object> toCartItem(Product product, int quantity) {
        Map<String, Object> item = toArray(product);
        item.put("quantity", quantity);
        return item;
    }

    /** Equivalente a ProductRepository::getFromCart. */
    public List<Product> getFromCart() {
        Map<Long, Integer> currentCart = cart.getCart();
        if (currentCart.isEmpty()) {
            return List.of();
        }
        return repository.findAllById(currentCart.keySet());
    }
}
