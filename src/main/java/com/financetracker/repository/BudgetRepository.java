package com.financetracker.repository;

import com.financetracker.entity.Budget;
import com.financetracker.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BudgetRepository extends JpaRepository<Budget, Long> {

    List<Budget> findByUserAndYearAndMonth(User user, int year, int month);

    Optional<Budget> findByIdAndUser(Long id, User user);

    Optional<Budget> findByUserAndYearAndMonthAndCategoryId(
            User user, int year, int month, Long categoryId);
}
