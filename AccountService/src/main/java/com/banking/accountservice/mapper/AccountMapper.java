package com.banking.accountservice.mapper;

import com.banking.accountservice.dto.response.AccountResponse;
import com.banking.accountservice.dto.response.AccountSummaryResponse;
import com.banking.accountservice.entity.Account;
import org.mapstruct.Mapper;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.util.List;

@Mapper(
        componentModel = "spring",
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface AccountMapper {

    AccountResponse toAccountResponse(Account account);

    AccountSummaryResponse toAccountSummaryResponse(Account account);

    List<AccountResponse> toAccountResponseList(List<Account> accounts);

    List<AccountSummaryResponse> toAccountSummaryResponseList(List<Account> accounts);
}
