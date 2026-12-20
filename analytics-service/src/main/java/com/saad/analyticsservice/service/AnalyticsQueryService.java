package com.saad.analyticsservice.service;

import com.saad.analyticsservice.config.AnalyticsTopology;
import com.saad.analyticsservice.dto.AccountStatsView;
import com.saad.analyticsservice.dto.WindowStatsView;
import com.saad.analyticsservice.model.AccountStats;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.streams.KafkaStreams;
import org.apache.kafka.streams.KeyValue;
import org.apache.kafka.streams.StoreQueryParameters;
import org.apache.kafka.streams.errors.InvalidStateStoreException;
import org.apache.kafka.streams.kstream.Windowed;
import org.apache.kafka.streams.state.KeyValueIterator;
import org.apache.kafka.streams.state.QueryableStoreTypes;
import org.apache.kafka.streams.state.ReadOnlyKeyValueStore;
import org.apache.kafka.streams.state.ReadOnlyWindowStore;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.config.StreamsBuilderFactoryBean;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AnalyticsQueryService {

    private final StreamsBuilderFactoryBean streamsBuilderFactoryBean;

    private KafkaStreams runningStreams() {
        KafkaStreams streams;
        try {
            streams = streamsBuilderFactoryBean.getKafkaStreams();
        } catch (IllegalStateException e) {
            streams = null;
        }
        if (streams == null || streams.state() != KafkaStreams.State.RUNNING) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Kafka Streams is not RUNNING yet");
        }
        return streams;
    }

    public List<AccountStatsView> accounts() {
        KafkaStreams streams = runningStreams();
        try {
            ReadOnlyKeyValueStore<String, AccountStats> store = streams.store(
                    StoreQueryParameters.fromNameAndType(AnalyticsTopology.ACCOUNTS_STORE,
                            QueryableStoreTypes.<String, AccountStats>keyValueStore()));
            List<AccountStatsView> result = new ArrayList<>();
            try (KeyValueIterator<String, AccountStats> iterator = store.all()) {
                while (iterator.hasNext()) {
                    KeyValue<String, AccountStats> entry = iterator.next();
                    result.add(AccountStatsView.from(entry.key, entry.value));
                }
            }
            result.sort(Comparator.comparing(AccountStatsView::accountId));
            return result;
        } catch (InvalidStateStoreException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Kafka Streams state store is not ready yet");
        }
    }

    public AccountStatsView account(String accountId) {
        KafkaStreams streams = runningStreams();
        try {
            ReadOnlyKeyValueStore<String, AccountStats> store = streams.store(
                    StoreQueryParameters.fromNameAndType(AnalyticsTopology.ACCOUNTS_STORE,
                            QueryableStoreTypes.<String, AccountStats>keyValueStore()));
            AccountStats stats = store.get(accountId);
            if (stats == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown account: " + accountId);
            }
            return AccountStatsView.from(accountId, stats);
        } catch (InvalidStateStoreException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Kafka Streams state store is not ready yet");
        }
    }

    public List<WindowStatsView> windows(int minutes) {
        if (minutes < 1 || minutes > 1440) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "minutes must be between 1 and 1440");
        }
        KafkaStreams streams = runningStreams();
        Instant to = Instant.now();
        Instant from = to.minus(Duration.ofMinutes(minutes));
        try {
            ReadOnlyWindowStore<String, AccountStats> store = streams.store(
                    StoreQueryParameters.fromNameAndType(AnalyticsTopology.WINDOWS_STORE,
                            QueryableStoreTypes.<String, AccountStats>windowStore()));
            List<WindowStatsView> result = new ArrayList<>();
            try (KeyValueIterator<Windowed<String>, AccountStats> iterator = store.fetchAll(from, to)) {
                while (iterator.hasNext()) {
                    KeyValue<Windowed<String>, AccountStats> entry = iterator.next();
                    result.add(WindowStatsView.from(entry.key, entry.value));
                }
            }
            result.sort(Comparator.comparing(WindowStatsView::windowStart).reversed()
                    .thenComparing(WindowStatsView::accountId));
            return result;
        } catch (InvalidStateStoreException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Kafka Streams state store is not ready yet");
        }
    }
}
