package com.saad.releveservice;

import org.junit.jupiter.api.Test;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.infrastructure.repeat.RepeatStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:releve-trivial-db;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.batch.jdbc.initialize-schema=always"
})
@Import(TrivialBatchJobTest.TrivialJobConfig.class)
class TrivialBatchJobTest {

    @TestConfiguration
    static class TrivialJobConfig {
        static final AtomicBoolean RAN = new AtomicBoolean();

        @Bean
        Step trivialStep(JobRepository jobRepository, PlatformTransactionManager transactionManager) {
            return new StepBuilder("trivialStep", jobRepository)
                    .tasklet((contribution, chunkContext) -> {
                        RAN.set(true);
                        return RepeatStatus.FINISHED;
                    }, transactionManager)
                    .build();
        }

        @Bean
        Job trivialJob(JobRepository jobRepository, Step trivialStep) {
            return new JobBuilder("trivialJob", jobRepository)
                    .start(trivialStep)
                    .build();
        }
    }

    @Autowired
    private Job trivialJob;

    @Autowired
    private JobOperator jobOperator;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void runsTrivialJobWithJdbcJobRepository() throws Exception {
        JobExecution execution = jobOperator.start(trivialJob,
                new JobParametersBuilder().addString("runId", UUID.randomUUID().toString()).toJobParameters());

        assertEquals("COMPLETED", execution.getStatus().name());
        assertTrue(TrivialJobConfig.RAN.get());
        assertEquals(1, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM BATCH_JOB_INSTANCE", Integer.class));
        assertEquals(1, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM BATCH_JOB_EXECUTION", Integer.class));
    }
}
