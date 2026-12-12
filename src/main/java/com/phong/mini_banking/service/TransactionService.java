package com.phong.mini_banking.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.dao.DataAccessException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import com.phong.mini_banking.entity.BankAccount;
import com.phong.mini_banking.entity.BankTransaction;
import com.phong.mini_banking.entity.User;
import com.phong.mini_banking.repository.BankAccountRepository;
import com.phong.mini_banking.repository.TransactionRepository;
import com.phong.mini_banking.repository.UserRepository;

@Service
public class TransactionService {
    private static final Logger log = LoggerFactory.getLogger(TransactionService.class);

    private final TransactionRepository transactionRepository;
    private final BankAccountRepository bankAccountRepository;
    private final TransferRateLimiter transferRateLimiter;

    @Autowired
    public TransactionService(TransactionRepository transactionRepository,
                              BankAccountRepository bankAccountRepository,
                              TransferRateLimiter transferRateLimiter) {
        this.transactionRepository = transactionRepository;
        this.bankAccountRepository = bankAccountRepository;
        this.transferRateLimiter = transferRateLimiter;
    }

    public TransactionService(TransactionRepository transactionRepository,
                              BankAccountRepository bankAccountRepository,
                              UserRepository userRepository) {
        this(transactionRepository, bankAccountRepository, new TransferRateLimiter());
    }

    @Transactional(rollbackFor = Exception.class)
    @PreAuthorize("hasRole('CUSTOMER')")
    public BankTransaction transferMoney(User sender, String receiverAccountNumber, BigDecimal amount,
                                          String description, String requestId) {
        try {
            validateAmount(amount);
        } catch (IllegalArgumentException exception) {
            log.warn("Transfer rejected stage=invalid-amount");
            throw exception;
        }
        try {
            validateRequestId(requestId);
        } catch (IllegalArgumentException exception) {
            log.warn("Transfer rejected stage=invalid-request-id");
            throw exception;
        }
        String normalizedDescription = description == null ? "" : description.strip();
        if (normalizedDescription.length() > 255) {
            throw new IllegalArgumentException("Nội dung chuyển khoản không được vượt quá 255 ký tự.");
        }

        log.info("Transfer started requestId={}", requestId);
        Long senderId = bankAccountRepository.findAccountIdByUser(sender)
                .orElseThrow(() -> {
                    log.warn("Transfer rejected requestId={} stage=sender-account-missing", requestId);
                    return new IllegalArgumentException("Không tìm thấy tài khoản gửi.");
                });
        String normalizedReceiverNumber = receiverAccountNumber == null ? "" : receiverAccountNumber.strip();
        Optional<BankTransaction> previous = transactionRepository.findByTransferRequestId(requestId);
        if (previous.isPresent()) {
            BankAccount senderAccount = bankAccountRepository.findByUser(sender)
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản gửi."));
            BankTransaction recorded = previous.get();
            BankAccount receiverAccount = recorded.getReceiverAccount();
            if (!Objects.equals(normalizedReceiverNumber, receiverAccount.getAccountNumber())
                    || !matchesTransfer(recorded, senderAccount, receiverAccount, amount, normalizedDescription)) {
                log.warn("Transfer rejected requestId={} stage=idempotency-conflict", requestId);
                throw new IllegalArgumentException("Mã yêu cầu đã được sử dụng cho giao dịch khác.");
            }
            log.info("Transfer replay accepted requestId={} transactionId={}",
                    requestId, recorded.getTransactionId());
            return recorded;
        }

        try {
            transferRateLimiter.recordAttempt(senderId);
        } catch (TransferRateLimitException exception) {
            log.warn("Transfer rejected requestId={} stage=rate-limit", requestId);
            throw exception;
        }
        Long receiverId = bankAccountRepository.findAccountIdByAccountNumber(normalizedReceiverNumber)
                .orElseThrow(() -> {
                    log.warn("Transfer rejected requestId={} stage=receiver-account-missing", requestId);
                    return new IllegalArgumentException("Không tìm thấy tài khoản người nhận.");
                });

        if (senderId.equals(receiverId)) {
            log.warn("Transfer rejected requestId={} stage=self-transfer", requestId);
            throw new IllegalArgumentException("Không thể chuyển tiền cho chính mình.");
        }

        Long firstId = Math.min(senderId, receiverId);
        Long secondId = Math.max(senderId, receiverId);
        BankAccount first = bankAccountRepository.findLockedById(firstId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản giao dịch."));
        BankAccount second = bankAccountRepository.findLockedById(secondId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản giao dịch."));
        BankAccount senderAccount = senderId.equals(firstId) ? first : second;
        BankAccount receiverAccount = receiverId.equals(firstId) ? first : second;

        previous = transactionRepository.findByTransferRequestId(requestId);
        if (previous.isPresent()) {
            if (!matchesTransfer(previous.get(), senderAccount, receiverAccount, amount, normalizedDescription)) {
                log.warn("Transfer rejected requestId={} stage=idempotency-conflict", requestId);
                throw new IllegalArgumentException("Mã yêu cầu đã được sử dụng cho giao dịch khác.");
            }
            log.info("Transfer replay accepted requestId={} transactionId={}",
                    requestId, previous.get().getTransactionId());
            return previous.get();
        }

        log.info("Transfer accounts locked requestId={}", requestId);
        if (!BankAccountRules.ACTIVE.equals(senderAccount.getStatus())
                || !BankAccountRules.ACTIVE.equals(receiverAccount.getStatus())) {
            log.warn("Transfer rejected requestId={} stage=inactive-account", requestId);
            BankAccountRules.requireActive(senderAccount);
            BankAccountRules.requireActive(receiverAccount);
        }
        try {
            BankAccountRules.requireBalanceWithinLimit(receiverAccount.getBalance().add(amount));
        } catch (IllegalArgumentException exception) {
            log.warn("Transfer rejected requestId={} stage=balance-limit", requestId);
            throw exception;
        }
        if (senderAccount.getBalance().compareTo(amount) < 0) {
            log.warn("Transfer rejected requestId={} stage=insufficient-funds", requestId);
            throw new IllegalArgumentException("Số dư tài khoản không đủ để thực hiện giao dịch.");
        }

        senderAccount.setBalance(senderAccount.getBalance().subtract(amount));
        receiverAccount.setBalance(receiverAccount.getBalance().add(amount));
        try {
            bankAccountRepository.saveAndFlush(senderAccount);
            bankAccountRepository.saveAndFlush(receiverAccount);
            log.info("Transfer balances updated requestId={}", requestId);

            BankTransaction transfer = new BankTransaction();
            transfer.setAmount(amount);
            transfer.setSenderAccount(senderAccount);
            transfer.setReceiverAccount(receiverAccount);
            transfer.setCreatedAt(LocalDateTime.now());
            transfer.setDescription(normalizedDescription);
            transfer.setTransferRequestId(requestId);
            BankTransaction saved = transactionRepository.saveAndFlush(transfer);
            log.info("Transfer transaction staged requestId={} transactionId={}",
                    requestId, saved.getTransactionId());
            logCompletionAfterCommit(requestId, saved.getTransactionId());
            return saved;
        } catch (DataAccessException exception) {
            log.error("Transfer persistence failed requestId={} cause={}",
                    requestId, exception.getClass().getSimpleName());
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('CUSTOMER')")
    public boolean resolveDuplicateTransfer(User sender, String receiverAccountNumber,
                                            BigDecimal amount, String description, String requestId) {
        Optional<BankTransaction> previous = transactionRepository.findByTransferRequestId(requestId);
        if (previous.isEmpty()) {
            return false;
        }
        BankAccount senderAccount = bankAccountRepository.findByUser(sender)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản gửi."));
        BankAccount receiverAccount = previous.get().getReceiverAccount();
        String normalizedDescription = description == null ? "" : description.strip();
        if (!Objects.equals(receiverAccountNumber == null ? null : receiverAccountNumber.strip(),
                        receiverAccount.getAccountNumber())
                || !matchesTransfer(previous.get(), senderAccount, receiverAccount, amount, normalizedDescription)) {
            throw new IllegalArgumentException("Mã yêu cầu đã được sử dụng cho giao dịch khác.");
        }
        return true;
    }

    private boolean matchesTransfer(BankTransaction previous, BankAccount sender, BankAccount receiver,
                                    BigDecimal amount, String description) {
        return amount != null
                && previous.getSenderAccount() != null
                && Objects.equals(previous.getSenderAccount().getAccountId(), sender.getAccountId())
                && Objects.equals(previous.getReceiverAccount().getAccountId(), receiver.getAccountId())
                && previous.getAmount().compareTo(amount) == 0
                && Objects.equals(previous.getDescription() == null ? "" : previous.getDescription(), description);
    }

    private void logCompletionAfterCommit(String requestId, Long transactionId) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            log.info("Transfer completed requestId={} transactionId={}", requestId, transactionId);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                log.info("Transfer completed requestId={} transactionId={}", requestId, transactionId);
            }
        });
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0
                || amount.stripTrailingZeros().scale() > 0
                || amount.compareTo(BankAccountRules.MAX_BALANCE) > 0) {
            throw new IllegalArgumentException("Số tiền chuyển phải là số nguyên VNĐ lớn hơn 0 và trong hạn mức.");
        }
    }

    private void validateRequestId(String requestId) {
        try {
            if (requestId == null || !UUID.fromString(requestId).toString().equals(requestId.toLowerCase())) {
                throw new IllegalArgumentException();
            }
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Mã yêu cầu chuyển tiền không hợp lệ. Vui lòng tải lại trang.");
        }
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('CUSTOMER')")
    public BankTransaction getTransactionById(Long id, Long accountId) {
        return transactionRepository.findByIdAndAccountId(id, accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy giao dịch"));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('CUSTOMER')")
    public Page<BankTransaction> getTransactionHistory(Long accountId, Pageable pageable) {
        return transactionRepository.findBySenderAccount_AccountIdOrReceiverAccount_AccountIdOrderByCreatedAtDesc(
                accountId, accountId, pageable);
    }
}
