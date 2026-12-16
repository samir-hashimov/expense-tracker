package com.expensetracker.service;

import com.expensetracker.dao.entity.Transaction;
import com.expensetracker.dao.repository.TransactionRepository;
import com.expensetracker.dao.repository.UserRepository;
import com.expensetracker.dto.request.TransactionRequest;
import com.expensetracker.dto.response.TransactionResponse;

import com.expensetracker.exception.ResourceNotFoundException;
import com.expensetracker.mapper.TransactionMapper;
import com.expensetracker.util.Category;
import com.expensetracker.util.SecurityUtils;
import com.expensetracker.util.TransactionType;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository repository;
    private final UserRepository userRepository;
    private final TransactionMapper mapper;

    @Transactional
    public TransactionResponse create(TransactionRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();

        Transaction transaction = mapper.toEntity(request);
        transaction.setUser(userRepository.getReferenceById(userId));

        Transaction saved = repository.save(transaction);
        log.info("Transaction created, id={}, userId={}", saved.getId(), userId);
        return mapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public TransactionResponse getById(Long id) {
        return mapper.toResponse(findOwnedOrThrow(id));
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getAll(TransactionType type, Category category,
                                            LocalDate from, LocalDate to) {
        Long userId = SecurityUtils.getCurrentUserId();
        Sort sort = Sort.by(Sort.Direction.DESC, "date")
                .and(Sort.by(Sort.Direction.DESC, "id"));

        return repository.findAll(buildSpec(userId, type, category, from, to), sort)
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional
    public TransactionResponse update(Long id, TransactionRequest request) {
        Transaction entity = findOwnedOrThrow(id);
        mapper.updateEntity(entity, request);
        log.info("Transaction updated, id={}", id);
        return mapper.toResponse(repository.save(entity));
    }

    @Transactional
    public void delete(Long id) {
        Transaction entity = findOwnedOrThrow(id);
        repository.delete(entity);
        log.info("Transaction deleted, id={}", id);
    }

    /** Başqasının əməliyyatı üçün də 404 qaytarır: varlığını açıqlamırıq. */
    private Transaction findOwnedOrThrow(Long id) {
        return repository.findByIdAndUserId(id, SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> ResourceNotFoundException.transaction(id));
    }

    private Specification<Transaction> buildSpec(Long userId, TransactionType type, Category category,
                                                 LocalDate from, LocalDate to) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("user").get("id"), userId));
            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (category != null) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("date"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("date"), to));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}