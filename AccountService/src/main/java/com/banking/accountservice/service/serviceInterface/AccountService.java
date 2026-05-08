package com.banking.accountservice.service.serviceInterface;

import com.banking.accountservice.dto.request.BalanceUpdateRequest;
import com.banking.accountservice.dto.request.CreateAccountRequest;
import com.banking.accountservice.dto.request.UpdateAccountStatusRequest;
import com.banking.accountservice.dto.response.AccountResponse;
import com.banking.accountservice.dto.response.AccountSummaryResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.UUID;

public interface AccountService {
    AccountResponse createAccount(UUID userId, CreateAccountRequest request);

    List<AccountResponse> getMyAccounts(UUID userId);

    AccountResponse getAccount(String accountNumber, UUID requestingUserId, String requestingRole);

    Page<AccountSummaryResponse> getAllAccounts(Pageable pageable);

    AccountResponse updateStatus(String accountNumber, UpdateAccountStatusRequest request);

    void closeAccount(String accountNumber);

    AccountResponse updateBalance(String accountNumber, BalanceUpdateRequest request);

    List<AccountResponse> getAccountsByUserId(UUID userId);
}
