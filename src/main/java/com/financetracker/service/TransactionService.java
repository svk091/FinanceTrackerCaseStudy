package com.financetracker.service;

import com.financetracker.dto.TransactionRequest;
import com.financetracker.dto.TransactionResponse;
import com.financetracker.entity.Category;
import com.financetracker.entity.Transaction;
import com.financetracker.entity.User;
import com.financetracker.exception.BadRequestException;
import com.financetracker.exception.ResourceNotFoundException;
import com.financetracker.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final CategoryService categoryService;

    public List<TransactionResponse> getAllTransactions(User user) {
        return transactionRepository.findByUserOrderByTransactionDateDesc(user)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public List<TransactionResponse> getTransactionsByDateRange(
            User user, LocalDate start, LocalDate end) {
        return transactionRepository
                .findByUserAndTransactionDateBetweenOrderByTransactionDateDesc(user, start, end)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public TransactionResponse getTransaction(User user, Long id) {
        return toResponse(findTransaction(user, id));
    }

    @Transactional
    public TransactionResponse createTransaction(User user, TransactionRequest request) {
        Category category = categoryService.getCategoryForUser(user, request.getCategoryId());
        validateCategoryType(category, request);

        Transaction transaction = Transaction.builder()
                .description(request.getDescription())
                .amount(request.getAmount())
                .type(request.getType())
                .transactionDate(request.getTransactionDate())
                .category(category)
                .user(user)
                .build();

        return toResponse(transactionRepository.save(transaction));
    }

    @Transactional
    public TransactionResponse updateTransaction(User user, Long id, TransactionRequest request) {
        Transaction transaction = findTransaction(user, id);
        Category category = categoryService.getCategoryForUser(user, request.getCategoryId());
        validateCategoryType(category, request);

        transaction.setDescription(request.getDescription());
        transaction.setAmount(request.getAmount());
        transaction.setType(request.getType());
        transaction.setTransactionDate(request.getTransactionDate());
        transaction.setCategory(category);

        return toResponse(transactionRepository.save(transaction));
    }

    @Transactional
    public void deleteTransaction(User user, Long id) {
        Transaction transaction = findTransaction(user, id);
        transactionRepository.delete(transaction);
    }

    public List<Transaction> getExpenseTransactionsForMonth(User user, int year, int month) {
        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
        return transactionRepository.findByUserAndTypeAndTransactionDateBetween(
                user, com.financetracker.entity.TransactionType.EXPENSE, start, end);
    }

    private Transaction findTransaction(User user, Long id) {
        return transactionRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found"));
    }

    private void validateCategoryType(Category category, TransactionRequest request) {
        if (category.getType() != request.getType()) {
            throw new BadRequestException("Category type must match transaction type");
        }
    }

    private TransactionResponse toResponse(Transaction transaction) {
        return TransactionResponse.builder()
                .id(transaction.getId())
                .description(transaction.getDescription())
                .amount(transaction.getAmount())
                .type(transaction.getType())
                .transactionDate(transaction.getTransactionDate())
                .categoryId(transaction.getCategory().getId())
                .categoryName(transaction.getCategory().getName())
                .build();
    }
}
