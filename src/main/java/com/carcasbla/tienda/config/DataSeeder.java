package com.carcasbla.tienda.config;

import com.carcasbla.tienda.model.Product;
import com.carcasbla.tienda.model.ProductCategory;
import com.carcasbla.tienda.model.Team;
import com.carcasbla.tienda.model.User;
import com.carcasbla.tienda.repository.ProductRepository;
import com.carcasbla.tienda.repository.TeamRepository;
import com.carcasbla.tienda.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Carga datos de ejemplo la primera vez que arranca la aplicacion.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final ProductRepository productRepository;
    private final TeamRepository teamRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(ProductRepository productRepository,
                      TeamRepository teamRepository,
                      UserRepository userRepository,
                      PasswordEncoder passwordEncoder) {
        this.productRepository = productRepository;
        this.teamRepository = teamRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        seedProducts();
        seedTeam();
        seedUsers();
    }

    private void seedProducts() {
        if (productRepository.count() > 0) {
            List<Product> productsWithoutCategory = productRepository.findAllByCategoryIsNull();
            productsWithoutCategory.forEach(product -> product.setCategory(
                    ProductCategory.forProductName(product.getName()).getLabel()));
            productRepository.saveAll(productsWithoutCategory);
            return;
        }
        productRepository.saveAll(List.of(
                new Product("Alimento Premium para Perros", "product-1.png", 24.90, ProductCategory.DOGS),
                new Product("Snacks Naturales", "product-2.png", 9.50, ProductCategory.FOOD),
                new Product("Juguete Interactivo", "product-3.png", 14.75, ProductCategory.TOYS),
                new Product("Cama Confort", "product-4.png", 39.99, ProductCategory.REST),
                new Product("Comida para Gatos", "product-1.png", 19.95, ProductCategory.CATS),
                new Product("Correa Antitirones", "product-2.png", 12.30, ProductCategory.WALK),
                new Product("Rascador para Gatos", "product-3.png", 27.60, ProductCategory.CATS),
                new Product("Transportin de Viaje", "product-4.png", 34.50, ProductCategory.TRAVEL)
        ));
        log.info("Productos de ejemplo cargados");
    }

    private void seedTeam() {
        if (teamRepository.count() > 0) {
            return;
        }
        teamRepository.saveAll(List.of(
                new Team("Laura Gomez", "team-1.jpg", "Veterinaria"),
                new Team("Carlos Perez", "team-2.jpg", "Peluquero Canino"),
                new Team("Ana Martinez", "team-3.jpg", "Adiestradora"),
                new Team("David Lopez", "team-4.jpg", "Cuidador"),
                new Team("Elena Ruiz", "team-5.jpg", "Recepcion")
        ));
        log.info("Equipo de ejemplo cargado");
    }

    private void seedUsers() {
        if (userRepository.count() > 0) {
            return;
        }

        User admin = new User("admin@tienda.com", passwordEncoder.encode("admin123"));
        admin.getRoles().add("ROLE_USER");
        admin.getRoles().add("ROLE_ADMIN");
        userRepository.save(admin);

        User user = new User("user@tienda.com", passwordEncoder.encode("user123"));
        user.getRoles().add("ROLE_USER");
        userRepository.save(user);

        log.info("Usuarios de ejemplo creados:");
        log.info("  admin@tienda.com / admin123 (ROLE_ADMIN)");
        log.info("  user@tienda.com  / user123  (ROLE_USER)");
    }
}
