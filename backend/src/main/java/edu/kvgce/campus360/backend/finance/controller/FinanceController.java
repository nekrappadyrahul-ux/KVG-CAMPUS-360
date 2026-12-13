package edu.kvgce.campus360.backend.finance.controller;

import edu.kvgce.campus360.backend.finance.dto.FinanceDtos.CreateInvoiceRequest;
import edu.kvgce.campus360.backend.finance.dto.FinanceDtos.CreateScholarshipRequest;
import edu.kvgce.campus360.backend.finance.dto.FinanceDtos.FeeStructureRequest;
import edu.kvgce.campus360.backend.finance.dto.FinanceDtos.FeeStructureResponse;
import edu.kvgce.campus360.backend.finance.dto.FinanceDtos.InvoiceResponse;
import edu.kvgce.campus360.backend.finance.dto.FinanceDtos.PaymentResponse;
import edu.kvgce.campus360.backend.finance.dto.FinanceDtos.RecordPaymentRequest;
import edu.kvgce.campus360.backend.finance.dto.FinanceDtos.RefundRequest;
import edu.kvgce.campus360.backend.finance.service.FinanceService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/finance")
public class FinanceController {

    private final FinanceService service;

    public FinanceController(FinanceService service) {
        this.service = service;
    }

    @PostMapping("/fee-structures")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('FINANCE_MANAGE')")
    public FeeStructureResponse createFeeStructure(@Valid @RequestBody FeeStructureRequest req) {
        return service.createFeeStructure(req);
    }

    @GetMapping("/fee-structures")
    @PreAuthorize("isAuthenticated()")
    public List<FeeStructureResponse> listFeeStructures(
            @RequestParam Long collegeId, @RequestParam Long academicYearId) {
        return service.listFeeStructures(collegeId, academicYearId);
    }

    @PostMapping("/invoices")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('FINANCE_MANAGE')")
    public InvoiceResponse createInvoice(@Valid @RequestBody CreateInvoiceRequest req) {
        return service.createInvoice(req);
    }

    @PostMapping("/payments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('FINANCE_MANAGE')")
    public PaymentResponse recordPayment(@Valid @RequestBody RecordPaymentRequest req) {
        return service.recordPayment(req);
    }

    @GetMapping("/students/{studentId}/invoices")
    @PreAuthorize("isAuthenticated()")
    public List<InvoiceResponse> getStudentInvoices(@PathVariable Long studentId) {
        return service.getStudentInvoices(studentId);
    }

    @GetMapping("/students/{studentId}/payments")
    @PreAuthorize("isAuthenticated()")
    public List<PaymentResponse> getStudentPayments(@PathVariable Long studentId) {
        return service.getStudentPayments(studentId);
    }

    @PostMapping("/scholarships")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('FINANCE_MANAGE')")
    public Map<String, Long> recordScholarship(@Valid @RequestBody CreateScholarshipRequest req) {
        return Map.of("id", service.recordScholarship(req));
    }

    @PostMapping("/refunds")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('FINANCE_MANAGE')")
    public Map<String, Long> requestRefund(@Valid @RequestBody RefundRequest req) {
        return Map.of("id", service.requestRefund(req));
    }
}
