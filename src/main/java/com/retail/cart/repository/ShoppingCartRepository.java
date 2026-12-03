package com.retail.cart.repository;

import com.retail.cart.model.ShoppingCart;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface ShoppingCartRepository extends MongoRepository<ShoppingCart, String> {

    Optional<ShoppingCart> findByCustomerId(String customerId);

    boolean existsByCustomerId(String customerId);

    void deleteByCustomerId(String customerId);
}
