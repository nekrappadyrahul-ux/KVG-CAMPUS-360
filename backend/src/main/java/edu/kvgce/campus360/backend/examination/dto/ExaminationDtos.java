package edu.kvgce.campus360.backend.examination.dto;

import edu.kvgce.campus360.backend.examination.entity.ExamAttendanceStatus;
import edu.kvgce.campus360.backend.examination.entity.ExamRegistrationStatus;
import edu.kvgce.campus360.backend.examination.entity.ExamRegistrationType;
import edu.kvgce.campus360.backend.examination.entity.ExamSessionStatus;
import edu.kvgce.campus360.backend.examination.entity.ExamType;
import edu.kvgce.campus360.backend.examination.entity.SessionSlot;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class ExaminationDtos {

    private ExaminationDtos() {}

    public record CreateSessionRequest(
            @NotNull Long collegeId,
            @NotNull Long academicYearId,
            @NotBlank String title,
            @NotNull ExamType examType,
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate
    ) {}

    public record SessionResponse(
            Long id, Long collegeId, Long academicYearId, String title,
            ExamType examType, LocalDate startDate, LocalDate endDate, ExamSessionStatus status
    ) {}

    public record CreateCentreRequest(@NotNull Long collegeId, @NotBlank String centreCode, @NotBlank String name) {}
    public record CreateExamRoomRequest(@NotNull Long examCentreId, @NotNull Long classroomId, @Min(1) int seatingCapacity) {}

    public record RegisterExamRequest(
            @NotNull Long examinationSessionId,
            @NotNull Long studentId,
            @NotNull Long subjectId,
            @NotNull ExamRegistrationType registrationType,
            boolean feePaid
    ) {}

    public record RegistrationResponse(
            Long id, Long sessionId, Long studentId, String studentUsn,
            Long subjectId, String subjectCode, ExamRegistrationType registrationType,
            boolean feePaid, boolean eligible, ExamRegistrationStatus status
    ) {}

    public record AllocateSeatRequest(
            @NotNull Long examinationSessionId,
            @NotNull Long examRoomId,
            @NotNull Long studentId,
            @NotBlank String seatNumber,
            @NotNull LocalDate examDate,
            @NotNull SessionSlot sessionSlot
    ) {}

    public record AssignInvigilatorRequest(
            @NotNull Long examinationSessionId,
            @NotNull Long examRoomId,
            @NotNull Long employeeId,
            @NotNull LocalDate dutyDate,
            @NotNull SessionSlot sessionSlot
    ) {}

    public record HallTicketResponse(
            Long id, Long sessionId, String sessionTitle, Long studentId, String studentUsn,
            String ticketNumber, LocalDateTime issuedAt
    ) {}

    public record ExamAttendanceRequest(
            @NotNull Long examinationSessionId,
            @NotNull Long studentId,
            @NotNull Long subjectId,
            @NotNull LocalDate examDate,
            @NotNull ExamAttendanceStatus attendanceStatus
    ) {}
}
