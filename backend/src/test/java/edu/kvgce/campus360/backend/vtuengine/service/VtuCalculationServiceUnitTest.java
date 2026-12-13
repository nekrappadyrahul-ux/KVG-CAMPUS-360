package edu.kvgce.campus360.backend.vtuengine.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.kvgce.campus360.backend.academics.entity.PercentageFormulaType;
import edu.kvgce.campus360.backend.academics.entity.SchemeVersion;
import edu.kvgce.campus360.backend.academics.entity.VerificationStatus;
import edu.kvgce.campus360.backend.academics.repository.SchemeVersionRepository;
import edu.kvgce.campus360.backend.academics.repository.SubjectCreditRepository;
import edu.kvgce.campus360.backend.academics.repository.SubjectRepository;
import edu.kvgce.campus360.backend.assessment.entity.GradeScale;
import edu.kvgce.campus360.backend.assessment.repository.CgpaRecordRepository;
import edu.kvgce.campus360.backend.assessment.repository.GradeRepository;
import edu.kvgce.campus360.backend.assessment.repository.GradeScaleRepository;
import edu.kvgce.campus360.backend.assessment.repository.ResultRepository;
import edu.kvgce.campus360.backend.assessment.repository.SgpaRecordRepository;
import edu.kvgce.campus360.backend.audit.service.AuditService;
import edu.kvgce.campus360.backend.institution.repository.SemesterRepository;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import edu.kvgce.campus360.backend.student.service.StudentService;
import edu.kvgce.campus360.backend.vtuengine.dto.VtuEngineDtos.SgpaCalculationResponse;
import edu.kvgce.campus360.backend.vtuengine.dto.VtuEngineDtos.SimulatorCalculationRequest;
import edu.kvgce.campus360.backend.vtuengine.dto.VtuEngineDtos.SimulatorSubjectInput;
import edu.kvgce.campus360.backend.vtuengine.repository.BacklogRecordRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class VtuCalculationServiceUnitTest {

    private SchemeVersionRepository schemeVersionRepository;
    private GradeScaleRepository gradeScaleRepository;
    private VtuCalculationService service;

    @BeforeEach
    void setUp() {
        schemeVersionRepository = mock(SchemeVersionRepository.class);
        gradeScaleRepository = mock(GradeScaleRepository.class);
        service = new VtuCalculationService(
                mock(StudentService.class),
                mock(SemesterRepository.class),
                mock(SubjectRepository.class),
                schemeVersionRepository,
                mock(SubjectCreditRepository.class),
                gradeScaleRepository,
                mock(GradeRepository.class),
                mock(SgpaRecordRepository.class),
                mock(CgpaRecordRepository.class),
                mock(ResultRepository.class),
                mock(BacklogRecordRepository.class),
                mock(ScopeSecurityService.class),
                mock(AuditService.class),
                new ObjectMapper()
        );
    }

    @Test
    void shouldConvertCgpaToPercentageBySchemeFormula() {
        BigDecimal cgpa = new BigDecimal("8.50");
        assertThat(service.convertCgpaToPercentage(cgpa, PercentageFormulaType.CGPA_TIMES_10))
                .isEqualByComparingTo("85.00");
        assertThat(service.convertCgpaToPercentage(cgpa, PercentageFormulaType.CGPA_MINUS_0_75_TIMES_10))
                .isEqualByComparingTo("77.50");
        assertThat(service.convertCgpaToPercentage(new BigDecimal("0.50"), PercentageFormulaType.CGPA_MINUS_0_75_TIMES_10))
                .isEqualByComparingTo("0.00");
    }

    @Test
    void shouldExcludeZeroCreditCoursesAndRespectFailedDenominatorFlag() {
        SchemeVersion sv = new SchemeVersion();
        sv.setVerificationStatus(VerificationStatus.VERIFIED);
        sv.setIncludeFailedInSgpaDenominator(true);
        when(schemeVersionRepository.findById(10L)).thenReturn(Optional.of(sv));

        GradeScale gO = scale("O", "90", "100", "10", true);
        GradeScale gF = scale("F", "0", "39.99", "0", false);
        when(gradeScaleRepository.findBySchemeVersionIdOrderByMinPercentDesc(10L))
                .thenReturn(List.of(gO, gF));

        SimulatorCalculationRequest req = new SimulatorCalculationRequest(10L, List.of(
                new SimulatorSubjectInput("BCS301", new BigDecimal("4.00"), false, new BigDecimal("92.00"), true),
                new SimulatorSubjectInput("BCS302", new BigDecimal("3.00"), false, new BigDecimal("30.00"), false),
                new SimulatorSubjectInput("BNS359", new BigDecimal("0.00"), true, new BigDecimal("95.00"), true)
        ));

        SgpaCalculationResponse res = service.simulateCalculation(req);
        // (4*10 + 3*0) / (4 + 3) = 40 / 7 = 5.71; zero-credit excluded
        assertThat(res.applicableCreditsSum()).isEqualByComparingTo("7.00");
        assertThat(res.creditsEarned()).isEqualByComparingTo("4.00");
        assertThat(res.sgpa()).isEqualByComparingTo("5.71");

        sv.setIncludeFailedInSgpaDenominator(false);
        SgpaCalculationResponse resExcl = service.simulateCalculation(req);
        assertThat(resExcl.applicableCreditsSum()).isEqualByComparingTo("4.00");
        assertThat(resExcl.sgpa()).isEqualByComparingTo("10.00");
    }

    private GradeScale scale(String letter, String min, String max, String gp, boolean pass) {
        GradeScale gs = new GradeScale();
        gs.setGradeLetter(letter);
        gs.setMinPercent(new BigDecimal(min));
        gs.setMaxPercent(new BigDecimal(max));
        gs.setGradePoint(new BigDecimal(gp));
        gs.setPass(pass);
        return gs;
    }
}
