package com.phong.mini_banking.service;

import com.phong.mini_banking.entity.*;
import com.phong.mini_banking.repository.TransactionRepository;
import com.phong.mini_banking.repository.BankAccountRepository;
import com.phong.mini_banking.repository.UserRepository;

import org.springframework.transaction.annotation.Transactional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final BankAccountRepository bankAcccountRepository;
    private final UserRepository userRepository;

    // Constructor
    public TransactionService(
            TransactionRepository transactionRepository,
            BankAccountRepository bankAcccountRepository,
            UserRepository userRepository) {

        this.transactionRepository = transactionRepository;
        this.bankAcccountRepository = bankAcccountRepository;
        this.userRepository = userRepository;
    }
// chức năng chuyển tiền 
@Transactional(rollbackFor = Exception.class)
public transaction transferMoney(User sender, String receiverAccountNumber, BigDecimal amount,
                                 String description, String requestId) {
    if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0
            || amount.stripTrailingZeros().scale() > 0
            || amount.compareTo(new BigDecimal("9999999999999.99")) > 0) {
        throw new IllegalArgumentException("Số tiền chuyển phải lớn hơn 0");
    }
    validateRequestId(requestId);
    String normalizedDescription = description == null ? "" : description.strip();
    if (normalizedDescription.length() > 255) {
        throw new IllegalArgumentException("Nội dung chuyển khoản không được vượt quá 255 ký tự.");
    }

    Long senderId = bankAcccountRepository.findAccountIdByUser(sender)
        .orElseThrow(() ->
            new IllegalArgumentException("Không tìm thấy tài khoản A")
        );

    Long receiverId = bankAcccountRepository
        .findAccountIdByAccountNumber(receiverAccountNumber == null ? "" : receiverAccountNumber.strip())
        .orElseThrow(() ->
            new IllegalArgumentException("Không tìm thấy tài khoản B")
        );
 
        if (senderId.equals(receiverId)) {
            throw new IllegalArgumentException("Không thể chuyển tiền cho chính mình");
        }
    Long firstId = Math.min(senderId, receiverId);
    Long secondId = Math.max(senderId, receiverId);
    BankAccount first = bankAcccountRepository.findLockedById(firstId).orElseThrow();
    BankAccount second = bankAcccountRepository.findLockedById(secondId).orElseThrow();
    BankAccount senderAccount = senderId.equals(firstId) ? first : second;
    BankAccount receiverAccount = receiverId.equals(firstId) ? first : second;

    Optional<transaction> previous = transactionRepository.findByTransferRequestId(requestId);
    if (previous.isPresent()) {
        if (!matchesTransfer(previous.get(), senderAccount, receiverAccount, amount, normalizedDescription)) {
            throw new IllegalArgumentException("Mã yêu cầu đã được sử dụng cho giao dịch khác.");
        }
        return previous.get();
    }

    if (!"ACTIVE".equals(senderAccount.getStatus()) || !"ACTIVE".equals(receiverAccount.getStatus())) {
        throw new IllegalArgumentException("Tài khoản gửi hoặc nhận đang bị khóa, không thể giao dịch.");
    }
    if (receiverAccount.getBalance().add(amount).compareTo(new BigDecimal("9999999999999.99")) > 0) {
        throw new IllegalArgumentException("Số dư tài khoản nhận vượt hạn mức.");
    }
    if (senderAccount.getBalance().compareTo(amount) < 0) {
        throw new IllegalArgumentException("Số dư tài khoản không đủ để thực hiện giao dịch");
    }

    senderAccount.setBalance(senderAccount.getBalance().subtract(amount));
    receiverAccount.setBalance(receiverAccount.getBalance().add(amount));

    bankAcccountRepository.saveAndFlush(senderAccount);
    bankAcccountRepository.saveAndFlush(receiverAccount);

    transaction transaction = new transaction();
    transaction.setAmount(amount);
    transaction.setSenderAccount(senderAccount);
    transaction.setReceiverAccount(receiverAccount);
    transaction.setCreatedAt(LocalDateTime.now());
    transaction.setDescription(normalizedDescription);
    transaction.setTransferRequestId(requestId);
    return transactionRepository.save(transaction);

}

@Transactional(readOnly = true)
public boolean resolveDuplicateTransfer(User sender, String receiverAccountNumber,
                                        BigDecimal amount, String description, String requestId) {
    Optional<transaction> previous = transactionRepository.findByTransferRequestId(requestId);
    if (previous.isEmpty()) {
        return false;
    }
    BankAccount senderAccount = bankAcccountRepository.findByUser(sender)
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

private boolean matchesTransfer(transaction previous, BankAccount sender, BankAccount receiver,
                                BigDecimal amount, String description) {
    return previous.getSenderAccount() != null
            && Objects.equals(previous.getSenderAccount().getAccountId(), sender.getAccountId())
            && Objects.equals(previous.getReceiverAccount().getAccountId(), receiver.getAccountId())
            && previous.getAmount().compareTo(amount) == 0
            && Objects.equals(previous.getDescription() == null ? "" : previous.getDescription(), description);
}

private void validateRequestId(String requestId) {
    try {
        if (requestId == null || !UUID.fromString(requestId).toString().equals(requestId.toLowerCase())) {
            throw new IllegalArgumentException("Mã yêu cầu chuyển tiền không hợp lệ. Vui lòng tải lại trang.");
        }
    } catch (IllegalArgumentException exception) {
        throw new IllegalArgumentException("Mã yêu cầu chuyển tiền không hợp lệ. Vui lòng tải lại trang.");
    }
}

public transaction getTransactionById(Long id, Long accountId) {
    return transactionRepository.findByIdAndAccountId(id, accountId)
            .orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy giao dịch")
            );
}
// Lấy danh sách giao dịch của người dùng  
public Page<transaction> getTransactionHistory(Long accountId, Pageable pageable) {
    return transactionRepository
            .findBySenderAccount_AccountIdOrReceiverAccount_AccountIdOrderByCreatedAtDesc(
                    accountId,
                    accountId,
                    pageable);
}

}
