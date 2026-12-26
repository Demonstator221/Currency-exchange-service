package ru.skillbox.currency.exchange.client;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import ru.skillbox.currency.exchange.cbr.ValCurs;

import javax.xml.bind.JAXBContext;
import javax.xml.bind.JAXBException;
import javax.xml.bind.Unmarshaller;
import java.io.ByteArrayInputStream;

@Component
@RequiredArgsConstructor
public class CbrCurrencyClient {

    private final RestTemplate restTemplate;

    @Value("${cbr.currency.url}")
    private String cbrUrl;

    public ValCurs fetchDailyCurrencies() {
        byte[] xml = restTemplate.getForObject(cbrUrl, byte[].class);
        if (xml == null) {
            throw new IllegalStateException("CBR currency XML response is empty");
        }
        try {
            Unmarshaller unmarshaller =
                    JAXBContext.newInstance(ValCurs.class).createUnmarshaller();
            return (ValCurs) unmarshaller.unmarshal(new ByteArrayInputStream(xml));
        } catch (JAXBException e) {
            throw new IllegalStateException("Failed to parse CBR currency XML", e);
        }
    }
}