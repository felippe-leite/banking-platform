package com.felippe.banking.customer.api;

import com.felippe.banking.customer.application.CustomerService;
import com.felippe.banking.customer.application.CustomerNotFoundException;
import com.felippe.banking.customer.domain.CustomerId;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/customers")
public class CustomerController {
    private final CustomerService service;

    public CustomerController(CustomerService service) { this.service = service; }

    @GetMapping("/{id}")
    public CustomerResponse find(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        if (!id.toString().equals(jwt.getClaimAsString("customer_id"))) {
            throw new CustomerNotFoundException();
        }
        return CustomerResponse.from(service.findById(new CustomerId(id))
                .orElseThrow(CustomerNotFoundException::new));
    }
}
