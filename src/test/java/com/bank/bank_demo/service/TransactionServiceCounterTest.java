package com.bank.bank_demo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.inOrder;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.Set;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import com.bank.bank_demo.Model.Account;
import com.bank.bank_demo.Model.Transaction;
import com.bank.bank_demo.repository.account_rp;
import com.bank.bank_demo.repository.transaction_rp;

@ExtendWith(MockitoExtension.class)
class TransactionServiceCounterTest {

    @Mock
    private transaction_rp transactionRepository;

    @Mock
    private account_rp accountRepository;

    @InjectMocks
    private transaction_service transactionService;

    @Test
    void depositIncrementsTransactionCountAtomicallyOnce() {
        UUID accountId = UUID.randomUUID();
        Account account = accountWithBalance(100.0);
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));
        when(accountRepository.allocateNextTransactionSequence(accountId.toString())).thenReturn(1L);
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        transactionService.deposit(accountId, 25.0);

        verify(accountRepository).allocateNextTransactionSequence(accountId.toString());
    }

    @Test
    void withdrawIncrementsTransactionCountAtomicallyOnce() {
        UUID accountId = UUID.randomUUID();
        Account account = accountWithBalance(100.0);
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));
        when(accountRepository.allocateNextTransactionSequence(accountId.toString())).thenReturn(1L);
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        transactionService.withdraw(accountId, 25.0);

        verify(accountRepository).allocateNextTransactionSequence(accountId.toString());
    }

    @Test
    void accountWithNoTransactionsHasZeroHistoryTotalWithoutCountQuery() {
        UUID accountId = UUID.randomUUID();
        Account account = accountWithBalance(0.0);
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));
        when(transactionRepository.findTransactionHistoryDeferred(eq(accountId.toString()), eq(25), eq(0L)))
                .thenReturn(List.of());

        var page = transactionService.getHistory(accountId, PageRequest.of(0, 25));

        assertEquals(0L, account.getTransactionCount());
        assertEquals(0L, page.getTotalElements());
        assertEquals(0, page.getTotalPages());
        verify(transactionRepository, never()).countTransactionHistoryByAccount(any());
    }

    @Test
    void lastHistoryPageUsesReverseQueryAndRemainderSize() {
        UUID accountId = UUID.randomUUID();
        Account account = accountWithBalance(0.0);
        account.setTransactionCount(10_000_532L);
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));
        when(transactionRepository.findLastTransactionHistoryDeferred(accountId.toString(), 7, 0L)).thenReturn(List.of());

        var page = transactionService.getHistory(accountId, PageRequest.of(400_021, 25));

        assertEquals(10_000_532L, page.getTotalElements());
        assertEquals(400_022, page.getTotalPages());
        verify(transactionRepository).findLastTransactionHistoryDeferred(accountId.toString(), 7, 0L);
        verify(transactionRepository, never()).findTransactionHistoryDeferred(any(), any(Integer.class), any(Long.class));
    }

    @Test
    void monthFilterLastPageUsesFilteredCountAndReverseQuery() {
        UUID accountId = UUID.randomUUID();
        Account account = accountWithBalance(0.0);
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));
        when(transactionRepository.countTransactionHistoryByAccountAndDate(eq(accountId.toString()), any(), any()))
                .thenReturn(52L);
        when(transactionRepository.findLastTransactionHistoryDeferredByDate(
                eq(accountId.toString()), any(), any(), eq(2), eq(0L))).thenReturn(List.of());

        var page = transactionService.getHistory(accountId, PageRequest.of(2, 25), 3, 2026);

        assertEquals(52L, page.getTotalElements());
        assertEquals(3, page.getTotalPages());
        verify(transactionRepository).findLastTransactionHistoryDeferredByDate(
                eq(accountId.toString()), any(), any(), eq(2), eq(0L));
        verify(transactionRepository, never()).findTransactionHistoryDeferredByDate(
                any(), any(), any(), any(Integer.class), any(Long.class));
    }

    @Test
    void firstPageUsesForwardDeferredQuery() {
        assertPageDirection(0, false, 10_000_532L, 0L, 25, 0L);
    }

    @Test
    void middlePageUsesForwardDeferredQueryWhenOffsetsTieOrForwardIsSmaller() {
        assertPageDirection(200_000, false, 10_000_532L, 5_000_000L, 25, 5_000_507L);
    }

    @Test
    void page400016UsesReverseDeferredQuery() {
        assertPageDirection(400_016, true, 10_000_532L, 10_000_400L, 25, 107L);
    }

    @Test
    void page400018UsesReverseDeferredQuery() {
        assertPageDirection(400_018, true, 10_000_532L, 10_000_450L, 25, 57L);
    }

    @Test
    void concurrentDepositsReceiveDistinctPerAccountSequences() throws Exception {
        UUID accountId = UUID.randomUUID();
        Account account = accountWithBalance(1_000.0);
        AtomicLong allocator = new AtomicLong();
        Set<Long> assignedSequences = new ConcurrentSkipListSet<>();
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));
        when(accountRepository.allocateNextTransactionSequence(accountId.toString()))
                .thenAnswer(invocation -> allocator.incrementAndGet());
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> {
            Transaction transaction = invocation.getArgument(0);
            assignedSequences.add(transaction.getAccountSequence());
            return transaction;
        });

        int concurrentRequests = 24;
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(8);
        try {
            List<Future<?>> calls = new java.util.ArrayList<>();
            for (int i = 0; i < concurrentRequests; i++) {
                calls.add(executor.submit(() -> {
                    start.await();
                    transactionService.deposit(accountId, 1.0);
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> call : calls) call.get();
        } finally {
            executor.shutdownNow();
        }

        assertEquals(concurrentRequests, assignedSequences.size());
        assertEquals(1L, assignedSequences.iterator().next());
        assertEquals((long) concurrentRequests, assignedSequences.stream().mapToLong(Long::longValue).max().orElseThrow());
        verify(accountRepository, org.mockito.Mockito.times(concurrentRequests))
                .allocateNextTransactionSequence(accountId.toString());
    }

    @Test
    void transactionInsertFailurePropagatesAndIsInsideRollbackBoundary() {
        UUID accountId = UUID.randomUUID();
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(accountWithBalance(100.0)));
        when(accountRepository.allocateNextTransactionSequence(accountId.toString())).thenReturn(1L);
        when(transactionRepository.save(any(Transaction.class))).thenThrow(new IllegalStateException("insert failed"));

        assertThrows(IllegalStateException.class, () -> transactionService.deposit(accountId, 5.0));
        assertTrue(java.util.Arrays.stream(transaction_service.class.getDeclaredMethods())
                .filter(method -> method.getName().equals("deposit"))
                .findFirst().orElseThrow().isAnnotationPresent(jakarta.transaction.Transactional.class));
        var order = inOrder(accountRepository, transactionRepository);
        order.verify(accountRepository).allocateNextTransactionSequence(accountId.toString());
        order.verify(transactionRepository).save(any(Transaction.class));
    }

    private void assertPageDirection(int pageNumber, boolean fromEnd, long total,
            long forwardOffset, int actualSize, long reverseOffset) {
        UUID accountId = UUID.randomUUID();
        Account account = accountWithBalance(0.0);
        account.setTransactionCount(total);
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));
        var pageRequest = PageRequest.of(pageNumber, 25);
        if (fromEnd) {
            when(transactionRepository.findLastTransactionHistoryDeferred(
                    accountId.toString(), actualSize, reverseOffset)).thenReturn(List.of());
        } else {
            when(transactionRepository.findTransactionHistoryDeferred(
                    accountId.toString(), 25, forwardOffset)).thenReturn(List.of());
        }

        var result = transactionService.getHistory(accountId, pageRequest);

        assertEquals(total, result.getTotalElements());
        if (fromEnd) {
            verify(transactionRepository).findLastTransactionHistoryDeferred(
                    accountId.toString(), actualSize, reverseOffset);
            verify(transactionRepository, never()).findTransactionHistoryDeferred(any(), any(Integer.class), any(Long.class));
        } else {
            verify(transactionRepository).findTransactionHistoryDeferred(
                    accountId.toString(), 25, forwardOffset);
            verify(transactionRepository, never()).findLastTransactionHistoryDeferred(
                    any(), any(Integer.class), any(Long.class));
        }
    }

    private Account accountWithBalance(double balance) {
        Account account = new Account();
        account.setBalanceAmount(balance);
        return account;
    }
}
