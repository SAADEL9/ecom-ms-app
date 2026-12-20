package com.saad.analyticsservice.config;

import com.saad.analyticsservice.model.AccountStats;
import com.saad.analyticsservice.model.OperationEvent;
import org.apache.kafka.common.serialization.Serde;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.common.utils.Bytes;
import org.apache.kafka.streams.KeyValue;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.Topology;
import org.apache.kafka.streams.kstream.*;
import org.apache.kafka.streams.state.KeyValueStore;
import org.apache.kafka.streams.state.WindowStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.support.serializer.JsonSerializer;

import java.time.Duration;

@Configuration
public class AnalyticsTopology {

    public static final String ACCOUNTS_STORE = "account-totals-store";
    public static final String WINDOWS_STORE = "account-window-store";

    @Bean
    public KStream<String, OperationEvent> bankOperations(StreamsBuilder builder,
                                                          @Value("${analytics.window-minutes:1}") long windowMinutes) {
        Serde<OperationEvent> eventSerde = Serdes.serdeFrom(
                new JsonSerializer<>(), new JsonDeserializer<>(OperationEvent.class, false));
        Serde<AccountStats> statsSerde = Serdes.serdeFrom(
                new JsonSerializer<>(), new JsonDeserializer<>(AccountStats.class, false));

        KStream<String, OperationEvent> stream = builder.stream(KafkaConfig.TOPIC,
                Consumed.with(Serdes.String(), eventSerde)
                        .withOffsetResetPolicy(Topology.AutoOffsetReset.EARLIEST));

        stream.groupByKey(Grouped.with(Serdes.String(), eventSerde))
                .aggregate(AccountStats::empty, (key, event, aggregate) -> aggregate.add(event),
                        Materialized.<String, AccountStats, KeyValueStore<Bytes, byte[]>>as(ACCOUNTS_STORE)
                                .withKeySerde(Serdes.String())
                                .withValueSerde(statsSerde));

        stream.groupByKey(Grouped.with(Serdes.String(), eventSerde))
                .windowedBy(TimeWindows.ofSizeAndGrace(Duration.ofMinutes(windowMinutes), Duration.ofMinutes(1)))
                .aggregate(AccountStats::empty, (key, event, aggregate) -> aggregate.add(event),
                        Materialized.<String, AccountStats, WindowStore<Bytes, byte[]>>as(WINDOWS_STORE)
                                .withKeySerde(Serdes.String())
                                .withValueSerde(statsSerde)
                                .withRetention(Duration.ofMinutes(1440)));

        return stream;
    }
}
