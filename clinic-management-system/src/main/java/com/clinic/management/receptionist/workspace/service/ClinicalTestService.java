package com.clinic.management.receptionist.workspace.service;

import com.clinic.management.receptionist.workspace.common.BusinessRuleException;
import com.clinic.management.receptionist.workspace.dto.ReceptionViews.TestRow;
import com.clinic.management.receptionist.workspace.dto.TestResultForm;
import com.clinic.management.receptionist.workspace.dto.TestTypeForm;
import com.clinic.management.receptionist.workspace.entity.*;
import com.clinic.management.receptionist.workspace.repository.RcptBillRepository;
import com.clinic.management.receptionist.workspace.repository.RcptClinicalTestTypeRepository;
import com.clinic.management.receptionist.workspace.repository.MedicalRecordTestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Receptionist side of Clinical Test Management.
 * 5.1 test types: add / view / update (name, description, price) / activate-deactivate.
 * 5.2 test results: view tests ordered by doctors and record or correct the RESULT only. The receptionist never
 * orders, cancels or interprets tests.
 */
@Service
public class ClinicalTestService {

    private final RcptClinicalTestTypeRepository typeRepository;
    private final MedicalRecordTestRepository testRepository;
    private final RcptBillRepository billRepository;

    public ClinicalTestService(RcptClinicalTestTypeRepository typeRepository, MedicalRecordTestRepository testRepository,
                               RcptBillRepository billRepository) {
        this.typeRepository = typeRepository;
        this.testRepository = testRepository;
        this.billRepository = billRepository;
    }

    // ---------------------------------------------------------------- 5.1 test types

    @Transactional(readOnly = true)
    public List<RcptClinicalTestType> searchTypes(String keyword, String status) {
        int filter = "active".equalsIgnoreCase(status) ? 1 : "inactive".equalsIgnoreCase(status) ? 2 : 0;
        return typeRepository.search(keyword == null ? "" : keyword.trim(), filter);
    }

    @Transactional(readOnly = true)
    public RcptClinicalTestType getType(Long id) {
        return typeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Test type not found."));
    }

    public TestTypeForm toForm(RcptClinicalTestType t) {
        TestTypeForm f = new TestTypeForm();
        f.setTestName(t.getTestName());
        f.setDescription(t.getDescription());
        f.setStandardPrice(t.getStandardPrice());
        return f;
    }

    @Transactional
    public RcptClinicalTestType createType(TestTypeForm form) {
        String name = form.getTestName().trim();
        if (typeRepository.existsByTestNameIgnoreCase(name)) {
            throw new BusinessRuleException("testName", "A test type with this name already exists.");
        }
        RcptClinicalTestType t = new RcptClinicalTestType();
        apply(t, form);
        t.setActive(true);
        return typeRepository.save(t);
    }

    @Transactional
    public RcptClinicalTestType updateType(Long id, TestTypeForm form) {
        RcptClinicalTestType t = getType(id);
        if (typeRepository.existsByTestNameIgnoreCaseAndIdNot(form.getTestName().trim(), id)) {
            throw new BusinessRuleException("testName", "Another test type already has this name.");
        }
        apply(t, form); // price changes only affect tests requested later: requested tests keep their own unit_price
        return typeRepository.save(t);
    }

    @Transactional
    public void setTypeActive(Long id, boolean active) {
        RcptClinicalTestType t = getType(id);
        if (t.isActive() == active) {
            throw new BusinessRuleException("This test type is already " + (active ? "active." : "inactive."));
        }
        t.setActive(active);
        typeRepository.save(t);
    }

    private void apply(RcptClinicalTestType t, TestTypeForm f) {
        t.setTestName(f.getTestName().trim());
        t.setDescription(f.getDescription() == null || f.getDescription().isBlank() ? null : f.getDescription().trim());
        t.setStandardPrice(f.getStandardPrice());
    }

    // ---------------------------------------------------------------- 5.2 results

    @Transactional(readOnly = true)
    public List<TestRow> searchTests(Long medicalRecordId, Long testTypeId, String status) {
        boolean all = status == null || status.isBlank() || "ALL".equalsIgnoreCase(status);
        TestStatus st = null;
        if (!all) {
            try {
                st = TestStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new BusinessRuleException("Unknown status: " + status);
            }
        }
        List<MedicalRecordTest> list = testRepository.search(medicalRecordId == null ? 0 : medicalRecordId,
                testTypeId == null ? 0 : testTypeId, all, all ? TestStatus.REQUESTED : st);
        Map<Long, String> names = new HashMap<>();
        return list.stream().map(t -> new TestRow(t, names.computeIfAbsent(t.getClinicalTestTypeId(),
                id -> typeRepository.findById(id).map(RcptClinicalTestType::getTestName).orElse("Test type #" + id)))).toList();
    }

    @Transactional(readOnly = true)
    public MedicalRecordTest getTest(Long id) {
        return testRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Clinical test not found."));
    }

    @Transactional(readOnly = true)
    public String testName(Long typeId) {
        return typeRepository.findById(typeId).map(RcptClinicalTestType::getTestName).orElse("Test type #" + typeId);
    }

    @Transactional(readOnly = true)
    public long countByStatus(TestStatus s) {
        return testRepository.countByStatus(s);
    }

    /** True when the result may be entered or corrected. */
    @Transactional(readOnly = true)
    public String whyNotEditable(MedicalRecordTest t) {
        if (t.getStatus() == TestStatus.CANCELLED) {
            return "This test was cancelled by the doctor, so no result can be recorded.";
        }
        if (t.getStatus() == TestStatus.COMPLETED && billRepository.existsPaidBillWithTest(t.getId())) {
            return "This result is already on a PAID bill and can no longer be corrected.";
        }
        return null;
    }

    /** Records the first result (REQUESTED -> COMPLETED) or corrects an existing one. */
    @Transactional
    public MedicalRecordTest saveResult(Long id, TestResultForm form, Long receptionistId) {
        MedicalRecordTest t = getTest(id);
        String blocked = whyNotEditable(t);
        if (blocked != null) {
            throw new BusinessRuleException(blocked);
        }
        t.setTestResult(form.getTestResult().trim());
        t.setRecordedByReceptionistId(receptionistId);
        t.setStatus(TestStatus.COMPLETED);
        t.setCompletedAt(LocalDateTime.now());
        return testRepository.save(t);
    }
}
