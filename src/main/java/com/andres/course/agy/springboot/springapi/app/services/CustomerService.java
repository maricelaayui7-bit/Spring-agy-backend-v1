package com.andres.course.agy.springboot.springapi.app.services;

import com.andres.course.agy.springboot.springapi.app.dto.CustomerDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface CustomerService {

    List<CustomerDto> findAll();

    Page<CustomerDto> findAll(Pageable pageable);

    Page<CustomerDto> findAll(String search, Pageable pageable);

    Optional<CustomerDto> findById(Long id);

    Optional<CustomerDto> findByEmail(String email);

    CustomerDto save(CustomerDto customerDto);

    Optional<CustomerDto> update(Long id, CustomerDto customerDto);

    Optional<CustomerDto> delete(Long id);
}
