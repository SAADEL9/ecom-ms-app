package com.saad.analyticsservice.controller;

import com.saad.analyticsservice.dto.AccountStatsView;
import com.saad.analyticsservice.dto.WindowStatsView;
import com.saad.analyticsservice.service.AnalyticsQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsQueryService analyticsQueryService;

    @GetMapping("/accounts")
    @PreAuthorize("hasRole('CONSEILLER')")
    public List<AccountStatsView> accounts() {
        return analyticsQueryService.accounts();
    }

    @GetMapping("/accounts/{id}")
    @PreAuthorize("hasRole('CONSEILLER')")
    public AccountStatsView account(@PathVariable String id) {
        return analyticsQueryService.account(id);
    }

    @GetMapping("/windows")
    @PreAuthorize("hasRole('CONSEILLER')")
    public List<WindowStatsView> windows(@RequestParam(defaultValue = "60") int minutes) {
        return analyticsQueryService.windows(minutes);
    }
}
