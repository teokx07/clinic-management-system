package com.clinic.management.receptionist.workspace.service;

import com.clinic.management.billing.repository.BillItemRepository;
import com.clinic.management.branch.entity.Branch;
import com.clinic.management.clinicaltest.entity.ClinicalTestType;
import com.clinic.management.clinicaltest.entity.OrderedTest;
import com.clinic.management.clinicaltest.entity.TestResultHistory;
import com.clinic.management.clinicaltest.repository.ClinicalTestTypeRepository;
import com.clinic.management.clinicaltest.repository.OrderedTestRepository;
import com.clinic.management.clinicaltest.repository.TestResultHistoryRepository;
import com.clinic.management.common.enums.BillStatus;
import com.clinic.management.common.enums.ClinicalTestStatus;
import com.clinic.management.receptionist.entity.Receptionist;
import com.clinic.management.receptionist.repository.ReceptionistRepository;
import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.dto.ReceptionViews.TestRow;
import com.clinic.management.receptionist.workspace.dto.TestResultForm;
import com.clinic.management.receptionist.workspace.dto.TestTypeForm;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

/**
 * Receptionist side of Clinical Test Management (integrated with main clinicaltest entities).
 * 5.1 test types: add / view / update (name, description, price) / activate-deactivate within the receptionist's branch.
 * 5.2 test results: view tests ordered by doctors and record or correct the RESULT only, logging edits to TestResultHistory.
 */
@Service
public class ClinicalTestService {

    private final ClinicalTestTypeRepository typeRepository;
    private final OrderedTestRepository testRepository;
    private final TestResultHistoryRepository historyRepository;
    private final ReceptionistRepository receptionistRepository;
    private final BillItemRepository billItemRepository;

    public ClinicalTestService(ClinicalTestTypeRepository typeRepository,
                               OrderedTestRepository testRepository,
                               TestResultHistoryRepository historyRepository,
                               ReceptionistRepository receptionistRepository,
                               BillItemRepository billItemRepository) {
        this.typeRepository = typeRepository;
        this.testRepository = testRepository;
        this.historyRepository = historyRepository;
        this.receptionistRepository = receptionistRepository;
        this.billItemRepository = billItemRepository;
    }

    // ---------------------------------------------------------------- 5.1 test types

    @Transactional(readOnly = true)
    public List<ClinicalTestType> searchTypes(String keyword, String status, Long userAccountId) {
        Branch branch = requireReceptionist(userAccountId).getBranch();
        String kw = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        boolean activeOnly = "active".equalsIgnoreCase(status);
        boolean inactiveOnly = "inactive".equalsIgnoreCase(status);

        return typeRepository.findAllByBranchBranchIdOrderByTestNameAsc(branch.getBranchId()).stream()
                .filter(t -> !activeOnly || t.isActive())
                .filter(t -> !inactiveOnly || !t.isActive())
                .filter(t -> kw.isEmpty()
                        || (t.getTestName() != null && t.getTestName().toLowerCase(Locale.ROOT).contains(kw))
                        || String.valueOf(t.getClinicalTestTypeId()).equals(kw))
                .toList();
    }

    @Transactional(readOnly = true)
    public ClinicalTestType getType(Long id, Long userAccountId) {
        Branch branch = requireReceptionist(userAccountId).getBranch();
        return typeRepository.findByClinicalTestTypeIdAndBranch(id, branch)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Test type not found."));
    }

    public TestTypeForm toForm(ClinicalTestType t) {
        TestTypeForm f = new TestTypeForm();
        f.setTestName(t.getTestName());
        f.setDescription(t.getDescription());
        f.setStandardPrice(t.getStandardPrice());
        return f;
    }

    @Transactional
    public ClinicalTestType createType(TestTypeForm form, Long userAccountId) {
        Branch branch = requireReceptionist(userAccountId).getBranch();
        String name = form.getTestName().trim();
        if (typeRepository.existsByBranchAndTestNameIgnoreCase(branch, name)) {
            throw new BusinessRuleException("testName", "A test type with this name already exists in your branch.");
        }
        ClinicalTestType t = new ClinicalTestType();
        t.setBranch(branch);
        apply(t, form);
        t.setActive(true);
        return typeRepository.save(t);
    }

    @Transactional
    public ClinicalTestType updateType(Long id, TestTypeForm form, Long userAccountId) {
        Branch branch = requireReceptionist(userAccountId).getBranch();
        ClinicalTestType t = getType(id, userAccountId);
        String name = form.getTestName().trim();
        if (typeRepository.existsByBranchAndTestNameIgnoreCaseAndClinicalTestTypeIdNot(branch, name, id)) {
            throw new BusinessRuleException("testName", "Another test type in your branch already has this name.");
        }
        apply(t, form);
        return typeRepository.save(t);
    }

    @Transactional
    public void setTypeActive(Long id, boolean active, Long userAccountId) {
        ClinicalTestType t = getType(id, userAccountId);
        if (t.isActive() == active) {
            throw new BusinessRuleException("This test type is already " + (active ? "active." : "inactive."));
        }
        t.setActive(active);
        typeRepository.save(t);
    }

    private void apply(ClinicalTestType t, TestTypeForm f) {
        t.setTestName(f.getTestName().trim());
        t.setDescription(f.getDescription() == null || f.getDescription().isBlank() ? null : f.getDescription().trim());
        t.setStandardPrice(f.getStandardPrice());
    }

    // ---------------------------------------------------------------- 5.2 results

    @Transactional(readOnly = true)
    public List<TestRow> searchTests(Long medicalRecordId, Long testTypeId, String status, Long userAccountId) {
        Branch branch = requireReceptionist(userAccountId).getBranch();
        boolean all = status == null || status.isBlank() || "ALL".equalsIgnoreCase(status);
        ClinicalTestStatus targetStatus = null;
        if (!all) {
            try {
                targetStatus = ClinicalTestStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                throw new BusinessRuleException("Unknown status: " + status);
            }
        }
        final ClinicalTestStatus filterStatus = targetStatus;
        return testRepository.findAllByBranchBranchIdOrderByCreatedAtAsc(branch.getBranchId()).stream()
                .filter(t -> medicalRecordId == null
                        || (t.getMedicalRecord() != null && medicalRecordId.equals(t.getMedicalRecord().getMedicalRecordId())))
                .filter(t -> testTypeId == null
                        || (t.getClinicalTestType() != null && testTypeId.equals(t.getClinicalTestType().getClinicalTestTypeId())))
                .filter(t -> filterStatus == null || t.getTestStatus() == filterStatus)
                .map(t -> new TestRow(t, t.getClinicalTestType() != null
                        ? t.getClinicalTestType().getTestName()
                        : "Clinical Test #" + t.getOrderedTestId()))
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderedTest getTest(Long id, Long userAccountId) {
        Branch branch = requireReceptionist(userAccountId).getBranch();
        return testRepository.findByOrderedTestIdAndBranchBranchId(id, branch.getBranchId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Clinical test not found."));
    }

    @Transactional(readOnly = true)
    public List<TestResultHistory> getHistory(Long orderedTestId) {
        return historyRepository.findAllByOrderedTestOrderedTestIdOrderByChangedAtDesc(orderedTestId);
    }

    @Transactional(readOnly = true)
    public long countByStatus(ClinicalTestStatus status, Long userAccountId) {
        Branch branch = requireReceptionist(userAccountId).getBranch();
        return testRepository.findAllByBranchBranchIdOrderByCreatedAtAsc(branch.getBranchId()).stream()
                .filter(t -> t.getTestStatus() == status)
                .count();
    }

    @Transactional(readOnly = true)
    public String whyNotEditable(OrderedTest t) {
        if (t.getTestStatus() != ClinicalTestStatus.PENDING) {
            boolean onPaidBill = billItemRepository.findAll().stream()
                    .anyMatch(item -> item.getOrderedTest() != null
                            && t.getOrderedTestId().equals(item.getOrderedTest().getOrderedTestId())
                            && item.getBill() != null
                            && item.getBill().getPaymentStatus() == BillStatus.PAID);
            if (onPaidBill) {
                return "This result is already on a PAID bill and can no longer be corrected.";
            }
        }
        return null;
    }

    @Transactional
    public OrderedTest saveResult(Long id, TestResultForm form, Long userAccountId) {
        Receptionist receptionist = requireReceptionist(userAccountId);
        OrderedTest t = getTest(id, userAccountId);
        String blocked = whyNotEditable(t);
        if (blocked != null) {
            throw new BusinessRuleException(blocked);
        }

        boolean isCorrection = t.getTestStatus() != ClinicalTestStatus.PENDING && t.getResultValue() != null;
        if (isCorrection) {
            String reason = form.getChangeReason() == null ? "" : form.getChangeReason().trim();
            if (reason.isEmpty()) {
                throw new BusinessRuleException("changeReason",
                        "Please enter a reason for correcting an existing test result.");
            }
            TestResultHistory history = new TestResultHistory();
            history.setOrderedTest(t);
            history.setBranch(t.getBranch());
            history.setPreviousResultValue(t.getResultValue());
            history.setPreviousResultNotes(t.getResultNotes());
            history.setPreviousTestStatus(t.getTestStatus());
            history.setPreviousRecordedByReceptionist(t.getRecordedByReceptionist());
            history.setPreviousReviewedByDoctor(t.getReviewedByDoctor());
            history.setChangedByReceptionist(receptionist);
            history.setChangeReason(reason);
            history.setPreviousRecordedAt(t.getRecordedAt());
            history.setPreviousReviewedAt(t.getReviewedAt());
            historyRepository.save(history);

            // Reset doctor review if result was amended after review
            t.setReviewedByDoctor(null);
            t.setReviewedAt(null);
        }

        t.setResultValue(form.getTestResult().trim());
        t.setResultNotes(form.getResultNotes() == null || form.getResultNotes().isBlank()
                ? null : form.getResultNotes().trim());
        t.setRecordedByReceptionist(receptionist);
        t.setRecordedAt(LocalDateTime.now());
        t.setTestStatus(ClinicalTestStatus.RECORDED);
        return testRepository.save(t);
    }

    private Receptionist requireReceptionist(Long userAccountId) {
        if (userAccountId == null) {
            throw new BusinessRuleException("Missing logged-in receptionist account.");
        }
        Receptionist receptionist = receptionistRepository
                .findByUserAccountUserAccountId(userAccountId)
                .orElseThrow(() -> new BusinessRuleException("Receptionist profile not found."));
        if (!receptionist.isActive()) {
            throw new BusinessRuleException("Your receptionist profile is inactive.");
        }
        if (receptionist.getBranch() == null) {
            throw new BusinessRuleException("Your receptionist profile is not assigned to a branch.");
        }
        return receptionist;
    }
}
