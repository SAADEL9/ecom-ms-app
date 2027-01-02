package com.saad.releveservice.controller;

import com.saad.releveservice.dto.JobTriggerResponse;
import com.saad.releveservice.dto.StatementDetailResponse;
import com.saad.releveservice.dto.StatementSummaryResponse;
import com.saad.releveservice.service.StatementJobService;
import com.saad.releveservice.service.StatementPdfService;
import com.saad.releveservice.service.StatementQueryService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/statements")
public class StatementController {

    private final StatementJobService statementJobService;
    private final StatementQueryService statementQueryService;
    private final StatementPdfService statementPdfService;

    public StatementController(StatementJobService statementJobService,
                               StatementQueryService statementQueryService,
                               StatementPdfService statementPdfService) {
        this.statementJobService = statementJobService;
        this.statementQueryService = statementQueryService;
        this.statementPdfService = statementPdfService;
    }

    @PostMapping("/jobs")
    @PreAuthorize("hasRole('CONSEILLER')")
    public JobTriggerResponse triggerJob(@RequestParam String month) {
        return statementJobService.trigger(month);
    }

    @GetMapping
    @PreAuthorize("hasRole('CLIENT')")
    public List<StatementSummaryResponse> listMyStatements() {
        return statementQueryService.listMine();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('CLIENT')")
    public StatementDetailResponse getMyStatement(@PathVariable long id) {
        return statementQueryService.detailMine(id);
    }

    @GetMapping("/{id}/pdf")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<byte[]> downloadMyStatementPdf(@PathVariable long id) {
        StatementDetailResponse statement = statementQueryService.detailMine(id);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("releve-" + statement.month() + "-" + statement.accountId() + ".pdf")
                .build());
        return new ResponseEntity<>(statementPdfService.render(statement), headers, HttpStatus.OK);
    }
}
