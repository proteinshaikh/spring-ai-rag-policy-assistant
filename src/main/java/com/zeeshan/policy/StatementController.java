package com.zeeshan.policy;

import com.zeeshan.policy.DemoBank.Account;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * Statement downloads. There is no login, which is acceptable only because the customer is
 * invented. With real accounts, this must check who is asking.
 */
@RestController
class StatementController {

    enum Format {pdf, csv}

    private final DemoBank bank;
    private final BankingDesk desk;

    StatementController(DemoBank bank, BankingDesk desk) {
        this.bank = bank;
        this.desk = desk;
    }

    @GetMapping("/statements")
    ResponseEntity<byte[]> download(@RequestParam(defaultValue = "SALARY") Account account,
                                    @RequestParam LocalDate from, @RequestParam LocalDate to,
                                    @RequestParam(defaultValue = "pdf") Format format) {
        var range = desk.clamp(new DateRange(from, to));
        if (range.from().isAfter(range.to())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No records for this period");
        }
        var items = bank.transactions(account, range);
        var opening = bank.balanceBefore(account, range.from());
        var body = format == Format.pdf ? StatementPdf.write(account, range, opening, items) : csv(items);
        var name = "komorebi-statement-" + range.from() + "-to-" + range.to() + "." + format;
        return ResponseEntity.ok()
                .contentType(format == Format.pdf ? MediaType.APPLICATION_PDF : new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(name).build().toString())
                .body(body);
    }

    // No quoting needed: the descriptions are our own and contain no commas or quotes.
    private static byte[] csv(List<DemoBank.Transaction> items) {
        var text = new StringBuilder("Date,Description,Category,Amount (AED),Balance (AED)\n");
        for (var t : items) {
            text.append(String.join(",", t.date().toString(), t.description(), t.category(),
                    t.amount().toPlainString(), t.balance().toPlainString())).append('\n');
        }
        return text.toString().getBytes(StandardCharsets.UTF_8);
    }
}
