package com.felippe.banking.auth.application;

import com.felippe.banking.customer.domain.CustomerId;

public interface TokenIssuer {
    IssuedToken issue(CustomerId customerId);
}
