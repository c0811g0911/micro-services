package com.demo.product.controller;

import com.demo.product.model.Product;
import com.demo.product.repository.ProductRepository;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private static final Logger log = LoggerFactory.getLogger(ProductController.class);

    private final ProductRepository productRepository;

    public ProductController(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @PostConstruct
    void seed() {
        if (productRepository.count() > 0) {
            return;
        }
        productRepository.save(new Product(null, "Mechanical Keyboard", new BigDecimal("59.90"), 25));
        productRepository.save(new Product(null, "4K Monitor", new BigDecimal("249.00"), 10));
        productRepository.save(new Product(null, "USB-C Dock", new BigDecimal("39.50"), 40));
    }

    @GetMapping
    public List<Product> findAll() {
        return productRepository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Product> findById(@PathVariable("id") Long id) {
        log.info("Looking up product {}", id);
        return productRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public Product create(@RequestBody Product input) {
        Product product = new Product(null, input.getName(), input.getPrice(), input.getStock());
        product = productRepository.save(product);
        log.info("Created product {} ({})", product.getId(), product.getName());
        return product;
    }
}
