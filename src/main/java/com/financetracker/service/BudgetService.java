package com.financetracker.service;

import com.financetracker.dto.BudgetRequest;
import com.financetracker.dto.BudgetResponse;
import com.financetracker.entity.Budget;
import com.financetracker.entity.Category;
import com.financetracker.entity.TransactionType;
import com.financetracker.entity.User;
import com.financetracker.exception.BadRequestException;
import com.financetracker.exception.ResourceNotFoundException;
import com.financetracker.repository.BudgetRepository;
import com.financetracker.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final CategoryService categoryService;
    private final TransactionRepository transactionRepository;

    public List<BudgetResponse> getBudgetsForMonth(User user, int year, int month) {
        return budgetRepository.findByUserAndYearAndMonth(user, year, month)
                .stream()
                .map(budget -> toResponse(budget, user))
                .toList();
    }

    @Transactional
    public BudgetResponse createOrUpdateBudget(User user, BudgetRequest request) {
        Category category = categoryService.getCategoryForUser(user, request.getCategoryId());
        if (category.getType() != TransactionType.EXPENSE) {
            throw new BadRequestException("Budgets can only be set for expense categories");
        }

        Budget budget = budgetRepository
                .findByUserAndYearAndMonthAndCategoryId(
                        user, request.getYear(), request.getMonth(), request.getCategoryId())
                .orElse(Budget.builder()
                        .year(request.getYear())
                        .month(request.getMonth())
                        .category(category)
                        .user(user)
                        .build());

        budget.setMonthlyLimit(request.getMonthlyLimit());
        return toResponse(budgetRepository.save(budget), user);
    }

    @Transactional
    public void deleteBudget(User user, Long id) {
        Budget budget = budgetRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Budget not found"));
        budgetRepository.delete(budget);
    }

    private BudgetResponse toResponse(Budget budget, User user) {
        LocalDate start = LocalDate.of(budget.getYear(), budget.getMonth(), 1);
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());

        BigDecimal spent = transactionRepository.sumAmountByUserAndCategoryAndDateRange(
                user, TransactionType.EXPENSE, budget.getCategory().getId(), start, end);

        BigDecimal remaining = budget.getMonthlyLimit().subtract(spent);

        return BudgetResponse.builder()
                .id(budget.getId())
                .year(budget.getYear())
                .month(budget.getMonth())
                .monthlyLimit(budget.getMonthlyLimit())
                .spent(spent)
                .remaining(remaining)
                .categoryId(budget.getCategory().getId())
                .categoryName(budget.getCategory().getName())
                .overBudget(remaining.compareTo(BigDecimal.ZERO) < 0)
                .build();
    }
}
