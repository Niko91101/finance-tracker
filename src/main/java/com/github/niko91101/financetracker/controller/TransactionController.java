package com.github.niko91101.financetracker.controller;

import com.github.niko91101.financetracker.dto.request.CreateTransactionRequest;
import com.github.niko91101.financetracker.dto.request.UpdateTransactionRequest;
import com.github.niko91101.financetracker.dto.response.TransactionResponse;
import com.github.niko91101.financetracker.dto.response.TransactionShortResponse;
import com.github.niko91101.financetracker.enums.TypeTransactions;
import com.github.niko91101.financetracker.mapper.TransactionMapper;
import com.github.niko91101.financetracker.security.CustomUserDetails;
import com.github.niko91101.financetracker.service.TransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/transaction")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;
    private final TransactionMapper transactionMapper;

    @GetMapping
    public ResponseEntity<List<TransactionResponse>> getAllTransactions() {
        return ResponseEntity.ok(transactionService.getAllTransaction());
    }

    @GetMapping("/{id}")
    public ResponseEntity<TransactionResponse> getTransactionById(@PathVariable Long id,
                                                                  @AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(transactionService.getTransactionById(id, user.getUserId()));
    }

    @GetMapping("/filter")
    public ResponseEntity<Page<TransactionResponse>> getFilteredTransactions(
            @RequestParam Long userId,
            @RequestParam(required = false) TypeTransactions type,
            @RequestParam(required = false) BigDecimal minAmount,
            Pageable pageable
    ) {
        return ResponseEntity.ok(
                transactionService.findTransactions(userId, type, minAmount, pageable)
                        .map(transactionMapper::toResponse)
        );
    }

    @GetMapping("/short")
    public ResponseEntity<List<TransactionShortResponse>> getShortTransaction(@RequestParam Long userId) {
        return ResponseEntity.ok(
                transactionService.findShortTransaction(userId));
    }

    @PostMapping
    public ResponseEntity<TransactionResponse> saveTransaction(@Valid @RequestBody CreateTransactionRequest transaction,
                                                               @AuthenticationPrincipal CustomUserDetails user) {
        TransactionResponse savedTransaction = transactionService.saveTransaction(transaction, user.getUserId());

        return ResponseEntity.created(URI.create("transaction/" + savedTransaction.getId())).body(savedTransaction);
    }

    @PutMapping("/{id}")
    public ResponseEntity<TransactionResponse> updateTransaction(@Valid @RequestBody UpdateTransactionRequest transaction, @PathVariable Long id) {
        return ResponseEntity.ok(transactionService.updateTransaction(id, transaction));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTransaction(@PathVariable Long id) {
        transactionService.deleteTransaction(id);
        return ResponseEntity.noContent().build();
    }

}
