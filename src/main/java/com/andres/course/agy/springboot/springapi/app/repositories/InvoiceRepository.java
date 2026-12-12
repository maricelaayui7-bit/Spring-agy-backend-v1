package com.andres.course.agy.springboot.springapi.app.repositories;

import com.andres.course.agy.springboot.springapi.app.models.Invoice;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    @Override
    @EntityGraph(attributePaths = {"customer", "items"})
    List<Invoice> findAll();

    @Override
    @EntityGraph(attributePaths = {"customer"})
    Page<Invoice> findAll(Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"customer", "items"})
    Optional<Invoice> findById(Long id);

    @EntityGraph(attributePaths = {"customer", "items"})
    Optional<Invoice> findByInvoiceNumber(String invoiceNumber);

    @EntityGraph(attributePaths = {"customer", "items"})
    List<Invoice> findByCustomerIdOrderByIssuedAtDesc(Long customerId);

    @EntityGraph(attributePaths = {"customer"})
    Page<Invoice> findByCustomerId(Long customerId, Pageable pageable);

    @EntityGraph(attributePaths = {"customer"})
    @Query("SELECT i FROM Invoice i WHERE " +
            "LOWER(i.invoiceNumber) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "(i.description IS NOT NULL AND LOWER(i.description) LIKE LOWER(CONCAT('%', :search, '%'))) OR " +
            "LOWER(i.customer.name) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(i.customer.lastname) LIKE LOWER(CONCAT('%', :search, '%'))")
    Page<Invoice> search(@Param("search") String search, Pageable pageable);
}
