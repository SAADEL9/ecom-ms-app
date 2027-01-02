package com.saad.ebankservice.service;

import com.saad.ebankservice.config.StatementDemoSeeder;
import com.saad.ebankservice.dto.AccountIdPageResponse;
import com.saad.ebankservice.dto.StatementAccountDataResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:ebank-statement-feed-test-db;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
class StatementFeedIntegrationTest {

    private static final Instant FROM = Instant.parse("2026-10-31T23:00:00Z");
    private static final Instant TO = Instant.parse("2026-11-30T23:00:00Z");

    @Autowired
    private StatementFeedService service;

    @Test
    void returnsOnlySeededAccountsWithNovemberOperations() {
        AccountIdPageResponse firstPage = service.accountIdsWithOperations(FROM, TO, 0, 1);

        assertEquals(2, firstPage.totalElements());
        assertEquals(2, firstPage.totalPages());
        assertEquals(List.of(StatementDemoSeeder.CLIENT1_ACCOUNT_ID), firstPage.accountIds());

        AccountIdPageResponse secondPage = service.accountIdsWithOperations(FROM, TO, 1, 1);
        assertEquals(List.of(StatementDemoSeeder.CLIENT2_ACCOUNT_ID), secondPage.accountIds());
        assertFalse(firstPage.accountIds().contains(StatementDemoSeeder.CLIENT2_ACCOUNT_ID));
    }

    @Test
    void buildsStatementDataForBothDemoClients() {
        StatementAccountDataResponse client1 = service.statementData(
                StatementDemoSeeder.CLIENT1_ACCOUNT_ID, FROM, TO);
        assertEquals(1L, client1.customerId());
        assertEquals(new BigDecimal("620.00"), client1.openingBalance());
        assertEquals(new BigDecimal("749.25"), client1.closingBalance());
        assertEquals(3, client1.monthOperations().size());

        StatementAccountDataResponse client2 = service.statementData(
                StatementDemoSeeder.CLIENT2_ACCOUNT_ID, FROM, TO);
        assertEquals(2L, client2.customerId());
        assertEquals(new BigDecimal("950.00"), client2.openingBalance());
        assertEquals(new BigDecimal("1124.25"), client2.closingBalance());
        assertEquals(2, client2.monthOperations().size());
    }
}
