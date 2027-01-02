package com.saad.releveservice.config;

import com.saad.releveservice.batch.AccountItemReader;
import com.saad.releveservice.batch.AccountMonth;
import com.saad.releveservice.batch.StatementCandidate;
import com.saad.releveservice.batch.StatementItemWriter;
import com.saad.releveservice.batch.StatementProcessor;
import com.saad.releveservice.feign.EbankClient;
import com.saad.releveservice.repository.StatementLineRepository;
import com.saad.releveservice.repository.StatementRepository;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class StatementJobConfig {

    @Bean
    Job generateStatementsJob(JobRepository jobRepository,
                              PlatformTransactionManager transactionManager,
                              EbankClient ebankClient,
                              StatementRepository statementRepository,
                              StatementLineRepository statementLineRepository,
                              @Value("${releve.batch.chunk-size:10}") int chunkSize,
                              @Value("${releve.ebank.page-size:100}") int pageSize) {
        Step step = new StepBuilder("generateStatementsStep", jobRepository)
                .<AccountMonth, StatementCandidate>chunk(chunkSize)
                .transactionManager(transactionManager)
                .reader(new AccountItemReader(ebankClient, pageSize))
                .processor(new StatementProcessor(ebankClient))
                .writer(new StatementItemWriter(statementRepository, statementLineRepository))
                .build();
        return new JobBuilder("generateStatementsJob", jobRepository)
                .start(step)
                .build();
    }
}
