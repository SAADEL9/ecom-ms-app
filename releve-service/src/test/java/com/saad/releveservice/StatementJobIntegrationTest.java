package com.saad.releveservice;

import com.saad.releveservice.dto.JobTriggerResponse;
import com.saad.releveservice.entities.Statement;
import com.saad.releveservice.entities.StatementLine;
import com.saad.releveservice.feign.EbankClient;
import com.saad.releveservice.feign.dto.AccountIdPage;
import com.saad.releveservice.feign.dto.StatementAccountData;
import com.saad.releveservice.feign.dto.StatementOperationData;
import com.saad.releveservice.repository.StatementLineRepository;
import com.saad.releveservice.repository.StatementRepository;
import com.saad.releveservice.service.StatementJobService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:releve-job-test-db;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.batch.jdbc.initialize-schema=always",
        "releve.batch.chunk-size=1",
        "releve.ebank.page-size=1",
        "spring.cloud.discovery.enabled=false",
        "eureka.client.enabled=false",
        "spring.cloud.config.enabled=false"
})
class StatementJobIntegrationTest {

    private static final String FROM = "2026-10-31T23:00:00Z";
    private static final String TO = "2026-11-30T23:00:00Z";

    @MockitoBean
    private EbankClient ebankClient;

    @Autowired
    private StatementJobService statementJobService;

    @Autowired
    private StatementRepository statementRepository;

    @Autowired
    private StatementLineRepository statementLineRepository;

    @Autowired
    private JobOperator jobOperator;

    @Autowired
    @Qualifier("generateStatementsJob")
    private Job statementJob;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void resetData() {
        statementLineRepository.deleteAll();
        statementRepository.deleteAll();
        Mockito.reset(ebankClient);
        when(ebankClient.getAccountIds(anyString(), anyString(), anyInt(), anyInt()))
                .thenAnswer(invocation -> {
                    int page = invocation.getArgument(2);
                    int size = invocation.getArgument(3);
                    List<String> ids = List.of("acc-1", "acc-2");
                    int from = Math.min(page * size, ids.size());
                    int to = Math.min(from + size, ids.size());
                    int totalPages = (int) Math.ceil(ids.size() / (double) size);
                    return new AccountIdPage(ids.subList(from, to), page, size, ids.size(), totalPages);
                });
        when(ebankClient.getStatementData("acc-1", FROM, TO)).thenReturn(client1Data());
        when(ebankClient.getStatementData("acc-2", FROM, TO)).thenReturn(client2Data());
    }

    @Test
    void runsJobAndCreatesOneStatementWithLinesPerAccount() {
        int jobInstancesBefore = countJobInstances();

        JobTriggerResponse response = statementJobService.trigger("2026-11");

        assertEquals("COMPLETED", response.status());
        assertEquals("2026-11", response.month());
        assertTrue(response.executionId() > 0);
        assertEquals(jobInstancesBefore + 1, countJobInstances());

        Map<String, Statement> statements = statementRepository.findAll().stream()
                .collect(Collectors.toMap(Statement::getAccountId, s -> s));
        assertEquals(2, statements.size());

        Statement client1 = statements.get("acc-1");
        assertEquals("2026-11", client1.getMonth());
        assertEquals(1L, client1.getCustomerId());
        assertEquals(new BigDecimal("620.00"), client1.getOpeningBalance());
        assertEquals(new BigDecimal("749.25"), client1.getClosingBalance());
        assertEquals(new BigDecimal("250.00"), client1.getTotalCredits());
        assertEquals(new BigDecimal("120.75"), client1.getTotalDebits());
        List<StatementLine> client1Lines = statementLineRepository
                .findByStatement_IdOrderByOperationDateAscIdAsc(client1.getId());
        assertEquals(3, client1Lines.size());
        assertEquals(new BigDecimal("250.00"), client1Lines.getFirst().getAmount());
        assertEquals("CREDIT", client1Lines.getFirst().getType().name());

        Statement client2 = statements.get("acc-2");
        assertEquals(2L, client2.getCustomerId());
        assertEquals(new BigDecimal("950.00"), client2.getOpeningBalance());
        assertEquals(new BigDecimal("1124.25"), client2.getClosingBalance());
        assertEquals(new BigDecimal("300.00"), client2.getTotalCredits());
        assertEquals(new BigDecimal("125.75"), client2.getTotalDebits());
        assertEquals(2, statementLineRepository.findByStatement_IdOrderByOperationDateAscIdAsc(client2.getId()).size());
    }

    @Test
    void rerunExecutesNewInstanceSkipsExistingButCreatesMissingStatements() {
        statementJobService.trigger("2026-11");
        Map<String, StatementSnapshot> beforeRerun = snapshots();
        int instancesAfterFirstRun = countJobInstances();

        statementJobService.trigger("2026-11");

        assertEquals(instancesAfterFirstRun + 1, countJobInstances());
        assertEquals(2, statementRepository.count());
        assertEquals(beforeRerun, snapshots());

        Statement removed = statementRepository.findAll().stream()
                .filter(statement -> statement.getAccountId().equals("acc-2"))
                .findFirst()
                .orElseThrow();
        statementLineRepository.deleteAll(
                statementLineRepository.findByStatement_IdOrderByOperationDateAscIdAsc(removed.getId()));
        statementRepository.delete(removed);
        statementRepository.flush();
        assertEquals(1, statementRepository.count());

        statementJobService.trigger("2026-11");

        assertEquals(instancesAfterFirstRun + 2, countJobInstances());
        Map<String, Statement> afterMissing = statementRepository.findAll().stream()
                .collect(Collectors.toMap(Statement::getAccountId, s -> s));
        assertEquals(2, afterMissing.size());
        assertEquals(beforeRerun.get("acc-1"), snapshot(afterMissing.get("acc-1")));
        assertNotEquals(removed.getId(), afterMissing.get("acc-2").getId());
        assertEquals(2, statementLineRepository
                .findByStatement_IdOrderByOperationDateAscIdAsc(afterMissing.get("acc-2").getId()).size());
    }

    @Test
    void failedRunCanBeRestartedWithoutDuplicatingAlreadyWrittenStatements() throws Exception {
        AtomicInteger client2Attempts = new AtomicInteger();
        when(ebankClient.getStatementData(eq("acc-2"), anyString(), anyString()))
                .thenAnswer(invocation -> {
                    if (client2Attempts.incrementAndGet() == 1) {
                        throw new RuntimeException("Ebank unavailable");
                    }
                    return client2Data();
                });
        JobParameters parameters = new JobParametersBuilder()
                .addString("month", "2026-11")
                .addString("runId", UUID.randomUUID().toString())
                .toJobParameters();

        JobExecution failed = jobOperator.start(statementJob, parameters);

        assertEquals(BatchStatus.FAILED, failed.getStatus());
        Map<String, Statement> afterFailure = statementRepository.findAll().stream()
                .collect(Collectors.toMap(Statement::getAccountId, s -> s));
        assertEquals(1, afterFailure.size());
        assertTrue(afterFailure.containsKey("acc-1"));
        StatementSnapshot client1Snapshot = snapshot(afterFailure.get("acc-1"));

        JobExecution restarted = jobOperator.restart(failed);

        assertEquals(BatchStatus.COMPLETED, restarted.getStatus());
        Map<String, Statement> afterRestart = statementRepository.findAll().stream()
                .collect(Collectors.toMap(Statement::getAccountId, s -> s));
        assertEquals(2, afterRestart.size());
        assertEquals(client1Snapshot, snapshot(afterRestart.get("acc-1")));
        assertEquals(2, statementLineRepository
                .findByStatement_IdOrderByOperationDateAscIdAsc(afterRestart.get("acc-2").getId()).size());
    }

    @Test
    void databaseRejectsDuplicateAccountMonthPair() {
        statementRepository.saveAndFlush(statement("acc-dup"));

        assertThrows(DataIntegrityViolationException.class,
                () -> statementRepository.saveAndFlush(statement("acc-dup")));
        assertEquals(1, statementRepository.count());
    }

    private int countJobInstances() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM BATCH_JOB_INSTANCE WHERE JOB_NAME = 'generateStatementsJob'",
                Integer.class);
        return count == null ? 0 : count;
    }

    private Map<String, StatementSnapshot> snapshots() {
        return statementRepository.findAll().stream()
                .sorted(Comparator.comparing(Statement::getAccountId))
                .collect(Collectors.toMap(Statement::getAccountId, this::snapshot));
    }

    private StatementSnapshot snapshot(Statement statement) {
        List<LineSnapshot> lines = statementLineRepository
                .findByStatement_IdOrderByOperationDateAscIdAsc(statement.getId())
                .stream()
                .map(line -> new LineSnapshot(line.getId(), line.getOperationId(), line.getType().name(),
                        line.getAmount(), line.getOperationDate()))
                .toList();
        return new StatementSnapshot(statement.getId(), statement.getCreatedAt(),
                statement.getOpeningBalance(), statement.getClosingBalance(),
                statement.getTotalCredits(), statement.getTotalDebits(), lines);
    }

    private static Statement statement(String accountId) {
        return new Statement(accountId, 1L, "2026-11",
                new BigDecimal("10.00"), new BigDecimal("10.00"),
                new BigDecimal("0.00"), new BigDecimal("0.00"), Instant.now());
    }

    private static StatementAccountData client1Data() {
        return new StatementAccountData(
                "acc-1", 1L, 620.00,
                List.of(
                        new StatementOperationData(1L, "CREDIT", 250.00, Instant.parse("2026-11-05T09:30:00Z")),
                        new StatementOperationData(2L, "DEBIT", 80.50, Instant.parse("2026-11-12T14:15:00Z")),
                        new StatementOperationData(3L, "DEBIT", 40.25, Instant.parse("2026-11-25T16:45:00Z"))),
                749.25);
    }

    private static StatementAccountData client2Data() {
        return new StatementAccountData(
                "acc-2", 2L, 950.00,
                List.of(
                        new StatementOperationData(4L, "CREDIT", 300.00, Instant.parse("2026-11-03T09:00:00Z")),
                        new StatementOperationData(5L, "DEBIT", 125.75, Instant.parse("2026-11-18T13:30:00Z"))),
                1124.25);
    }

    private record StatementSnapshot(long id, Instant createdAt, BigDecimal opening, BigDecimal closing,
                                     BigDecimal credits, BigDecimal debits, List<LineSnapshot> lines) {
    }

    private record LineSnapshot(long id, long operationId, String type, BigDecimal amount, Instant date) {
    }
}
