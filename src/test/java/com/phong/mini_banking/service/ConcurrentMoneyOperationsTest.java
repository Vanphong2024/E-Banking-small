package com.phong.mini_banking.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import com.phong.mini_banking.entity.BankAccount;
import com.phong.mini_banking.entity.Role;
import com.phong.mini_banking.entity.User;
import com.phong.mini_banking.entity.BankTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import com.phong.mini_banking.repository.BankAccountRepository;
import com.phong.mini_banking.repository.TransactionRepository;
import com.phong.mini_banking.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:money-operations;MODE=MySQL;DB_CLOSE_DELAY=-1;NON_KEYWORDS=USER",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false"
})
class ConcurrentMoneyOperationsTest {
    private static final String STAFF_EMAIL = "staff@example.com";
    private static final int TIMEOUT_SECONDS = 30;
    private static final AtomicLong ACCOUNT_SEQUENCE = new AtomicLong(1_000_000_000L);

    @Autowired private TransactionService transfers;
    @Autowired private StaffAccountService staffAccounts;
    @Autowired private BankAccountService bankAccountService;
    @Autowired private UserRepository users;
    @Autowired private BankAccountRepository accounts;
    @Autowired private TransactionRepository transactions;
    @Autowired private JdbcTemplate jdbc;

    @BeforeEach
    void clearDatabase() {
        jdbc.update("delete from account_status_changes");
        jdbc.update("delete from transactions");
        jdbc.update("delete from bank_accounts");
        jdbc.update("delete from user");
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void concurrentTransfersPreserveFundsAndApplyEachRequestOnce() throws Exception {
        User sender = createCustomer("sender", "100.00");
        BankAccount senderAccount = accounts.findByUser(sender).orElseThrow();
        BankAccount receiver = createAccount("receiver", "0.00");

        ExecutorService executor = Executors.newFixedThreadPool(20);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Callable<Boolean>> requests = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                String requestId = UUID.randomUUID().toString();
                requests.add(() -> {
                    start.await();
                    try {
                        transfers.transferMoney(sender, receiver.getAccountNumber(),
                                new BigDecimal("10.00"), "parallel transfer", requestId);
                        return true;
                    } catch (IllegalArgumentException insufficientFunds) {
                        return false;
                    }
                });
            }
            List<Future<Boolean>> results = submitTogether(executor, start, requests);
            long successfulTransfers = 0;
            for (Future<Boolean> result : results) {
                if (result.get(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                    successfulTransfers++;
                }
            }

            assertEquals(5, successfulTransfers);
            assertEquals(new BigDecimal("50.00"), accounts.findById(senderAccount.getAccountId())
                    .orElseThrow().getBalance());
            assertEquals(new BigDecimal("50.00"), accounts.findById(receiver.getAccountId())
                    .orElseThrow().getBalance());
            assertEquals(5, transactions.count());
            Page<BankTransaction> firstHistoryPage =
                    transactions.findBySenderAccount_AccountIdOrReceiverAccount_AccountIdOrderByCreatedAtDesc(
                            senderAccount.getAccountId(), senderAccount.getAccountId(), PageRequest.of(0, 5));
            assertEquals(5, firstHistoryPage.getContent().size());
            assertEquals(5, firstHistoryPage.getTotalElements());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void concurrentTransferRetriesWithSameKeyCreateOneTransaction() throws Exception {
        User sender = createCustomer("retry-sender", "100.00");
        BankAccount receiver = createAccount("retry-receiver", "0.00");
        String requestId = UUID.randomUUID().toString();

        List<BankTransaction> duplicateResults = runConcurrently(2,
                () -> transfers.transferMoney(sender, receiver.getAccountNumber(),
                        new BigDecimal("25.00"), "same request", requestId));

        assertEquals(new BigDecimal("75.00"),
                accounts.findByUser(sender).orElseThrow().getBalance());
        assertEquals(new BigDecimal("25.00"),
                accounts.findById(receiver.getAccountId()).orElseThrow().getBalance());
        assertEquals(1, transactions.count());
        assertEquals(duplicateResults.get(0).getTransactionId(), duplicateResults.get(1).getTransactionId());
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> transfers.transferMoney(sender, receiver.getAccountNumber(),
                        new BigDecimal("30.00"), "same request", requestId));
        assertEquals(1, transactions.count());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_STAFF", "STAFF_CUSTOMER_ACCOUNT"})
    void concurrentDepositsPreserveBalanceAndDeduplicateRequestIds() throws Exception {
        BankAccount account = createAccount("deposit-customer", "0.00");
        ExecutorService executor = Executors.newFixedThreadPool(20);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Callable<Boolean>> requests = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                String requestId = UUID.randomUUID().toString();
                requests.add(() -> {
                    start.await();
                    staffAccounts.deposit(account.getAccountId(), new BigDecimal("100.00"),
                            requestId, STAFF_EMAIL);
                    return true;
                });
            }
            for (Future<Boolean> result : submitTogether(executor, start, requests)) {
                assertEquals(true, result.get(TIMEOUT_SECONDS, TimeUnit.SECONDS));
            }
        } finally {
            executor.shutdownNow();
        }

        String duplicateRequestId = UUID.randomUUID().toString();
        runConcurrently(2, () -> {
            staffAccounts.deposit(account.getAccountId(),
                    new BigDecimal("50.00"), duplicateRequestId, STAFF_EMAIL);
            return null;
        });

        assertEquals(new BigDecimal("2050.00"),
                accounts.findById(account.getAccountId()).orElseThrow().getBalance());
        assertEquals(21, transactions.count());
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> staffAccounts.deposit(account.getAccountId(), new BigDecimal("60.00"),
                        duplicateRequestId, STAFF_EMAIL));
        assertEquals(new BigDecimal("2050.00"),
                accounts.findById(account.getAccountId()).orElseThrow().getBalance());
        assertEquals(21, transactions.count());
    }

    @Test
    void customerListingSearchAndStatusFiltersArePagedInTheRepository() {
        createCustomer("alice", "0.00");
        for (int i = 0; i < 10; i++) {
            createCustomer("customer" + i, "0.00");
        }
        User pending = new User();
        pending.setUsername("pending");
        pending.setPassword("encoded-password");
        pending.setFullName("Pending Customer");
        pending.setEmail("pending@example.com");
        pending.setRole(Role.CUSTOMER);
        users.saveAndFlush(pending);

        Page<User> activePage = users.findCustomers(
                Role.CUSTOMER, "", "ACTIVE", PageRequest.of(0, 5));
        Page<User> searchPage = users.findCustomers(
                Role.CUSTOMER, "alice@example.com", "ACTIVE", PageRequest.of(0, 10));
        Page<User> pendingPage = users.findCustomers(
                Role.CUSTOMER, "", "PENDING", PageRequest.of(0, 10));

        assertEquals(5, activePage.getContent().size());
        assertEquals(11, activePage.getTotalElements());
        assertEquals(1, searchPage.getTotalElements());
        assertEquals("alice", searchPage.getContent().get(0).getUsername());
        assertEquals(1, pendingPage.getTotalElements());
        assertEquals("pending", pendingPage.getContent().get(0).getUsername());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_STAFF", "STAFF_CUSTOMER_ACCOUNT"})
    void concurrentAccountOpeningCreatesOnlyOneAccountForTheCustomer() throws Exception {
        User customer = new User();
        customer.setUsername("account-opening");
        customer.setPassword("encoded-password");
        customer.setFullName("Account Opening");
        customer.setEmail("account-opening@example.com");
        customer.setRole(Role.CUSTOMER);
        User saved = users.saveAndFlush(customer);

        List<BankAccount> results = runConcurrently(8,
                () -> bankAccountService.openAccountForUserId(saved.getUserId()));

        assertEquals(1, accounts.count());
        assertEquals(1, results.stream().map(BankAccount::getAccountId).distinct().count());
    }

    private User createCustomer(String username, String initialBalance) {
        User customer = new User();
        customer.setUsername(username);
        customer.setPassword("encoded-password");
        customer.setFullName(username);
        customer.setEmail(username + "@example.com");
        customer.setRole(Role.CUSTOMER);
        User saved = users.saveAndFlush(customer);
        BankAccount account = new BankAccount();
        account.setUser(saved);
        account.setAccountNumber(accountNumber());
        account.setBalance(new BigDecimal(initialBalance));
        account.setStatus("ACTIVE");
        accounts.saveAndFlush(account);
        return saved;
    }

    private BankAccount createAccount(String username, String initialBalance) {
        User user = createCustomer(username, initialBalance);
        return accounts.findByUser(user).orElseThrow();
    }

    private String accountNumber() {
        return String.valueOf(ACCOUNT_SEQUENCE.incrementAndGet());
    }

    private <T> List<T> runConcurrently(int count, CheckedOperation<T> operation) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(count);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Callable<T>> requests = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                requests.add(() -> {
                    start.await();
                    return operation.run();
                });
            }
            List<T> results = new ArrayList<>();
            for (Future<T> result : submitTogether(executor, start, requests)) {
                results.add(result.get(TIMEOUT_SECONDS, TimeUnit.SECONDS));
            }
            return results;
        } finally {
            executor.shutdownNow();
        }
    }

    private <T> List<Future<T>> submitTogether(ExecutorService executor, CountDownLatch start,
                                               List<Callable<T>> requests) throws Exception {
        List<Future<T>> results = new ArrayList<>();
        SecurityContext callerContext = SecurityContextHolder.createEmptyContext();
        callerContext.setAuthentication(SecurityContextHolder.getContext().getAuthentication());
        for (Callable<T> request : requests) {
            results.add(executor.submit(() -> {
                SecurityContext previousContext = SecurityContextHolder.getContext();
                SecurityContextHolder.setContext(callerContext);
                try {
                    return request.call();
                } finally {
                    SecurityContextHolder.setContext(previousContext);
                }
            }));
        }
        start.countDown();
        return results;
    }

    @FunctionalInterface
    private interface CheckedOperation<T> {
        T run() throws Exception;
    }
}
