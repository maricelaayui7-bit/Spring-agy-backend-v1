package com.andres.course.agy.springboot.springapi.app.services;

import com.andres.course.agy.springboot.springapi.app.dto.CustomerDto;
import com.andres.course.agy.springboot.springapi.app.exceptions.EmailAlreadyExistsException;
import com.andres.course.agy.springboot.springapi.app.mappers.CustomerMapper;
import com.andres.course.agy.springboot.springapi.app.models.Customer;
import com.andres.course.agy.springboot.springapi.app.repositories.CustomerRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final CustomerMapper customerMapper;

    public CustomerServiceImpl(CustomerRepository customerRepository, CustomerMapper customerMapper) {
        this.customerRepository = customerRepository;
        this.customerMapper = customerMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CustomerDto> findAll() {
        return customerRepository.findAll()
                .stream()
                .map(customerMapper::entityToDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CustomerDto> findAll(Pageable pageable) {
        return customerRepository.findAll(pageable)
                .map(customerMapper::entityToDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CustomerDto> findAll(String search, Pageable pageable) {
        if (search != null && !search.isBlank()) {
            return customerRepository.search(search.trim(), pageable)
                    .map(customerMapper::entityToDto);
        }
        return findAll(pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CustomerDto> findById(Long id) {
        return customerRepository.findById(id)
                .map(customerMapper::entityToDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CustomerDto> findByEmail(String email) {
        return customerRepository.findByEmail(email)
                .map(customerMapper::entityToDto);
    }

    @Override
    @Transactional
    public CustomerDto save(CustomerDto customerDto) {
        if (customerRepository.findByEmail(customerDto.email()).isPresent()) {
            throw new EmailAlreadyExistsException("El email '" + customerDto.email() + "' ya está en uso");
        }
        Customer customer = customerMapper.dtoToEntity(customerDto);
        customer.setId(null);
        Customer savedCustomer = customerRepository.save(customer);
        return customerMapper.entityToDto(savedCustomer);
    }

    @Override
    @Transactional
    public Optional<CustomerDto> update(Long id, CustomerDto customerDto) {
        return customerRepository.findById(id).map(customerDb -> {
            customerRepository.findByEmail(customerDto.email())
                    .filter(existing -> !existing.getId().equals(id))
                    .ifPresent(existing -> {
                        throw new EmailAlreadyExistsException("El email '" + customerDto.email() + "' ya está en uso");
                    });
            customerDb.setName(customerDto.name());
            customerDb.setLastname(customerDto.lastname());
            customerDb.setEmail(customerDto.email());
            customerDb.setPhone(customerDto.phone());
            Customer updatedCustomer = customerRepository.save(customerDb);
            return customerMapper.entityToDto(updatedCustomer);
        });
    }

    @Override
    @Transactional
    public Optional<CustomerDto> delete(Long id) {
        return customerRepository.findById(id).map(customerDb -> {
            customerRepository.delete(customerDb);
            return customerMapper.entityToDto(customerDb);
        });
    }
}
