package com.carcasbla.tienda.repository;

import com.carcasbla.tienda.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findAllByOrderByIdAsc();

    List<Product> findAllByCategoryIsNull();
}
