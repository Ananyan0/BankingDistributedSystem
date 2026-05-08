package com.banking.accountservice.unit;

import com.banking.accountservice.dto.request.BalanceUpdateRequest;
import com.banking.accountservice.entity.Account;
import com.banking.accountservice.enums.AccountStatus;
import com.banking.accountservice.enums.BalanceOperation;
import com.banking.accountservice.exception.InsufficientFundsException;
import com.banking.accountservice.exception.InvalidAccountOperationException;
import com.banking.accountservice.mapper.AccountMapper;
import com.banking.accountservice.repository.AccountRepository;
import com.banking.accountservice.service.serviceInterface.AccountNumberGenerator;
import com.banking.accountservice.service.AccountServiceImpl;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock AccountRepository accountRepository;
    @Mock AccountMapper accountMapper;
    @Mock AccountNumberGenerator accountNumberGenerator;
    @Mock MeterRegistry meterRegistry;
    @Mock Counter counter;

    AccountServiceImpl accountService;

    @BeforeEach
    void setUp() {
        lenient().when(meterRegistry.counter(anyString())).thenReturn(counter);
        lenient().when(meterRegistry.counter(anyString(), (String[]) any())).thenReturn(counter);

        accountService = new AccountServiceImpl(
                accountRepository, accountMapper, accountNumberGenerator, meterRegistry);
        ReflectionTestUtils.setField(accountService, "maxPerType", 3);
        accountService.initMetrics();
    }

    @Test
    void closeAccount_withNonZeroBalance_throwsInvalidAccountOperationException() {
        Account account = Account.builder()
                .accountNumber("BNKUSD1234567890")
                .status(AccountStatus.ACTIVE)
                .balance(new BigDecimal("100.0000"))
                .build();
        when(accountRepository.findByAccountNumber("BNKUSD1234567890"))
                .thenReturn(Optional.of(account));

        assertThrows(InvalidAccountOperationException.class,
                () -> accountService.closeAccount("BNKUSD1234567890"));
    }

    @Test
    void updateBalance_debit_wouldGoNegative_throwsInsufficientFundsException() {
        Account account = Account.builder()
                .accountNumber("BNKUSD1234567890")
                .status(AccountStatus.ACTIVE)
                .balance(new BigDecimal("50.0000"))
                .build();
        when(accountRepository.findByAccountNumberWithLock("BNKUSD1234567890"))
                .thenReturn(Optional.of(account));

        BalanceUpdateRequest request = new BalanceUpdateRequest(
                new BigDecimal("100.00"), BalanceOperation.DEBIT, "test-reference");

        assertThrows(InsufficientFundsException.class,
                () -> accountService.updateBalance("BNKUSD1234567890", request));
    }
}
