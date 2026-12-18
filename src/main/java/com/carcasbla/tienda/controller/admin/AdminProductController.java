package com.carcasbla.tienda.controller.admin;

import com.carcasbla.tienda.dto.ProductForm;
import com.carcasbla.tienda.model.Product;
import com.carcasbla.tienda.model.ProductCategory;
import com.carcasbla.tienda.repository.ProductRepository;
import com.carcasbla.tienda.service.ImageStorageService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/products")
public class AdminProductController {

    private final ProductRepository productRepository;
    private final ImageStorageService imageStorage;

    public AdminProductController(ProductRepository productRepository, ImageStorageService imageStorage) {
        this.productRepository = productRepository;
        this.imageStorage = imageStorage;
    }

    @GetMapping({"", "/"})
    public String list(Model model) {
        model.addAttribute("products", productRepository.findAllByOrderByIdAsc());
        return "admin/products";
    }

    @GetMapping("/new")
    public String create(Model model) {
        model.addAttribute("form", new ProductForm());
        model.addAttribute("isEdit", false);
        model.addAttribute("categories", ProductCategory.labels());
        return "admin/product-form";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model model) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        ProductForm form = new ProductForm();
        form.setId(product.getId());
        form.setName(product.getName());
        form.setPrice(product.getPrice());
        form.setCategory(product.getCategory());
        form.setAvailable(product.isAvailable());
        form.setCurrentPhoto(product.getPhoto());

        model.addAttribute("form", form);
        model.addAttribute("isEdit", true);
        model.addAttribute("categories", ProductCategory.labels());
        return "admin/product-form";
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("form") ProductForm form,
                       BindingResult binding,
                       Model model,
                       RedirectAttributes redirectAttributes) {

        model.addAttribute("isEdit", form.getId() != null);
        model.addAttribute("categories", ProductCategory.labels());

        if (!ProductCategory.containsLabel(form.getCategory())) {
            binding.rejectValue("category", "invalid", "Selecciona una categoría válida");
        }

        boolean noNewImage = form.getPhoto() == null || form.getPhoto().isEmpty();
        if (noNewImage && form.getId() == null) {
            binding.rejectValue("photo", "required", "La imagen es obligatoria");
        }

        if (binding.hasErrors()) {
            return "admin/product-form";
        }

        Product product = form.getId() != null
                ? productRepository.findById(form.getId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND))
                : new Product();

        try {
            String stored = imageStorage.store(form.getPhoto());
            if (stored != null) {
                if (product.getPhoto() != null && !product.getPhoto().equals(stored)) {
                    imageStorage.delete(product.getPhoto());
                }
                product.setPhoto(stored);
            }
        } catch (IllegalArgumentException ex) {
            binding.rejectValue("photo", "invalid", ex.getMessage());
            return "admin/product-form";
        }

        if (product.getPhoto() == null) {
            binding.rejectValue("photo", "required", "La imagen es obligatoria");
            return "admin/product-form";
        }

        product.setName(form.getName().trim());
        product.setPrice(form.getPrice());
        product.setCategory(form.getCategory());
        product.setAvailable(form.isAvailable());
        productRepository.save(product);

        redirectAttributes.addFlashAttribute("message", "Producto guardado correctamente");
        return "redirect:/admin/products";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        productRepository.findById(id).ifPresent(product -> {
            imageStorage.delete(product.getPhoto());
            productRepository.delete(product);
        });
        redirectAttributes.addFlashAttribute("message", "Producto eliminado");
        return "redirect:/admin/products";
    }
}
