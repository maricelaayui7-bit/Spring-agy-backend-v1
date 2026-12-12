package com.andres.course.agy.springboot.springapi.app.services;

import com.andres.course.agy.springboot.springapi.app.dto.InvoiceDto;
import com.andres.course.agy.springboot.springapi.app.exceptions.CustomerNotFoundException;
import com.andres.course.agy.springboot.springapi.app.exceptions.InvoiceNumberAlreadyExistsException;
import com.andres.course.agy.springboot.springapi.app.mappers.InvoiceMapper;
import com.andres.course.agy.springboot.springapi.app.models.Customer;
import com.andres.course.agy.springboot.springapi.app.models.Invoice;
import com.andres.course.agy.springboot.springapi.app.models.InvoiceItem;
import com.andres.course.agy.springboot.springapi.app.models.InvoiceStatus;
import com.andres.course.agy.springboot.springapi.app.repositories.CustomerRepository;
import com.andres.course.agy.springboot.springapi.app.repositories.InvoiceRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class InvoiceServiceImpl implements InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final CustomerRepository customerRepository;
    private final InvoiceMapper invoiceMapper;

    public InvoiceServiceImpl(
            InvoiceRepository invoiceRepository,
            CustomerRepository customerRepository,
            InvoiceMapper invoiceMapper) {
        this.invoiceRepository = invoiceRepository;
        this.customerRepository = customerRepository;
        this.invoiceMapper = invoiceMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<InvoiceDto> findAll() {
        return invoiceRepository.findAll()
                .stream()
                .map(invoiceMapper::entityToDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InvoiceDto> findAll(Pageable pageable) {
        return invoiceRepository.findAll(pageable)
                .map(invoiceMapper::entityToDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InvoiceDto> findAll(String search, Pageable pageable) {
        if (search != null && !search.isBlank()) {
            return invoiceRepository.search(search.trim(), pageable)
                    .map(invoiceMapper::entityToDto);
        }
        return findAll(pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public List<InvoiceDto> findByCustomerId(Long customerId) {
        ensureCustomerExists(customerId);
        return invoiceRepository.findByCustomerIdOrderByIssuedAtDesc(customerId)
                .stream()
                .map(invoiceMapper::entityToDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InvoiceDto> findByCustomerId(Long customerId, Pageable pageable) {
        ensureCustomerExists(customerId);
        return invoiceRepository.findByCustomerId(customerId, pageable)
                .map(invoiceMapper::entityToDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<InvoiceDto> findById(Long id) {
        return invoiceRepository.findById(id)
                .map(invoiceMapper::entityToDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<InvoiceDto> findByInvoiceNumber(String invoiceNumber) {
        return invoiceRepository.findByInvoiceNumber(invoiceNumber)
                .map(invoiceMapper::entityToDto);
    }

    @Override
    @Transactional
    public InvoiceDto save(InvoiceDto invoiceDto) {
        if (invoiceDto.customerId() == null) {
            throw new IllegalArgumentException("El id del cliente es obligatorio");
        }
        return saveForCustomer(invoiceDto.customerId(), invoiceDto);
    }

    @Override
    @Transactional
    public InvoiceDto saveForCustomer(Long customerId, InvoiceDto invoiceDto) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new CustomerNotFoundException("Cliente no encontrado con id: " + customerId));

        if (invoiceRepository.findByInvoiceNumber(invoiceDto.invoiceNumber()).isPresent()) {
            throw new InvoiceNumberAlreadyExistsException(
                    "El número de factura '" + invoiceDto.invoiceNumber() + "' ya está en uso");
        }

        Invoice invoice = invoiceMapper.dtoToEntity(invoiceDto);
        invoice.setId(null);
        invoice.setCustomer(customer);
        if (invoice.getItems() != null) {
            for (InvoiceItem item : invoice.getItems()) {
                item.setId(null);
            }
        }
        invoice.recalculateTotal();

        Invoice savedInvoice = invoiceRepository.save(invoice);
        return invoiceMapper.entityToDto(savedInvoice);
    }

    @Override
    @Transactional
    public Optional<InvoiceDto> update(Long id, InvoiceDto invoiceDto) {
        return invoiceRepository.findById(id).map(invoiceDb -> {
            invoiceRepository.findByInvoiceNumber(invoiceDto.invoiceNumber())
                    .filter(existing -> !existing.getId().equals(id))
                    .ifPresent(existing -> {
                        throw new InvoiceNumberAlreadyExistsException(
                                "El número de factura '" + invoiceDto.invoiceNumber() + "' ya está en uso");
                    });

            if (invoiceDto.customerId() != null && !invoiceDto.customerId().equals(invoiceDb.getCustomer().getId())) {
                Customer customer = customerRepository.findById(invoiceDto.customerId())
                        .orElseThrow(() -> new CustomerNotFoundException(
                                "Cliente no encontrado con id: " + invoiceDto.customerId()));
                invoiceDb.setCustomer(customer);
            }

            invoiceDb.setInvoiceNumber(invoiceDto.invoiceNumber());
            invoiceDb.setDescription(invoiceDto.description());
            if (invoiceDto.status() != null) {
                invoiceDb.setStatus(invoiceDto.status());
            } else if (invoiceDb.getStatus() == null) {
                invoiceDb.setStatus(InvoiceStatus.PENDING);
            }
            if (invoiceDto.issuedAt() != null) {
                invoiceDb.setIssuedAt(invoiceDto.issuedAt());
            }
            invoiceDb.setDueAt(invoiceDto.dueAt());

            List<InvoiceItem> newItems = invoiceDto.items() == null
                    ? List.of()
                    : invoiceDto.items().stream()
                            .map(itemDto -> {
                                InvoiceItem item = invoiceMapper.itemDtoToEntity(itemDto);
                                item.setId(null);
                                return item;
                            })
                            .toList();

            invoiceDb.replaceItems(newItems);
            invoiceDb.recalculateTotal();

            Invoice updatedInvoice = invoiceRepository.save(invoiceDb);
            return invoiceMapper.entityToDto(updatedInvoice);
        });
    }

    @Override
    @Transactional
    public Optional<InvoiceDto> delete(Long id) {
        return invoiceRepository.findById(id).map(invoiceDb -> {
            InvoiceDto dto = invoiceMapper.entityToDto(invoiceDb);
            invoiceRepository.delete(invoiceDb);
            return dto;
        });
    }

    private void ensureCustomerExists(Long customerId) {
        if (!customerRepository.existsById(customerId)) {
            throw new CustomerNotFoundException("Cliente no encontrado con id: " + customerId);
        }
    }
}
