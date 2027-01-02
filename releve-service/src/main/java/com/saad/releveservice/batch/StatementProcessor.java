package com.saad.releveservice.batch;

import com.saad.releveservice.entities.OperationType;
import com.saad.releveservice.feign.EbankClient;
import com.saad.releveservice.feign.dto.StatementAccountData;
import com.saad.releveservice.feign.dto.StatementOperationData;
import com.saad.releveservice.service.StatementMonths;
import org.springframework.batch.infrastructure.item.ItemProcessor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public class StatementProcessor implements ItemProcessor<AccountMonth, StatementCandidate> {

    private static final BigDecimal ZERO_MONEY = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private final EbankClient ebankClient;

    public StatementProcessor(EbankClient ebankClient) {
        this.ebankClient = ebankClient;
    }

    @Override
    public StatementCandidate process(AccountMonth item) {
        StatementAccountData data = ebankClient.getStatementData(
                item.accountId(), item.from().toString(), item.to().toString());
        if (data.monthOperations() == null || data.monthOperations().isEmpty()) {
            return null;
        }

        BigDecimal credits = ZERO_MONEY;
        BigDecimal debits = ZERO_MONEY;
        List<StatementLineCandidate> lines = new ArrayList<>();
        for (StatementOperationData operation : data.monthOperations()) {
            BigDecimal amount = money(operation.amount());
            OperationType type = OperationType.valueOf(operation.type());
            if (type == OperationType.CREDIT) {
                credits = credits.add(amount);
            } else {
                debits = debits.add(amount);
            }
            lines.add(new StatementLineCandidate(operation.id(), type, amount, operation.createdAt()));
        }

        BigDecimal opening = money(data.openingBalance());
        BigDecimal closing = money(data.closingBalance());
        BigDecimal expectedClosing = opening.add(credits).subtract(debits);
        if (expectedClosing.compareTo(closing) != 0) {
            throw new IllegalStateException("Statement balance mismatch for account " + item.accountId()
                    + ": closing " + closing + " but computed " + expectedClosing);
        }

        return new StatementCandidate(
                item.accountId(),
                data.customerId(),
                StatementMonths.format(item.month()),
                opening,
                closing,
                credits,
                debits,
                List.copyOf(lines));
    }

    static BigDecimal money(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }
}
