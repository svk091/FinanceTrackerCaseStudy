package com.financetracker.service;

import com.financetracker.dto.*;
import com.financetracker.entity.Transaction;
import com.financetracker.entity.TransactionType;
import com.financetracker.entity.User;
import com.financetracker.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final TransactionRepository transactionRepository;
    private final TransactionService transactionService;

    public DashboardResponse getDashboard(User user, int year, int month) {
        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());

        BigDecimal totalIncome = transactionRepository.sumAmountByUserAndTypeAndDateRange(
                user, TransactionType.INCOME, start, end);
        BigDecimal totalExpense = transactionRepository.sumAmountByUserAndTypeAndDateRange(
                user, TransactionType.EXPENSE, start, end);

        List<Transaction> monthTransactions = transactionRepository
                .findByUserAndTransactionDateBetweenOrderByTransactionDateDesc(user, start, end);

        List<CategorySummary> expensesByCategory = monthTransactions.stream()
                .filter(t -> t.getType() == TransactionType.EXPENSE)
                .collect(Collectors.groupingBy(
                        t -> t.getCategory().getId(),
                        Collectors.reducing(
                                BigDecimal.ZERO,
                                Transaction::getAmount,
                                BigDecimal::add)))
                .entrySet().stream()
                .map(entry -> {
                    Transaction sample = monthTransactions.stream()
                            .filter(t -> t.getCategory().getId().equals(entry.getKey()))
                            .findFirst()
                            .orElseThrow();
                    return CategorySummary.builder()
                            .categoryId(entry.getKey())
                            .categoryName(sample.getCategory().getName())
                            .total(entry.getValue())
                            .build();
                })
                .sorted(Comparator.comparing(CategorySummary::getTotal).reversed())
                .toList();

        List<MonthlySummary> monthlyTrend = buildMonthlyTrend(user, year, month);

        List<TransactionResponse> recentTransactions = transactionService
                .getTransactionsByDateRange(user, start, end)
                .stream()
                .limit(10)
                .toList();

        return DashboardResponse.builder()
                .totalIncome(totalIncome)
                .totalExpense(totalExpense)
                .balance(totalIncome.subtract(totalExpense))
                .expensesByCategory(expensesByCategory)
                .monthlyTrend(monthlyTrend)
                .recentTransactions(recentTransactions)
                .build();
    }

    private List<MonthlySummary> buildMonthlyTrend(User user, int year, int month) {
        List<MonthlySummary> trend = new ArrayList<>();
        LocalDate current = LocalDate.of(year, month, 1);

        for (int i = 5; i >= 0; i--) {
            LocalDate monthStart = current.minusMonths(i);
            LocalDate monthEnd = monthStart.withDayOfMonth(monthStart.lengthOfMonth());

            BigDecimal income = transactionRepository.sumAmountByUserAndTypeAndDateRange(
                    user, TransactionType.INCOME, monthStart, monthEnd);
            BigDecimal expense = transactionRepository.sumAmountByUserAndTypeAndDateRange(
                    user, TransactionType.EXPENSE, monthStart, monthEnd);

            trend.add(MonthlySummary.builder()
                    .year(monthStart.getYear())
                    .month(monthStart.getMonthValue())
                    .income(income)
                    .expense(expense)
                    .build());
        }
        return trend;
    }
}
