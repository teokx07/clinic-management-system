
package com.clinic.management.clinicaltest.service;

import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.appointment.entity.Appointment;
import com.clinic.management.appointment.repository.AppointmentRepository;
import com.clinic.management.branch.entity.Branch;
import com.clinic.management.clinicaltest.dto.CorrectClinicalTestResultRequest;
import com.clinic.management.clinicaltest.dto.OrderClinicalTestsRequest;
import com.clinic.management.clinicaltest.dto.OrderedClinicalTestResponse;
import com.clinic.management.clinicaltest.dto.RecordClinicalTestResultRequest;
import com.clinic.management.clinicaltest.dto.TestResultHistoryResponse;
import com.clinic.management.clinicaltest.entity.ClinicalTestType;
import com.clinic.management.clinicaltest.entity.OrderedTest;
import com.clinic.management.clinicaltest.entity.TestResultHistory;
import com.clinic.management.clinicaltest.repository.ClinicalTestTypeRepository;
import com.clinic.management.clinicaltest.repository.OrderedTestRepository;
import com.clinic.management.clinicaltest.repository.TestResultHistoryRepository;
import com.clinic.management.common.enums.AppointmentStatus;
import com.clinic.management.common.enums.ClinicalTestStatus;
import com.clinic.management.common.enums.UserRole;
import com.clinic.management.doctor.entity.Doctor;
import com.clinic.management.doctor.repository.DoctorRepository;
import com.clinic.management.receptionist.entity.Receptionist;
import com.clinic.management.receptionist.repository.ReceptionistRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class OrderedTestService {

    private final OrderedTestRepository orderedTestRepository;
    private final TestResultHistoryRepository testResultHistoryRepository;
    private final ClinicalTestTypeRepository clinicalTestTypeRepository;
    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final ReceptionistRepository receptionistRepository;

    public OrderedTestService(
            OrderedTestRepository orderedTestRepository,
            TestResultHistoryRepository testResultHistoryRepository,
            ClinicalTestTypeRepository clinicalTestTypeRepository,
            AppointmentRepository appointmentRepository,
            DoctorRepository doctorRepository,
            ReceptionistRepository receptionistRepository
    ) {
        this.orderedTestRepository = orderedTestRepository;
        this.testResultHistoryRepository = testResultHistoryRepository;
        this.clinicalTestTypeRepository = clinicalTestTypeRepository;
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.receptionistRepository = receptionistRepository;
    }

    // =========================================================
    // ORDER CLINICAL TESTS
    // =========================================================

    public List<OrderedClinicalTestResponse> orderClinicalTests(
            Long appointmentId,
            OrderClinicalTestsRequest request,
            UserAccount actor
    ) {
        Doctor doctor = getActiveDoctor(actor);

        if (request == null
                || request.clinicalTestTypeIds() == null
                || request.clinicalTestTypeIds().isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one clinical test must be selected."
            );
        }

        List<Long> testTypeIds = request.clinicalTestTypeIds();

        if (testTypeIds.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new IllegalArgumentException(
                    "Clinical test IDs must be valid."
            );
        }

        Set<Long> uniqueIds = new HashSet<>(testTypeIds);

        if (uniqueIds.size() != testTypeIds.size()) {
            throw new IllegalArgumentException(
                    "Duplicate clinical tests are not allowed."
            );
        }

        Appointment appointment = getAppointment(appointmentId);

        if (!appointment.getDoctor().getDoctorId()
                .equals(doctor.getDoctorId())) {
            throw new IllegalArgumentException(
                    "Doctors can only order tests for their own appointments."
            );
        }

        if (appointment.getStatus() != AppointmentStatus.CONFIRMED
                && appointment.getStatus()
                != AppointmentStatus.AWAITING_TEST_RESULTS) {
            throw new IllegalArgumentException(
                    "Clinical tests cannot be ordered for this appointment status."
            );
        }

        Branch branch = appointment.getBranch();

        List<OrderedTest> existingTests =
                orderedTestRepository
                        .findAllByAppointmentAppointmentIdOrderByCreatedAtAsc(
                                appointmentId
                        );

        Set<Long> existingTypeIds = new HashSet<>();

        for (OrderedTest existing : existingTests) {
            existingTypeIds.add(
                    existing.getClinicalTestType().getClinicalTestTypeId()
            );
        }

        for (Long testTypeId : testTypeIds) {
            if (existingTypeIds.contains(testTypeId)) {
                throw new IllegalArgumentException(
                        "A selected clinical test has already been ordered "
                                + "for this appointment."
                );
            }
        }

        List<OrderedTest> savedTests = testTypeIds.stream()
                .map(testTypeId -> {
                    ClinicalTestType testType =
                            clinicalTestTypeRepository
                                    .findByClinicalTestTypeIdAndBranch(
                                            testTypeId,
                                            branch
                                    )
                                    .filter(ClinicalTestType::isActive)
                                    .orElseThrow(() ->
                                            new EntityNotFoundException(
                                                    "An active clinical test "
                                                            + "was not found "
                                                            + "at this Branch."
                                            )
                                    );

                    OrderedTest orderedTest = new OrderedTest();

                    orderedTest.setAppointment(appointment);
                    orderedTest.setBranch(branch);
                    orderedTest.setClinicalTestType(testType);
                    orderedTest.setOrderedByDoctor(doctor);
                    orderedTest.setTestStatus(ClinicalTestStatus.PENDING);

                    return orderedTestRepository.save(orderedTest);
                })
                .toList();

        return savedTests.stream()
                .map(this::toOrderedTestResponse)
                .toList();
    }

    // =========================================================
    // GET APPOINTMENT TESTS
    // =========================================================

    @Transactional(readOnly = true)
    public List<OrderedClinicalTestResponse> getAppointmentTests(
            Long appointmentId,
            UserAccount actor
    ) {
        Appointment appointment = getAppointment(appointmentId);

        validateClinicalTestAccess(appointment, actor);

        return orderedTestRepository
                .findAllByAppointmentAppointmentIdOrderByCreatedAtAsc(
                        appointmentId
                )
                .stream()
                .map(this::toOrderedTestResponse)
                .toList();
    }

    // =========================================================
    // RECORD TEST RESULT
    // =========================================================

    public OrderedClinicalTestResponse recordTestResult(
            Long orderedTestId,
            RecordClinicalTestResultRequest request,
            UserAccount actor
    ) {
        Receptionist receptionist = getActiveReceptionist(actor);

        validateResultRequest(
                request != null ? request.resultValue() : null
        );

        OrderedTest orderedTest = getBranchOrderedTest(
                orderedTestId,
                receptionist.getBranch()
        );

        if (orderedTest.getTestStatus() != ClinicalTestStatus.PENDING) {
            throw new IllegalArgumentException(
                    "Only pending clinical tests can have results recorded."
            );
        }

        orderedTest.setResultValue(request.resultValue().trim());
        orderedTest.setResultNotes(normalizeText(request.resultNotes()));
        orderedTest.setRecordedByReceptionist(receptionist);
        orderedTest.setRecordedAt(LocalDateTime.now());
        orderedTest.setTestStatus(ClinicalTestStatus.RECORDED);

        OrderedTest savedTest = orderedTestRepository.save(orderedTest);

        return toOrderedTestResponse(savedTest);
    }

    // =========================================================
    // CORRECT TEST RESULT
    // =========================================================

    public OrderedClinicalTestResponse correctTestResult(
            Long orderedTestId,
            CorrectClinicalTestResultRequest request,
            UserAccount actor
    ) {
        Receptionist receptionist = getActiveReceptionist(actor);

        if (request == null) {
            throw new IllegalArgumentException(
                    "Correction details are required."
            );
        }

        validateResultRequest(request.resultValue());

        if (request.changeReason() == null
                || request.changeReason().isBlank()) {
            throw new IllegalArgumentException(
                    "A correction reason is required."
            );
        }

        String changeReason = request.changeReason().trim();

        if (changeReason.length() > 500) {
            throw new IllegalArgumentException(
                    "The correction reason cannot exceed 500 characters."
            );
        }

        OrderedTest orderedTest = getBranchOrderedTest(
                orderedTestId,
                receptionist.getBranch()
        );

        if (orderedTest.getTestStatus() != ClinicalTestStatus.RECORDED
                && orderedTest.getTestStatus()
                != ClinicalTestStatus.REVIEWED) {
            throw new IllegalArgumentException(
                    "Only recorded or reviewed results can be corrected."
            );
        }

        TestResultHistory history = new TestResultHistory();

        history.setOrderedTest(orderedTest);
        history.setBranch(orderedTest.getBranch());
        history.setPreviousResultValue(orderedTest.getResultValue());
        history.setPreviousResultNotes(orderedTest.getResultNotes());
        history.setPreviousTestStatus(orderedTest.getTestStatus());
        history.setPreviousRecordedByReceptionist(
                orderedTest.getRecordedByReceptionist()
        );
        history.setPreviousReviewedByDoctor(
                orderedTest.getReviewedByDoctor()
        );
        history.setPreviousRecordedAt(orderedTest.getRecordedAt());
        history.setPreviousReviewedAt(orderedTest.getReviewedAt());
        history.setChangedByReceptionist(receptionist);
        history.setChangeReason(changeReason);

        testResultHistoryRepository.save(history);

        orderedTest.setResultValue(request.resultValue().trim());
        orderedTest.setResultNotes(normalizeText(request.resultNotes()));
        orderedTest.setRecordedByReceptionist(receptionist);
        orderedTest.setRecordedAt(LocalDateTime.now());

        // A corrected result must be reviewed again by a Doctor.
        orderedTest.setReviewedByDoctor(null);
        orderedTest.setReviewedAt(null);
        orderedTest.setTestStatus(ClinicalTestStatus.RECORDED);

        OrderedTest savedTest = orderedTestRepository.save(orderedTest);

        return toOrderedTestResponse(savedTest);
    }

    // =========================================================
    // DOCTOR REVIEW
    // =========================================================

    public OrderedClinicalTestResponse reviewTestResult(
            Long orderedTestId,
            UserAccount actor
    ) {
        Doctor doctor = getActiveDoctor(actor);

        OrderedTest orderedTest = orderedTestRepository
                .findByOrderedTestIdAndBranchBranchId(
                        orderedTestId,
                        doctor.getBranch().getBranchId()
                )
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Ordered clinical test not found."
                        )
                );

        if (!orderedTest.getAppointment().getDoctor().getDoctorId()
                .equals(doctor.getDoctorId())) {
            throw new IllegalArgumentException(
                    "Doctors can only review results for their own appointments."
            );
        }

        if (orderedTest.getTestStatus() != ClinicalTestStatus.RECORDED) {
            throw new IllegalArgumentException(
                    "Only recorded test results can be reviewed."
            );
        }

        orderedTest.setReviewedByDoctor(doctor);
        orderedTest.setReviewedAt(LocalDateTime.now());
        orderedTest.setTestStatus(ClinicalTestStatus.REVIEWED);

        OrderedTest savedTest = orderedTestRepository.save(orderedTest);

        return toOrderedTestResponse(savedTest);
    }

    // =========================================================
    // TEST RESULT HISTORY
    // =========================================================

    @Transactional(readOnly = true)
    public List<TestResultHistoryResponse> getTestResultHistory(
            Long orderedTestId,
            UserAccount actor
    ) {
        OrderedTest orderedTest = orderedTestRepository.findById(orderedTestId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Ordered clinical test not found."
                        )
                );

        validateClinicalTestAccess(orderedTest.getAppointment(), actor);

        return testResultHistoryRepository
                .findAllByOrderedTestOrderedTestIdOrderByChangedAtDesc(
                        orderedTestId
                )
                .stream()
                .map(this::toHistoryResponse)
                .toList();
    }

    // =========================================================
    // ACTOR VALIDATION
    // =========================================================

    private Doctor getActiveDoctor(UserAccount actor) {
        validateActor(actor, UserRole.DOCTOR);

        Doctor doctor = doctorRepository
                .findByUserAccountUserAccountId(actor.getUserAccountId())
                .filter(Doctor::isActive)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "No active Doctor profile is linked to this account."
                        )
                );

        if (doctor.getBranch() == null
                || !doctor.getBranch().isActive()) {
            throw new IllegalArgumentException(
                    "The Doctor's assigned Branch is inactive."
            );
        }

        return doctor;
    }

    private Receptionist getActiveReceptionist(UserAccount actor) {
        validateActor(actor, UserRole.RECEPTIONIST);

        Receptionist receptionist = receptionistRepository
                .findByUserAccountUserAccountId(actor.getUserAccountId())
                .filter(Receptionist::isActive)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "No active Receptionist profile is linked "
                                        + "to this account."
                        )
                );

        if (receptionist.getBranch() == null
                || !receptionist.getBranch().isActive()) {
            throw new IllegalArgumentException(
                    "The Receptionist's assigned Branch is inactive."
            );
        }

        return receptionist;
    }

    private void validateActor(
            UserAccount actor,
            UserRole requiredRole
    ) {
        if (actor == null || !actor.isActive()
                || actor.getRole() != requiredRole) {
            throw new IllegalArgumentException(
                    "This operation is not permitted for your account."
            );
        }
    }

    private void validateClinicalTestAccess(
            Appointment appointment,
            UserAccount actor
    ) {
        if (actor == null || !actor.isActive()) {
            throw new IllegalArgumentException(
                    "An active authenticated account is required."
            );
        }

        if (actor.getRole() == UserRole.DOCTOR) {
            Doctor doctor = getActiveDoctor(actor);

            if (!appointment.getDoctor().getDoctorId()
                    .equals(doctor.getDoctorId())) {
                throw new IllegalArgumentException(
                        "Doctors can only access tests for their own appointments."
                );
            }

        } else if (actor.getRole() == UserRole.RECEPTIONIST) {
            Receptionist receptionist = getActiveReceptionist(actor);

            if (!appointment.getBranch().getBranchId()
                    .equals(receptionist.getBranch().getBranchId())) {
                throw new IllegalArgumentException(
                        "Receptionists can only access tests "
                                + "at their assigned Branch."
                );
            }

        } else {
            throw new IllegalArgumentException(
                    "Patients cannot access clinical test records "
                            + "through this operation."
            );
        }
    }

    // =========================================================
    // ENTITY LOOKUPS
    // =========================================================

    private Appointment getAppointment(Long appointmentId) {
        if (appointmentId == null || appointmentId <= 0) {
            throw new IllegalArgumentException(
                    "A valid appointment ID is required."
            );
        }

        return appointmentRepository.findById(appointmentId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Appointment not found."
                        )
                );
    }

    private OrderedTest getBranchOrderedTest(
            Long orderedTestId,
            Branch branch
    ) {
        return orderedTestRepository
                .findByOrderedTestIdAndBranchBranchId(
                        orderedTestId,
                        branch.getBranchId()
                )
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Ordered clinical test not found "
                                        + "at your assigned Branch."
                        )
                );
    }

    // =========================================================
    // VALIDATION HELPERS
    // =========================================================

    private void validateResultRequest(String resultValue) {
        if (resultValue == null || resultValue.isBlank()) {
            throw new IllegalArgumentException(
                    "A test result value is required."
            );
        }

        if (resultValue.trim().length() > 5000) {
            throw new IllegalArgumentException(
                    "The test result value is too long."
            );
        }
    }

    private String normalizeText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        String normalized = value.trim();

        if (normalized.length() > 5000) {
            throw new IllegalArgumentException(
                    "The supplied text is too long."
            );
        }

        return normalized;
    }

    // =========================================================
    // RESPONSE MAPPING
    // =========================================================

    private OrderedClinicalTestResponse toOrderedTestResponse(
            OrderedTest orderedTest
    ) {
        Appointment appointment = orderedTest.getAppointment();
        ClinicalTestType testType = orderedTest.getClinicalTestType();

        Doctor orderedBy = orderedTest.getOrderedByDoctor();
        Receptionist recordedBy =
                orderedTest.getRecordedByReceptionist();
        Doctor reviewedBy = orderedTest.getReviewedByDoctor();

        return new OrderedClinicalTestResponse(
                orderedTest.getOrderedTestId(),
                appointment.getAppointmentId(),
                testType.getClinicalTestTypeId(),
                testType.getTestName(),
                orderedTest.getTestStatus(),
                orderedTest.getResultValue(),
                orderedTest.getResultNotes(),
                orderedBy != null ? orderedBy.getFullName() : null,
                recordedBy != null ? recordedBy.getFullName() : null,
                orderedTest.getRecordedAt(),
                reviewedBy != null ? reviewedBy.getFullName() : null,
                orderedTest.getReviewedAt(),
                orderedTest.getCreatedAt()
        );
    }

    private TestResultHistoryResponse toHistoryResponse(
            TestResultHistory history
    ) {
        Receptionist previousRecorder =
                history.getPreviousRecordedByReceptionist();

        Doctor previousReviewer =
                history.getPreviousReviewedByDoctor();

        Receptionist changedBy =
                history.getChangedByReceptionist();

        return new TestResultHistoryResponse(
                history.getTestResultHistoryId(),
                history.getOrderedTest().getOrderedTestId(),
                history.getPreviousResultValue(),
                history.getPreviousResultNotes(),
                history.getPreviousTestStatus(),
                previousRecorder != null
                        ? previousRecorder.getFullName()
                        : null,
                previousReviewer != null
                        ? previousReviewer.getFullName()
                        : null,
                changedBy != null ? changedBy.getFullName() : null,
                history.getChangeReason(),
                history.getPreviousRecordedAt(),
                history.getPreviousReviewedAt(),
                history.getChangedAt()
        );
    }
}
