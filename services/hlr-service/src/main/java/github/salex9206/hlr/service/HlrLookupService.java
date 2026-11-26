package github.salex9206.hlr.service;

import github.salex9206.hlr.api.dto.LookupRequest;
import github.salex9206.hlr.api.dto.LookupResponse;
import github.salex9206.hlr.entity.HlrSubscriber;
import github.salex9206.hlr.mapper.HlrMapper;
import github.salex9206.hlr.repository.HlrSubscriberRepository;
import github.salex9206.hlr.simulation.HlrProfileGenerator;
import github.salex9206.hlr.simulation.HlrStateSimulator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class HlrLookupService {

    private final HlrSubscriberRepository repository;
    private final HlrProfileGenerator generator;
    private final HlrStateSimulator simulator;
    private final HlrMapper mapper;

    @Transactional
    public LookupResponse lookup(LookupRequest request) {
        String e164 = request.e164();

        HlrSubscriber subscriber = repository.findById(e164)
                .orElseGet(() -> repository.save(generator.generate(e164)));

        boolean changed = false;
        if (!request.forceRefresh()) {
            changed = simulator.applyChanges(subscriber);
        }
        subscriber.setSimulatedAt(Instant.now());
        repository.save(subscriber);

        return mapper.toLookupResponse(subscriber, changed);
    }
}