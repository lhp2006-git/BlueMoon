package com.bluemoon.payment.provider;

import com.bluemoon.common.exception.BadRequestException;
import com.bluemoon.payment.entity.PaymentProvider;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class PaymentProviderRegistry {

    private final Map<PaymentProvider, PaymentProviderAdapter> adapters = new EnumMap<>(PaymentProvider.class);

    public PaymentProviderRegistry(List<PaymentProviderAdapter> adapterList) {
        for (PaymentProviderAdapter adapter : adapterList) {
            adapters.put(adapter.getProvider(), adapter);
        }
    }

    public PaymentProviderAdapter getAdapter(PaymentProvider provider) {
        PaymentProviderAdapter adapter = adapters.get(provider);
        if (adapter == null) {
            throw new BadRequestException("Unsupported payment provider: " + provider);
        }
        return adapter;
    }
}
