package com.saad.releveservice.service;

import com.saad.releveservice.dto.JobTriggerResponse;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.YearMonth;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class StatementJobService {

    private final JobOperator jobOperator;
    private final Job statementJob;
    private final Clock clock;
    private final Set<String> runningMonths = ConcurrentHashMap.newKeySet();

    public StatementJobService(JobOperator jobOperator,
                               @Qualifier("generateStatementsJob") Job statementJob,
                               Clock clock) {
        this.jobOperator = jobOperator;
        this.statementJob = statementJob;
        this.clock = clock;
    }

    public JobTriggerResponse trigger(String monthValue) {
        YearMonth month = StatementMonths.parse(monthValue);
        StatementMonths.requirePast(month, clock);
        String monthKey = StatementMonths.format(month);

        if (!runningMonths.add(monthKey)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A statement job is already running for " + monthKey);
        }
        try {
            JobParameters parameters = new JobParametersBuilder()
                    .addString("month", monthKey)
                    .addString("runId", UUID.randomUUID().toString())
                    .toJobParameters();
            JobExecution execution = jobOperator.start(statementJob, parameters);
            if (execution.getStatus() != BatchStatus.COMPLETED) {
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Statement job ended with status " + execution.getStatus()
                                + " (execution " + execution.getId() + ")");
            }
            return new JobTriggerResponse(execution.getId(), monthKey, execution.getStatus().name());
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to run statement job", e);
        } finally {
            runningMonths.remove(monthKey);
        }
    }
}
