package com.demo.product.controller;

import com.demo.product.model.ApplicationRequest;
import com.demo.product.model.Product;
import com.demo.product.model.RequestDto;
import com.demo.product.repository.ApplicationRequestRepository;
import com.demo.product.repository.ProductRepository;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/requests")
public class ApplicationRequestController {

    private static final Logger log = LoggerFactory.getLogger(ApplicationRequestController.class);

    private final ApplicationRequestRepository applicationRequestRepository;

    public ApplicationRequestController(ApplicationRequestRepository applicationRequestRepository) {
        this.applicationRequestRepository = applicationRequestRepository;
    }

    @PostMapping
    @PreAuthorize("hasRole('USER')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationRequest create(@RequestBody RequestDto input) {
        ApplicationRequest request = new ApplicationRequest();

        request.setAmount(input.getAmount());
        request.setPurpose(input.getPurpose());

        request = applicationRequestRepository.save(request);

        log.info("Created request {} ({})", request.getId(), request.getPurpose());
        return request;
    }
}
