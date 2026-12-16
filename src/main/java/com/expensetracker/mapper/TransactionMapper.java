package com.expensetracker.mapper;

import com.expensetracker.dao.entity.Transaction;
import com.expensetracker.dto.request.TransactionRequest;
import com.expensetracker.dto.response.TransactionResponse;
import org.springframework.stereotype.Component;

@Component
public class TransactionMapper {

    public Transaction toEntity(TransactionRequest request) {
        return Transaction.builder()
                .type(request.getType())
                .category(request.getCategory())
                .amount(request.getAmount())
                .description(request.getDescription())
                .date(request.getDate())
                .build();
    }

    public void updateEntity(Transaction entity, TransactionRequest request) {
        entity.setType(request.getType());
        entity.setCategory(request.getCategory());
        entity.setAmount(request.getAmount());
        entity.setDescription(request.getDescription());
        entity.setDate(request.getDate());
    }

    public TransactionResponse toResponse(Transaction entity) {
        return new TransactionResponse(
                entity.getId(),
                entity.getType(),
                entity.getCategory(),
                entity.getAmount(),
                entity.getDescription(),
                entity.getDate(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}