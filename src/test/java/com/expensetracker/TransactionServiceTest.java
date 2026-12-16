package com.expensetracker;

import com.expensetracker.dao.entity.Transaction;
import com.expensetracker.dao.entity.User;
import com.expensetracker.dao.repository.TransactionRepository;
import com.expensetracker.dao.repository.UserRepository;
import com.expensetracker.dto.request.TransactionRequest;
import com.expensetracker.dto.response.TransactionResponse;
import com.expensetracker.exception.ResourceNotFoundException;
import com.expensetracker.mapper.TransactionMapper;
import com.expensetracker.service.TransactionService;
import com.expensetracker.util.Category;
import com.expensetracker.util.TransactionType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    private static final long CURRENT_USER_ID = 1L;

    @Mock
    private TransactionRepository repository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private TransactionMapper mapper;

    @InjectMocks
    private TransactionService service;

    @BeforeEach
    void setUp() {
        TestAuth.loginAs(CURRENT_USER_ID);
    }

    @AfterEach
    void tearDown() {
        TestAuth.clear();
    }

    @Test
    void create_attachesTransactionToCurrentUser() {
        TransactionRequest request = new TransactionRequest();
        request.setType(TransactionType.EXPENSE);
        request.setCategory(Category.FOOD);
        request.setAmount(new BigDecimal("25.50"));
        request.setDate(LocalDate.of(2026, 12, 7));

        Transaction entity = new Transaction();
        User userRef = User.builder().id(CURRENT_USER_ID).build();
        TransactionResponse response = new TransactionResponse(10L, TransactionType.EXPENSE, Category.FOOD,
                new BigDecimal("25.50"), null, LocalDate.of(2026, 12, 7), null, null);

        when(mapper.toEntity(request)).thenReturn(entity);
        when(userRepository.getReferenceById(CURRENT_USER_ID)).thenReturn(userRef);
        when(repository.save(entity)).thenReturn(entity);
        when(mapper.toResponse(entity)).thenReturn(response);

        TransactionResponse result = service.create(request);

        assertSame(response, result);
        assertSame(userRef, entity.getUser());
    }

    @Test
    void getById_ofAnotherUsersTransaction_throwsNotFound() {
        when(repository.findByIdAndUserId(99L, CURRENT_USER_ID)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.getById(99L));
    }

    @Test
    void update_ofAnotherUsersTransaction_throwsNotFound() {
        when(repository.findByIdAndUserId(99L, CURRENT_USER_ID)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.update(99L, new TransactionRequest()));

        verify(repository, never()).save(any(Transaction.class));
    }

    @Test
    void delete_ofAnotherUsersTransaction_throwsNotFoundAndDeletesNothing() {
        when(repository.findByIdAndUserId(99L, CURRENT_USER_ID)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.delete(99L));

        verify(repository, never()).delete(any(Transaction.class));
    }
}