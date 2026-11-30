package com.demo.order.controller;

import com.demo.order.client.ProductClient;
import com.demo.order.client.ProductDto;
import com.demo.order.model.Order;
import com.demo.order.model.OrderRequest;
import com.demo.order.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private static final Logger log = LoggerFactory.getLogger(OrderController.class);

    private final ProductClient productClient;
    private final OrderRepository orderRepository;

    public OrderController(ProductClient productClient, OrderRepository orderRepository) {
        this.productClient = productClient;
        this.orderRepository = orderRepository;
    }

    @GetMapping
    public List<Order> findAll() {
        return orderRepository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Order> findById(@PathVariable("id") Long id) {
        return orderRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Order create(@RequestBody OrderRequest request,
                         @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        log.info("Creating order for productId={} quantity={}", request.getProductId(), request.getQuantity());

        // Service-to-service call: order-service asks product-service (via Eureka +
        // load balancer) whether the product exists and what it costs, forwarding the
        // caller's own bearer token so product-service can validate it independently.
        ProductDto product = productClient.getProduct(request.getProductId(), authorization);
        if (product == null) {
            log.warn("Product {} not found, rejecting order", request.getProductId());
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Product " + request.getProductId() + " not found");
        }

        BigDecimal total = product.getPrice().multiply(BigDecimal.valueOf(request.getQuantity()));
        Order order = new Order(null, product.getId(), product.getName(),
                request.getQuantity(), product.getPrice(), total);
        order = orderRepository.save(order);
        log.info("Order {} created: {} x {} = {}", order.getId(), order.getQuantity(), order.getProductName(), order.getTotal());
        return order;
    }
}
