package ru.skillbox.currency.exchange.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.skillbox.currency.exchange.cbr.Valute;
import ru.skillbox.currency.exchange.client.CbrCurrencyClient;
import ru.skillbox.currency.exchange.dto.CurrencyDto;
import ru.skillbox.currency.exchange.dto.CurrencyListItemDto;
import ru.skillbox.currency.exchange.dto.CurrencyListResponse;
import ru.skillbox.currency.exchange.entity.Currency;
import ru.skillbox.currency.exchange.mapper.CurrencyMapper;
import ru.skillbox.currency.exchange.repository.CurrencyRepository;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CurrencyService {

    private final CurrencyMapper mapper;
    private final CurrencyRepository repository;
    private final CbrCurrencyClient cbrClient;

    public CurrencyDto getById(Long id) {
        log.info("CurrencyService method getById executed");
        Currency currency = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Currency not found with id: " + id));
        return mapper.convertToDto(currency);
    }

    public CurrencyListResponse getAll() {
        log.info("CurrencyService method getAll executed");
        List<CurrencyListItemDto> currencies = repository.findAll().stream()
                .map(currency -> new CurrencyListItemDto(currency.getName(), currency.getValue()))
                .toList();
        return new CurrencyListResponse(currencies);
    }

    public Double convertValue(Long value, Long numCode) {
        log.info("CurrencyService method convertValue executed");
        Currency currency = repository.findByIsoNumCode(numCode);
        return value * currency.getValue();
    }

    public CurrencyDto create(CurrencyDto dto) {
        log.info("CurrencyService method create executed");
        return mapper.convertToDto(repository.save(mapper.convertToEntity(dto)));
    }

    @Transactional
    @Scheduled(fixedRate = 3_600_000L)
    public void updateCurrenciesFromCbr() {
        log.info("CBR currency update started");
        try {
            List<Currency> currencies = cbrClient.fetchDailyCurrencies()
                    .getValutes()
                    .stream()
                    .map(this::toCurrency)
                    .toList();
            currencies.forEach(this::saveOrUpdate);
            log.info("CBR currency update finished, processed {} currencies", currencies.size());
        } catch (Exception e) {
            log.error("CBR currency update failed", e);
        }
    }

    private Currency toCurrency(Valute valute) {
        Currency currency = new Currency();
        currency.setName(valute.getName());
        currency.setNominal(Long.parseLong(valute.getNominal()));
        currency.setValue(Double.parseDouble(valute.getValue().replace(',', '.')));
        currency.setIsoNumCode(Long.parseLong(valute.getNumCode()));
        currency.setIsoCharCode(valute.getCharCode());
        return currency;
    }

    private void saveOrUpdate(Currency currency) {
        repository.findByIsoCharCode(currency.getIsoCharCode())
                .ifPresentOrElse(existing -> {
                    existing.setName(currency.getName());
                    existing.setNominal(currency.getNominal());
                    existing.setValue(currency.getValue());
                    existing.setIsoNumCode(currency.getIsoNumCode());
                    repository.save(existing);
                }, () -> repository.save(currency));
    }
}