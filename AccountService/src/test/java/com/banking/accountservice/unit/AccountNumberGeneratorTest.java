package com.banking.accountservice.unit;

import com.banking.accountservice.repository.AccountRepository;
import com.banking.accountservice.service.AccountNumberGeneratorImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountNumberGeneratorTest {

    @Mock
    AccountRepository accountRepository;

    AccountNumberGeneratorImpl generator;

    @BeforeEach
    void setUp() {
        generator = new AccountNumberGeneratorImpl(accountRepository);
    }

    @Test
    void generate_producesCorrectFormat() {
        when(accountRepository.existsByAccountNumber(anyString())).thenReturn(false);

        String result = generator.generate("USD");

        assertThat(result).startsWith("BNK");
        assertThat(result).hasSize(16);
        assertThat(result.substring(3, 6)).isEqualTo("USD");
        assertThat(result.substring(6)).matches("\\d{10}");
    }

    @Test
    void generate_retriesOnCollision_succeedsOnSecondAttempt() {
        when(accountRepository.existsByAccountNumber(anyString()))
                .thenReturn(true)
                .thenReturn(false);

        String result = generator.generate("EUR");

        assertThat(result).startsWith("BNKEUR");
        assertThat(result).hasSize(16);
        verify(accountRepository, times(2)).existsByAccountNumber(anyString());
    }

    @Test
    void generate_allAttemptsCollide_throwsIllegalStateException() {
        when(accountRepository.existsByAccountNumber(anyString())).thenReturn(true);

        assertThrows(IllegalStateException.class, () -> generator.generate("GBP"));
        verify(accountRepository, times(3)).existsByAccountNumber(anyString());
    }
}
