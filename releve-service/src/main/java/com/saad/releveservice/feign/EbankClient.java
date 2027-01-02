package com.saad.releveservice.feign;

import com.saad.releveservice.config.EbankFeignConfig;
import com.saad.releveservice.feign.dto.AccountIdPage;
import com.saad.releveservice.feign.dto.StatementAccountData;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "ebank-service", configuration = EbankFeignConfig.class)
public interface EbankClient {

    @GetMapping("/internal/statements/accounts")
    AccountIdPage getAccountIds(@RequestParam("from") String from,
                                @RequestParam("to") String to,
                                @RequestParam("page") int page,
                                @RequestParam("size") int size);

    @GetMapping("/internal/statements/accounts/{accountId}")
    StatementAccountData getStatementData(@PathVariable("accountId") String accountId,
                                          @RequestParam("from") String from,
                                          @RequestParam("to") String to);
}
