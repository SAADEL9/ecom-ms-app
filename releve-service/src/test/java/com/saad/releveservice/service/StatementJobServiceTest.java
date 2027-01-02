package com.saad.releveservice.service;

import com.saad.releveservice.dto.JobTriggerResponse;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class StatementJobServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2027-01-15T10:00:00Z"), ZoneOffset.UTC);

    private final JobOperator jobOperator = mock(JobOperator.class);
    private final Job job = mock(Job.class);
    private final StatementJobService service = new StatementJobService(jobOperator, job, CLOCK);

    @Test
    void triggersNewJobInstanceWithUniqueRunIdAndMonthParameter() throws Exception {
        when(jobOperator.start(any(Job.class), any(JobParameters.class)))
                .thenReturn(execution(11L, BatchStatus.COMPLETED))
                .thenReturn(execution(12L, BatchStatus.COMPLETED));

        JobTriggerResponse first = service.trigger("2026-11");
        JobTriggerResponse second = service.trigger("2026-11");

        assertEquals(11L, first.executionId());
        assertEquals("2026-11", first.month());
        assertEquals("COMPLETED", first.status());
        assertEquals(12L, second.executionId());

        ArgumentCaptor<JobParameters> captor = ArgumentCaptor.forClass(JobParameters.class);
        verify(jobOperator, times(2)).start(any(Job.class), captor.capture());
        List<JobParameters> captured = captor.getAllValues();
        assertEquals("2026-11", captured.get(0).getString("month"));
        assertEquals("2026-11", captured.get(1).getString("month"));
        String firstRunId = captured.get(0).getString("runId");
        String secondRunId = captured.get(1).getString("runId");
        assertNotNull(firstRunId);
        assertNotNull(secondRunId);
        assertNotEquals(firstRunId, secondRunId);
        assertEquals(2, captured.get(0).getIdentifyingParameters().size());
    }

    @Test
    void rejectsConcurrentRunForSameMonthThenAllowsNextRunAfterCompletion() throws Exception {
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        when(jobOperator.start(any(Job.class), any(JobParameters.class))).thenAnswer(invocation -> {
            entered.countDown();
            release.await(5, TimeUnit.SECONDS);
            return execution(1L, BatchStatus.COMPLETED);
        });

        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            Future<JobTriggerResponse> firstRun = executor.submit(() -> service.trigger("2026-11"));
            assertEquals(true, entered.await(5, TimeUnit.SECONDS));

            ResponseStatusException conflict = assertThrows(ResponseStatusException.class,
                    () -> service.trigger("2026-11"));
            assertEquals(HttpStatus.CONFLICT, conflict.getStatusCode());

            release.countDown();
            assertEquals("COMPLETED", firstRun.get(5, TimeUnit.SECONDS).status());

            when(jobOperator.start(any(Job.class), any(JobParameters.class)))
                    .thenReturn(execution(2L, BatchStatus.COMPLETED));
            assertEquals(2L, service.trigger("2026-11").executionId());
        } finally {
            release.countDown();
            executor.shutdownNow();
        }
        verify(jobOperator, times(2)).start(any(Job.class), any(JobParameters.class));
    }

    @Test
    void rejectsInvalidCurrentAndFutureMonths() {
        for (String month : List.of("2027-01", "2027-02", "2026-13", "2026-1")) {
            ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                    () -> service.trigger(month));
            assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        }
        verifyNoInteractions(jobOperator);
    }

    @Test
    void mapsFailedExecutionAndOperatorFailureTo500AndReleasesLock() throws Exception {
        when(jobOperator.start(any(Job.class), any(JobParameters.class)))
                .thenReturn(execution(3L, BatchStatus.FAILED))
                .thenThrow(new RuntimeException("database unavailable"))
                .thenReturn(execution(4L, BatchStatus.COMPLETED));

        ResponseStatusException failed = assertThrows(ResponseStatusException.class,
                () -> service.trigger("2026-11"));
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, failed.getStatusCode());

        ResponseStatusException crashed = assertThrows(ResponseStatusException.class,
                () -> service.trigger("2026-11"));
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, crashed.getStatusCode());

        assertEquals(4L, service.trigger("2026-11").executionId());
        verify(jobOperator, times(3)).start(any(Job.class), any(JobParameters.class));
    }

    @Test
    void invalidMonthDoesNotStartJob() throws Exception {
        assertThrows(ResponseStatusException.class, () -> service.trigger("2027-03"));
        verify(jobOperator, never()).start(any(Job.class), any(JobParameters.class));
    }

    private static JobExecution execution(long id, BatchStatus status) {
        JobExecution execution = new JobExecution(id,
                new org.springframework.batch.core.job.JobInstance(id, "generateStatementsJob"),
                new JobParametersBuilder().addString("month", "2026-11").toJobParameters());
        execution.setStatus(status);
        return execution;
    }
}
