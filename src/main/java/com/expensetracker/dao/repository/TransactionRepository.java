package com.expensetracker.dao.repository;

import com.expensetracker.dao.entity.Transaction;
import com.expensetracker.dto.response.CategoryTotalResponse;
import com.expensetracker.util.TransactionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface TransactionRepository
        extends JpaRepository<Transaction, Long>, JpaSpecificationExecutor<Transaction> {

    Optional<Transaction> findByIdAndUserId(Long id, Long userId);

    List<Transaction> findTop5ByUserIdOrderByDateDescIdDesc(Long userId);

    @Query("""
            select coalesce(sum(t.amount), 0)
            from Transaction t
            where t.user.id = :userId
              and t.type = :type
            """)
    BigDecimal sumByType(@Param("userId") Long userId,
                         @Param("type") TransactionType type);

    @Query("""
            select coalesce(sum(t.amount), 0)
            from Transaction t
            where t.user.id = :userId
              and t.type = :type
              and t.date between :startDate and :endDate
            """)
    BigDecimal sumByTypeAndDateBetween(@Param("userId") Long userId,
                                       @Param("type") TransactionType type,
                                       @Param("startDate") LocalDate startDate,
                                       @Param("endDate") LocalDate endDate);

    @Query("""
            select new com.expensetracker.dto.response.CategoryTotalResponse(t.category, sum(t.amount))
            from Transaction t
            where t.user.id = :userId
              and t.type = :type
              and t.date between :startDate and :endDate
            group by t.category
            order by sum(t.amount) desc
            """)
    List<CategoryTotalResponse> sumGroupedByCategory(@Param("userId") Long userId,
                                                     @Param("type") TransactionType type,
                                                     @Param("startDate") LocalDate startDate,
                                                     @Param("endDate") LocalDate endDate);

    @Query("""
            select extract(month from t.date), t.type, sum(t.amount)
            from Transaction t
            where t.user.id = :userId
              and t.date between :startDate and :endDate
            group by extract(month from t.date), t.type
            """)
    List<Object[]> sumGroupedByMonthAndType(@Param("userId") Long userId,
                                            @Param("startDate") LocalDate startDate,
                                            @Param("endDate") LocalDate endDate);
}