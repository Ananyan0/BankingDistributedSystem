package com.banking.exchangeservice.mapper;

import com.banking.exchangeservice.dto.ExchangeResponse;
import com.banking.exchangeservice.entity.Exchange;
import org.mapstruct.Mapper;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.util.List;

@Mapper(
        componentModel = "spring",
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface ExchangeMapper {

    ExchangeResponse toExchangeResponse(Exchange exchange);

    List<ExchangeResponse> toExchangeResponseList(List<Exchange> exchanges);
}
