package com.saad.releveservice.batch;

import com.saad.releveservice.entities.Statement;
import com.saad.releveservice.entities.StatementLine;
import com.saad.releveservice.repository.StatementLineRepository;
import com.saad.releveservice.repository.StatementRepository;
import org.springframework.batch.infrastructure.item.Chunk;
import org.springframework.batch.infrastructure.item.ItemWriter;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/** Persists statements whose (accountId, month) pair does not exist yet; existing ones are untouched. */
public class StatementItemWriter implements ItemWriter<StatementCandidate> {

    private final StatementRepository statementRepository;
    private final StatementLineRepository statementLineRepository;

    public StatementItemWriter(StatementRepository statementRepository,
                               StatementLineRepository statementLineRepository) {
        this.statementRepository = statementRepository;
        this.statementLineRepository = statementLineRepository;
    }

    @Override
    @Transactional
    public void write(Chunk<? extends StatementCandidate> chunk) {
        for (StatementCandidate candidate : chunk.getItems()) {
            if (statementRepository.existsByAccountIdAndMonth(candidate.accountId(), candidate.month())) {
                continue;
            }
            Statement statement = statementRepository.save(new Statement(
                    candidate.accountId(),
                    candidate.customerId(),
                    candidate.month(),
                    candidate.openingBalance(),
                    candidate.closingBalance(),
                    candidate.totalCredits(),
                    candidate.totalDebits(),
                    Instant.now()));
            List<StatementLine> lines = candidate.lines().stream()
                    .map(line -> new StatementLine(
                            statement,
                            line.operationId(),
                            line.type(),
                            line.amount(),
                            line.operationDate()))
                    .toList();
            statementLineRepository.saveAll(lines);
        }
    }
}
