package com.flexora.backend.service.customer;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import com.flexora.backend.repository.CustomerRepositoryGoogleService;
import com.flexora.backend.entity.Customer;

import java.util.List;

// Shares its class name with service/serviceImpl/CustomerServiceImpl, so the
// default bean name collides. They implement different interfaces, so an
// explicit name is enough.
@Service("legacyCustomerService")
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepositoryGoogleService customerRepositoryGoogleService;

    public CustomerServiceImpl(CustomerRepositoryGoogleService customerRepositoryGoogleService) {
        this.customerRepositoryGoogleService = customerRepositoryGoogleService;
    }

    @Override
    public Customer findByCustomerId(int customerId) {
        return customerRepositoryGoogleService.findByCustomerId(customerId);
    }

    @Override
    public Customer findByEmail(String email) {
        return customerRepositoryGoogleService.findByEmail(email);
    }

    @Override
    public List<Customer> findByUserId(int userId) {
        return customerRepositoryGoogleService.findByUserId(userId);
    }

    @Override
    public List<Customer> findAll() {
        return customerRepositoryGoogleService.findAll();
    }

    @Override
    public Customer save(Customer customer) {
        return customerRepositoryGoogleService.save(customer);
    }

    @Override
    public void delete(Customer customer) {
        customerRepositoryGoogleService.delete(customer);
    }

    @Override
    public List<Customer> getRecentCustomers(int userId, int limit) {
        Pageable pageable = PageRequest.of(0, limit);
        return customerRepositoryGoogleService.findByUserIdOrderByCreatedAtDesc(userId, pageable);
    }

    @Override
    public long countByUserId(int userId) {
        return customerRepositoryGoogleService.countByUserId(userId);
    }
}
