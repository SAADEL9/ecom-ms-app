package com.saad.releveservice.batch;

import com.saad.releveservice.feign.EbankClient;
import com.saad.releveservice.feign.dto.AccountIdPage;
import com.saad.releveservice.service.StatementMonths;
import org.springframework.batch.core.annotation.BeforeStep;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.batch.infrastructure.item.ExecutionContext;
import org.springframework.batch.infrastructure.item.ItemStreamReader;

import java.time.Instant;
import java.time.YearMonth;
import java.util.List;

/** Reads paginated account ids from Ebank and resumes restart state from the batch context. */
public class AccountItemReader implements ItemStreamReader<AccountMonth> {

    private static final String OFFSET_KEY = "offset";
    private static final String TOTAL_PAGES_KEY = "totalPages";

    private final EbankClient ebankClient;
    private final int pageSize;

    private YearMonth month;
    private Instant from;
    private Instant to;

    private int offset;
    private int totalPages;
    private int loadedPage = -1;
    private List<String> pageItems = List.of();
    private boolean pageLoaded;
    private boolean finished;

    public AccountItemReader(EbankClient ebankClient, int pageSize) {
        this.ebankClient = ebankClient;
        this.pageSize = pageSize;
    }

    @BeforeStep
    public void beforeStep(StepExecution stepExecution) {
        String monthValue = stepExecution.getJobParameters().getString("month");
        this.month = StatementMonths.parse(monthValue);
        this.from = StatementMonths.start(this.month);
        this.to = StatementMonths.end(this.month);
    }

    @Override
    public void open(ExecutionContext executionContext) {
        this.offset = executionContext.getInt(OFFSET_KEY, 0);
        this.totalPages = executionContext.getInt(TOTAL_PAGES_KEY, 0);
        this.loadedPage = -1;
        this.pageItems = List.of();
        this.pageLoaded = false;
        this.finished = false;
    }

    @Override
    public void update(ExecutionContext executionContext) {
        executionContext.putInt(OFFSET_KEY, offset);
        executionContext.putInt(TOTAL_PAGES_KEY, totalPages);
    }

    @Override
    public AccountMonth read() {
        if (finished) {
            return null;
        }
        int targetPage = offset / pageSize;
        if (totalPages > 0 && targetPage >= totalPages) {
            finished = true;
            return null;
        }
        int indexInPage = offset % pageSize;
        if (!pageLoaded || loadedPage != targetPage) {
            AccountIdPage page = ebankClient.getAccountIds(
                    from.toString(), to.toString(), targetPage, pageSize);
            pageItems = page.accountIds() == null ? List.of() : page.accountIds();
            totalPages = page.totalPages();
            loadedPage = targetPage;
            pageLoaded = true;
        }
        if (indexInPage >= pageItems.size()) {
            finished = true;
            return null;
        }
        String accountId = pageItems.get(indexInPage);
        offset++;
        return new AccountMonth(accountId, month, from, to);
    }

    @Override
    public void close() {
        pageItems = List.of();
        pageLoaded = false;
    }
}
