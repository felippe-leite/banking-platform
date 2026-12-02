package com.felippe.banking.customer.infra;

import com.felippe.banking.customer.application.DuplicateCpfException;
import com.felippe.banking.customer.domain.Cpf;
import com.felippe.banking.customer.domain.Customer;
import com.felippe.banking.customer.domain.CustomerId;
import com.felippe.banking.customer.domain.CustomerRepository;
import java.util.Optional;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@Repository
@Profile("postgres")
public class JpaCustomerRepository implements CustomerRepository {

    private final CustomerJpaRepository jpaRepository;

    public JpaCustomerRepository(CustomerJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public void save(Customer customer) {
        try {
            jpaRepository.saveAndFlush(CustomerEntity.fromDomain(customer));
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateCpfException();
        }
    }

    @Override
    public Optional<Customer> findById(CustomerId id) {
        return jpaRepository.findById(id.value()).map(CustomerEntity::toDomain);
    }

    @Override
    public boolean existsByCpf(Cpf cpf) {
        return jpaRepository.existsByCpf(cpf.value());
    }
}
