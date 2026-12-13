package edu.kvgce.campus360.backend.finance.dto;

import edu.kvgce.campus360.backend.finance.entity.FeeCategory;
import edu.kvgce.campus360.backend.finance.entity.InvoiceStatus;
import edu.kvgce.campus360.backend.finance.entity.PaymentMethod;
import edu.kvgce.campus360.backend.finance.entity.PaymentStatus;
import edu.kvgce.campus360.backend.finance.entity.ScholarshipStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class FinanceDtos {

    private FinanceDtos() {}

    public record FeeStructureRequest(
            @NotNull Long collegeId,
            Long programmeId,
            @NotNull Long academicYearId,
            @NotNull FeeCategory feeCategory,
            String quota,
            @NotNull @DecimalMin("0.01") BigDecimal amount
    ) {}

    public record FeeStructureResponse(
            Long id, Long collegeId, Long programmeId, Long academicYearId,
            FeeCategory feeCategory, String quota, BigDecimal amount, boolean active
    ) {}

    public record CreateInvoiceRequest(
            @NotNull Long studentId,
            @NotNull Long academicYearId,
            @NotNull @DecimalMin("0.01") BigDecimal totalAmount,
            LocalDate dueDate
    ) {}

    public record InvoiceResponse(
            Long id, String invoiceNumber, Long studentId, String studentUsn,
            Long academicYearId, BigDecimal totalAmount, BigDecimal paidAmount,
            BigDecimal balanceDue, LocalDate dueDate, InvoiceStatus status, LocalDateTime createdAt
    ) {}

    public record RecordPaymentRequest(
            @NotNull Long invoiceId,
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            @NotNull PaymentMethod paymentMethod,
            String transactionReference,
            String remarks
    ) {}

    public record PaymentResponse(
            Long id, String transactionReference, Long invoiceId, String invoiceNumber,
            Long studentId, BigDecimal amount, PaymentMethod paymentMethod,
            PaymentStatus paymentStatus, String receiptNumber, LocalDateTime paidAt
    ) {}

    public record CreateScholarshipRequest(
            @NotNull Long studentId,
            @NotNull Long academicYearId,
            @NotBlank String schemeName,
            @NotNull @DecimalMin("0.01") BigDecimal sanctionedAmount,
            ScholarshipStatus status
    ) {}

    public record RefundRequest(@NotNull Long paymentId, @NotNull @DecimalMin("0.01") BigDecimal amount, @NotBlank String reason) {}
}
