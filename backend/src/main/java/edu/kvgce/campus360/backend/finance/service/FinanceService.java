package edu.kvgce.campus360.backend.finance.service;

import edu.kvgce.campus360.backend.audit.service.AuditService;
import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.finance.dto.FinanceDtos.CreateInvoiceRequest;
import edu.kvgce.campus360.backend.finance.dto.FinanceDtos.CreateScholarshipRequest;
import edu.kvgce.campus360.backend.finance.dto.FinanceDtos.FeeStructureRequest;
import edu.kvgce.campus360.backend.finance.dto.FinanceDtos.FeeStructureResponse;
import edu.kvgce.campus360.backend.finance.dto.FinanceDtos.InvoiceResponse;
import edu.kvgce.campus360.backend.finance.dto.FinanceDtos.PaymentResponse;
import edu.kvgce.campus360.backend.finance.dto.FinanceDtos.RecordPaymentRequest;
import edu.kvgce.campus360.backend.finance.dto.FinanceDtos.RefundRequest;
import edu.kvgce.campus360.backend.finance.entity.FeeStructure;
import edu.kvgce.campus360.backend.finance.entity.Invoice;
import edu.kvgce.campus360.backend.finance.entity.InvoiceStatus;
import edu.kvgce.campus360.backend.finance.entity.Payment;
import edu.kvgce.campus360.backend.finance.entity.PaymentStatus;
import edu.kvgce.campus360.backend.finance.entity.Receipt;
import edu.kvgce.campus360.backend.finance.entity.Refund;
import edu.kvgce.campus360.backend.finance.entity.Scholarship;
import edu.kvgce.campus360.backend.finance.entity.ScholarshipStatus;
import edu.kvgce.campus360.backend.finance.repository.FeeStructureRepository;
import edu.kvgce.campus360.backend.finance.repository.InvoiceRepository;
import edu.kvgce.campus360.backend.finance.repository.PaymentRepository;
import edu.kvgce.campus360.backend.finance.repository.ReceiptRepository;
import edu.kvgce.campus360.backend.finance.repository.RefundRepository;
import edu.kvgce.campus360.backend.finance.repository.ScholarshipRepository;
import edu.kvgce.campus360.backend.institution.entity.AcademicYear;
import edu.kvgce.campus360.backend.institution.entity.College;
import edu.kvgce.campus360.backend.institution.entity.Programme;
import edu.kvgce.campus360.backend.institution.repository.AcademicYearRepository;
import edu.kvgce.campus360.backend.institution.repository.CollegeRepository;
import edu.kvgce.campus360.backend.institution.repository.ProgrammeRepository;
import edu.kvgce.campus360.backend.security.service.AuthenticatedUser;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import edu.kvgce.campus360.backend.student.entity.Student;
import edu.kvgce.campus360.backend.student.service.StudentService;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FinanceService {

    private final FeeStructureRepository feeStructureRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final ReceiptRepository receiptRepository;
    private final ScholarshipRepository scholarshipRepository;
    private final RefundRepository refundRepository;
    private final CollegeRepository collegeRepository;
    private final ProgrammeRepository programmeRepository;
    private final AcademicYearRepository academicYearRepository;
    private final StudentService studentService;
    private final ScopeSecurityService scopeSecurityService;
    private final AuditService auditService;

    public FinanceService(
            FeeStructureRepository feeStructureRepository,
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            ReceiptRepository receiptRepository,
            ScholarshipRepository scholarshipRepository,
            RefundRepository refundRepository,
            CollegeRepository collegeRepository,
            ProgrammeRepository programmeRepository,
            AcademicYearRepository academicYearRepository,
            StudentService studentService,
            ScopeSecurityService scopeSecurityService,
            AuditService auditService) {
        this.feeStructureRepository = feeStructureRepository;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.receiptRepository = receiptRepository;
        this.scholarshipRepository = scholarshipRepository;
        this.refundRepository = refundRepository;
        this.collegeRepository = collegeRepository;
        this.programmeRepository = programmeRepository;
        this.academicYearRepository = academicYearRepository;
        this.studentService = studentService;
        this.scopeSecurityService = scopeSecurityService;
        this.auditService = auditService;
    }

    @Transactional
    public FeeStructureResponse createFeeStructure(FeeStructureRequest req) {
        College college = collegeRepository.findById(req.collegeId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COLLEGE_NOT_FOUND", "College not found"));
        AcademicYear ay = academicYearRepository.findById(req.academicYearId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "AY_NOT_FOUND", "Academic year not found"));
        Programme prog = req.programmeId() != null ? programmeRepository.findById(req.programmeId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PROGRAMME_NOT_FOUND", "Programme not found"))
                : null;
        FeeStructure fs = new FeeStructure();
        fs.setCollege(college);
        fs.setProgramme(prog);
        fs.setAcademicYear(ay);
        fs.setFeeCategory(req.feeCategory());
        fs.setQuota(req.quota());
        fs.setAmount(req.amount());
        return toFsResponse(feeStructureRepository.save(fs));
    }

    @Transactional(readOnly = true)
    public List<FeeStructureResponse> listFeeStructures(Long collegeId, Long academicYearId) {
        return feeStructureRepository.findByCollegeIdAndAcademicYearIdAndActiveTrue(collegeId, academicYearId)
                .stream().map(this::toFsResponse).toList();
    }

    @Transactional
    public InvoiceResponse createInvoice(CreateInvoiceRequest req) {
        Student student = studentService.requireStudent(req.studentId());
        AcademicYear ay = academicYearRepository.findById(req.academicYearId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "AY_NOT_FOUND", "Academic year not found"));
        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();

        Invoice inv = new Invoice();
        inv.setInvoiceNumber("INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        inv.setStudent(student);
        inv.setAcademicYear(ay);
        inv.setTotalAmount(req.totalAmount());
        inv.setPaidAmount(BigDecimal.ZERO);
        inv.setDueDate(req.dueDate());
        inv.setStatus(InvoiceStatus.PENDING);
        inv.setCreatedBy(actor.getUserId());
        Invoice saved = invoiceRepository.save(inv);

        auditService.record(actor.getUserId(), actor.getUsername(), "INVOICE_CREATED",
                "invoices", saved.getId().toString(), null, "\"" + saved.getInvoiceNumber() + "\"",
                "Invoice generated for student " + student.getId(), "APPROVED",
                actor.getUserId(), null, null);
        return toInvoiceResponse(saved);
    }

    @Transactional
    public PaymentResponse recordPayment(RecordPaymentRequest req) {
        Invoice inv = invoiceRepository.findById(req.invoiceId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "INVOICE_NOT_FOUND", "Invoice not found"));
        if (inv.getStatus() == InvoiceStatus.CANCELLED || inv.getStatus() == InvoiceStatus.PAID) {
            throw new ApiException(HttpStatus.CONFLICT, "INVOICE_NOT_PAYABLE",
                    "Invoice is already " + inv.getStatus());
        }
        BigDecimal balance = inv.getTotalAmount().subtract(inv.getPaidAmount());
        if (req.amount().compareTo(balance) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "OVERPAYMENT_NOT_ALLOWED",
                    "Payment amount exceeds remaining invoice balance of " + balance);
        }

        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        String txnRef = (req.transactionReference() != null && !req.transactionReference().isBlank())
                ? req.transactionReference().trim()
                : "TXN-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase();

        Payment pay = new Payment();
        pay.setTransactionReference(txnRef);
        pay.setInvoice(inv);
        pay.setStudent(inv.getStudent());
        pay.setAmount(req.amount());
        pay.setPaymentMethod(req.paymentMethod());
        pay.setPaymentStatus(PaymentStatus.COMPLETED);
        pay.setOperatorUserId(actor.getUserId());
        pay.setRemarks(req.remarks());
        Payment savedPay = paymentRepository.save(pay);

        Receipt rcpt = new Receipt();
        rcpt.setPayment(savedPay);
        rcpt.setReceiptNumber("RCPT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        Receipt savedRcpt = receiptRepository.save(rcpt);

        inv.setPaidAmount(inv.getPaidAmount().add(req.amount()));
        inv.setStatus(inv.getPaidAmount().compareTo(inv.getTotalAmount()) >= 0
                ? InvoiceStatus.PAID
                : InvoiceStatus.PARTIALLY_PAID);
        invoiceRepository.save(inv);

        auditService.record(actor.getUserId(), actor.getUsername(), "PAYMENT_RECORDED",
                "payments", savedPay.getId().toString(), null,
                "\"" + savedPay.getTransactionReference() + ":" + savedPay.getAmount() + "\"",
                "Recorded fee payment; receipt " + savedRcpt.getReceiptNumber(), "APPROVED",
                actor.getUserId(), null, null);

        return new PaymentResponse(savedPay.getId(), savedPay.getTransactionReference(),
                inv.getId(), inv.getInvoiceNumber(), inv.getStudent().getId(),
                savedPay.getAmount(), savedPay.getPaymentMethod(), savedPay.getPaymentStatus(),
                savedRcpt.getReceiptNumber(), savedPay.getPaidAt());
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> getStudentInvoices(Long studentId) {
        Student student = studentService.requireStudent(studentId);
        studentService.enforceReadAccess(student);
        return invoiceRepository.findByStudentIdOrderByCreatedAtDesc(studentId).stream()
                .map(this::toInvoiceResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getStudentPayments(Long studentId) {
        Student student = studentService.requireStudent(studentId);
        studentService.enforceReadAccess(student);
        return paymentRepository.findByStudentIdOrderByPaidAtDesc(studentId).stream()
                .map(p -> new PaymentResponse(p.getId(), p.getTransactionReference(),
                        p.getInvoice().getId(), p.getInvoice().getInvoiceNumber(), studentId,
                        p.getAmount(), p.getPaymentMethod(), p.getPaymentStatus(),
                        receiptRepository.findByPaymentId(p.getId()).map(Receipt::getReceiptNumber).orElse(null),
                        p.getPaidAt()))
                .toList();
    }

    @Transactional
    public Long recordScholarship(CreateScholarshipRequest req) {
        Student student = studentService.requireStudent(req.studentId());
        AcademicYear ay = academicYearRepository.findById(req.academicYearId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "AY_NOT_FOUND", "Academic year not found"));
        Scholarship s = new Scholarship();
        s.setStudent(student);
        s.setAcademicYear(ay);
        s.setSchemeName(req.schemeName().trim());
        s.setSanctionedAmount(req.sanctionedAmount());
        s.setStatus(req.status() != null ? req.status() : ScholarshipStatus.APPLIED);
        return scholarshipRepository.save(s).getId();
    }

    @Transactional
    public Long requestRefund(RefundRequest req) {
        Payment pay = paymentRepository.findById(req.paymentId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PAYMENT_NOT_FOUND", "Payment not found"));
        if (req.amount().compareTo(pay.getAmount()) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_REFUND_AMOUNT",
                    "Refund cannot exceed original payment amount.");
        }
        Refund r = new Refund();
        r.setPayment(pay);
        r.setAmount(req.amount());
        r.setReason(req.reason().trim());
        return refundRepository.save(r).getId();
    }

    private FeeStructureResponse toFsResponse(FeeStructure fs) {
        return new FeeStructureResponse(fs.getId(), fs.getCollege().getId(),
                fs.getProgramme() != null ? fs.getProgramme().getId() : null,
                fs.getAcademicYear().getId(), fs.getFeeCategory(), fs.getQuota(),
                fs.getAmount(), fs.isActive());
    }

    private InvoiceResponse toInvoiceResponse(Invoice i) {
        return new InvoiceResponse(i.getId(), i.getInvoiceNumber(), i.getStudent().getId(),
                i.getStudent().getUsn(), i.getAcademicYear().getId(), i.getTotalAmount(),
                i.getPaidAmount(), i.getTotalAmount().subtract(i.getPaidAmount()),
                i.getDueDate(), i.getStatus(), i.getCreatedAt());
    }
}
