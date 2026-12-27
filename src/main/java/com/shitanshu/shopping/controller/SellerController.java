package com.shitanshu.shopping.controller;

import com.shitanshu.shopping.model.Product;
import com.shitanshu.shopping.model.User;
import com.shitanshu.shopping.repository.ProductRepository;
import com.shitanshu.shopping.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/seller")
@PreAuthorize("hasAnyAuthority('ROLE_SELLER', 'ROLE_ADMIN')")
public class SellerController {

    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public SellerController(ProductRepository productRepository, UserRepository userRepository) {
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    private User currentUser(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
    }

    @GetMapping("/products")
    public List<Product> myProducts(Authentication authentication) {
        User seller = currentUser(authentication);
        return productRepository.findBySellerIdOrderByIdDesc(seller.getId().longValue());
    }

    @PostMapping("/products")
    public ResponseEntity<Product> createProduct(@RequestBody Product payload, Authentication authentication) {
        User seller = currentUser(authentication);

        if (payload.getName() == null || payload.getName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product name is required");
        }
        if (payload.getPrice() == null || payload.getPrice() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Valid price is required");
        }

        Product product = new Product();
        product.setName(payload.getName().trim());
        product.setBrand(payload.getBrand());
        product.setDescription(payload.getDescription());
        product.setPrice(payload.getPrice());
        product.setOldPrice(payload.getOldPrice());
        product.setRating(payload.getRating() != null ? payload.getRating() : 0.0);
        product.setImage(payload.getImage());
        product.setCategory(payload.getCategory());
        product.setStock(payload.getStock() != null ? Math.max(0, payload.getStock()) : 0);
        product.setSellerId(seller.getId().longValue());

        Product saved = productRepository.save(product);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PutMapping("/products/{id}")
    public Product updateProduct(@PathVariable Integer id,
                                 @RequestBody Product payload,
                                 Authentication authentication) {
        User seller = currentUser(authentication);
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));

        Long sellerId = seller.getId().longValue();
        boolean isAdmin = "ADMIN".equalsIgnoreCase(seller.getRole());
        if (!isAdmin && !sellerId.equals(product.getSellerId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your product");
        }

        if (payload.getName() != null && !payload.getName().isBlank()) {
            product.setName(payload.getName().trim());
        }
        if (payload.getBrand() != null) {
            product.setBrand(payload.getBrand());
        }
        if (payload.getDescription() != null) {
            product.setDescription(payload.getDescription());
        }
        if (payload.getPrice() != null && payload.getPrice() >= 0) {
            product.setPrice(payload.getPrice());
        }
        if (payload.getCategory() != null) {
            product.setCategory(payload.getCategory());
        }
        if (payload.getImage() != null) {
            product.setImage(payload.getImage());
        }
        if (payload.getStock() != null && payload.getStock() >= 0) {
            product.setStock(payload.getStock());
        }

        return productRepository.save(product);
    }

    @DeleteMapping("/products/{id}")
    public ResponseEntity<Map<String, Object>> deleteProduct(@PathVariable Integer id,
                                                             Authentication authentication) {
        User seller = currentUser(authentication);
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));

        Long sellerId = seller.getId().longValue();
        boolean isAdmin = "ADMIN".equalsIgnoreCase(seller.getRole());
        if (!isAdmin && !sellerId.equals(product.getSellerId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your product");
        }

        productRepository.delete(product);
        return ResponseEntity.ok(Map.of("deleted", true, "id", id));
    }
}
