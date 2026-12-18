package com.carcasbla.tienda.repository;

import com.carcasbla.tienda.model.Order;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @EntityGraph(attributePaths = {"items", "user"})
    List<Order> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = "items")
    List<Order> findAllWithItemsByOrderByCreatedAtDesc();

    @Query("SELECT o.user.id, COUNT(o) FROM Order o WHERE o.user IS NOT NULL GROUP BY o.user.id")
    List<Object[]> countOrdersGroupedByUserId();

    @Modifying
    @Query("UPDATE Order o SET o.user = null WHERE o.user.id = :userId")
    void clearUserReference(@Param("userId") Long userId);
}
