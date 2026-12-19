package com.bmsce.restaurantreservation.service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

import com.bmsce.restaurantreservation.entity.Customer;
import com.bmsce.restaurantreservation.repository.CustomerRepository;
import com.bmsce.restaurantreservation.repository.ReservationRepository;

@Service
@Transactional(readOnly = true)
public class CustomerService {

    private static final Pattern PHONE = Pattern.compile("[+]?[0-9](?:[ -]?[0-9]){6,14}");
    private static final String DOMAIN_LABEL = "[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?";
    private static final Pattern EMAIL = Pattern.compile(
            "[^@\\s.]+(?:[.][^@\\s.]+)*@" + DOMAIN_LABEL + "(?:[.]" + DOMAIN_LABEL + ")+");

    private final CustomerRepository customerRepository;
    private final ReservationRepository reservationRepository;

    public CustomerService(CustomerRepository customerRepository, ReservationRepository reservationRepository) {
        this.customerRepository = customerRepository;
        this.reservationRepository = reservationRepository;
    }

    @Transactional
    public Customer registerCustomer(Customer customer) {
        Assert.notNull(customer, "Customer is required");
        Assert.isNull(customer.getCustomerId(), "New customers must not have an ID");
        validate(customer);
        return customerRepository.save(customer);
    }

    public List<Customer> getAllCustomers() {
        return customerRepository.findAll();
    }

    public Customer getCustomerById(Integer customerId) {
        return customerRepository.findById(customerId)
                .orElseThrow(() -> new NoSuchElementException("Customer not found with ID: " + customerId));
    }

    @Transactional
    public Customer updateCustomer(Integer customerId, Customer customer) {
        Customer existing = getCustomerById(customerId);
        Assert.notNull(customer, "Customer is required");
        validate(customer);
        existing.setCustomerName(customer.getCustomerName());
        existing.setPhone(customer.getPhone());
        existing.setEmail(customer.getEmail());
        existing.setNotes(customer.getNotes());
        return customerRepository.save(existing);
    }

    @Transactional
    public void deleteCustomer(Integer customerId) {
        Customer customer = getCustomerById(customerId);
        Assert.state(!reservationRepository.existsByCustomer(customer), "Customer is referenced by reservations");
        customerRepository.delete(customer);
    }

    private void validate(Customer customer) {
        Assert.hasText(customer.getCustomerName(), "Customer name is required");
        Assert.isTrue(customer.getCustomerName().length() <= 100, "Customer name exceeds 100 characters");
        String phone = customer.getPhone();
        Assert.hasText(phone, "Phone number is required");
        Assert.isTrue(phone.length() <= 20 && PHONE.matcher(phone).matches(), "Invalid phone number");
        String email = customer.getEmail();
        if (email != null && !email.isEmpty()) {
            Assert.isTrue(email.length() <= 254 && EMAIL.matcher(email).matches(), "Invalid email address");
        }
    }
}
