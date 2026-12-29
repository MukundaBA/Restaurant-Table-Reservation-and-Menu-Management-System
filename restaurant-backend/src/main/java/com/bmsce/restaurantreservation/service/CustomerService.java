package com.bmsce.restaurantreservation.service;

import java.util.List;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

import com.bmsce.restaurantreservation.entity.Customer;
import com.bmsce.restaurantreservation.exception.InvalidRequestException;
import com.bmsce.restaurantreservation.exception.ResourceConflictException;
import com.bmsce.restaurantreservation.exception.ResourceNotFoundException;
import com.bmsce.restaurantreservation.repository.CustomerRepository;
import com.bmsce.restaurantreservation.repository.ReservationRepository;

@Service
@Transactional(readOnly = true)
public class CustomerService {

    private static final Pattern PHONE = Pattern.compile(Customer.PHONE_FORMAT);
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
        if (customer.getCustomerId() != null) {
            throw new InvalidRequestException("customerId", "New customers must not have an ID");
        }
        validate(customer);
        if (customer.getEmailNotificationsEnabled() == null) {
            customer.setEmailNotificationsEnabled(Boolean.TRUE);
        }
        return customerRepository.save(customer);
    }

    public List<Customer> getAllCustomers() {
        return customerRepository.findAll();
    }

    public Customer getCustomerById(Integer customerId) {
        return customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", customerId));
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
        if (customer.getEmailNotificationsEnabled() != null) {
            existing.setEmailNotificationsEnabled(customer.getEmailNotificationsEnabled());
        }
        return customerRepository.save(existing);
    }

    @Transactional
    public void deleteCustomer(Integer customerId) {
        Customer customer = getCustomerById(customerId);
        if (reservationRepository.existsByCustomer(customer)) {
            throw new ResourceConflictException("Customer is referenced by reservations");
        }
        customerRepository.delete(customer);
    }

    private void validate(Customer customer) {
        Assert.hasText(customer.getCustomerName(), "Customer name is required");
        Assert.isTrue(customer.getCustomerName().length() <= 100, "Customer name exceeds 100 characters");
        String phone = customer.getPhone();
        Assert.hasText(phone, "Phone number is required");
        Assert.isTrue(phone.length() <= 20 && PHONE.matcher(phone).matches(), "Invalid phone number");
        String email = customer.getEmail();
        if (email != null && !email.isEmpty() && (email.length() > 254 || !EMAIL.matcher(email).matches())) {
            throw new InvalidRequestException("email", "Invalid email address");
        }
    }
}
