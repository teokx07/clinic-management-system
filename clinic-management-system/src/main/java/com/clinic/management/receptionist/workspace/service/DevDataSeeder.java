package com.clinic.management.receptionist.workspace.service;

import com.clinic.management.receptionist.workspace.dto.PatientForm;
import com.clinic.management.receptionist.workspace.entity.*;
import com.clinic.management.receptionist.workspace.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * TEST DATA ONLY. Runs once at start-up when application.properties contains
 *     clinic.seed-test-data=true
 * Each part is only added when its table is still empty; existing data is never changed. Remove that line after the first run. Delete this class before final submission.
 */
@Component
@ConditionalOnProperty(name = "clinic.seed-test-data", havingValue = "true")
public class DevDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

    private final ClinicBranchRepository branchRepository;
    private final RcptDoctorRepository doctorRepository;
    private final RcptDoctorScheduleRepository scheduleRepository;
    private final RcptClinicalTestTypeRepository testTypeRepository;
    private final MedicalRecordTestRepository testRepository;
    private final MedicalInventoryRepository inventoryRepository;
    private final RcptAppointmentRepository appointmentRepository;
    private final PatientJdbcRepository patientRepository;
    private final RcptBranchOperatingHoursRepository hoursRepository;

    public DevDataSeeder(ClinicBranchRepository branchRepository, RcptDoctorRepository doctorRepository,
                         RcptDoctorScheduleRepository scheduleRepository, RcptClinicalTestTypeRepository testTypeRepository,
                         MedicalRecordTestRepository testRepository, MedicalInventoryRepository inventoryRepository,
                         RcptAppointmentRepository appointmentRepository, PatientJdbcRepository patientRepository,
                         RcptBranchOperatingHoursRepository hoursRepository) {
        this.hoursRepository = hoursRepository;
        this.branchRepository = branchRepository;
        this.doctorRepository = doctorRepository;
        this.scheduleRepository = scheduleRepository;
        this.testTypeRepository = testTypeRepository;
        this.testRepository = testRepository;
        this.inventoryRepository = inventoryRepository;
        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
    }

    @Override
    public void run(String... args) {
        try {
            seed();
        } catch (Exception ex) {
            // never stop the application because of test data: just report why it failed
            Throwable root = ex;
            while (root.getCause() != null) {
                root = root.getCause();
            }
            log.error("SEED FAILED (the application still runs). Reason: {}", root.toString());
        }
    }

    private void seed() {
        LocalDateTime now = LocalDateTime.now();
        // 0. the Receptionist module keeps its own branch / doctor tables (rcpt_*), so create one of each when empty
        if (branchRepository.findAll().isEmpty()) {
            ClinicBranch b = new ClinicBranch();
            b.setBranchCode("CLINIC123");
            b.setBranchName("Clinic123 Main Branch");
            b.setPhone("0312345678");
            b.setEmail("main@clinic123.test");
            b.setAddress("1 Jalan Klinik");
            b.setCity("Kuala Lumpur");
            b.setState("Kuala Lumpur");
            b.setPostcode("50000");
            b.setActive(true);
            b.setCreatedAt(now);
            b = branchRepository.save(b);
            for (DayOfWeek day : DayOfWeek.values()) {
                RcptBranchOperatingHours h = new RcptBranchOperatingHours();
                h.setBranch(b);
                h.setDayOfWeek(day);
                h.setOpeningTime(LocalTime.of(8, 0));
                h.setClosingTime(LocalTime.of(20, 0));
                h.setClosed(false);
                hoursRepository.save(h);
            }
            log.info("SEED: added branch {} with opening hours 08:00-20:00.", b.getBranchCode());
        }
        List<ClinicBranch> branches = branchRepository.findAll();
        Long branchId = branches.get(0).getId();
        if (doctorRepository.findAll().isEmpty()) {
            addTestDoctor(branchId, "Dr. Test Doctor", "0123456789", "General Practice", "MBBS", "50.00", "2026-01-01", now);
            log.info("SEED: added a test doctor.");
        }

        // 1. doctor schedule
        RcptDoctor doctor = doctorRepository.findAll().stream().filter(RcptDoctor::isActive).findFirst().orElse(null);
        if (doctor == null) {
            log.warn("SEED: no active doctor exists. Add a doctor first (Workbench), then restart.");
        } else {
            step("doctor schedule", () -> {
                if (scheduleRepository.findByDoctorIdOrderByDayOfWeekAscStartTimeAsc(doctor.getId()).isEmpty()) {
                    for (DayOfWeek day : List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                            DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)) {
                        schedule(doctor.getId(), day, "09:00", "17:00");
                    }
                    log.info("SEED: added Mon-Fri 09:00-17:00 schedule for {}.", doctor.getFullName());
                }
            });
        }

        // 2. clinical test types + tests "ordered by a doctor"
        step("clinical tests", () -> {
            if (testTypeRepository.count() == 0) {
                RcptClinicalTestType t1 = testType("Blood Glucose Test", "Measures the glucose level in the blood.", "25.00");
                RcptClinicalTestType t2 = testType("Urine Test", "Basic urine analysis.", "15.00");
                medicalTest(1L, t1.getId(), "25.00", TestStatus.REQUESTED, now);
                medicalTest(1L, t2.getId(), "15.00", TestStatus.REQUESTED, now);
                medicalTest(2L, t1.getId(), "25.00", TestStatus.CANCELLED, now);
                log.info("SEED: added 2 test types and 3 tests.");
            }
        });

        // 3. inventory
        step("inventory", () -> {
            if (inventoryRepository.count() == 0) {
                item(branchId, "Disposable Syringe 5 ml", "Medical Supplies", "Box", 50, 10, "12.50", LocalDate.now().plusDays(400), now);
                item(branchId, "Surgical Gloves (M)", "Medical Supplies", "Box", 4, 10, "18.00", null, now);
                item(branchId, "Paracetamol 500 mg", "Medication", "Bottle", 30, 10, "6.00", LocalDate.now().minusDays(5), now);
                item(branchId, "Antiseptic Solution", "Medication", "Bottle", 20, 5, "9.00", LocalDate.now().plusDays(15), now);
                log.info("SEED: added 4 inventory items.");
            }
        });

        // 4. a patient and a COMPLETED appointment, so a bill can be created
        if (doctor != null) {
            step("patient + completed appointment", () -> {
                boolean exists = patientRepository.emailTaken("ahmad.test@example.com", null);
                if (!exists) {
                    PatientForm pf = new PatientForm();
                    pf.setFullName("Ahmad bin Ali");
                    pf.setEmail("ahmad.test@example.com");
                    pf.setPhone("01" + String.valueOf(System.currentTimeMillis()).substring(5)); // 10 digits, unique per run
                    pf.setDateOfBirth(LocalDate.of(2000, 5, 15));
                    pf.setGender("MALE");
                    pf.setAddress("12 Jalan Merdeka");
                    Long patientId = patientRepository.insert(pf);

                    RcptAppointment a = new RcptAppointment();
                    a.setPatientId(patientId);
                    a.setDoctorId(doctor.getId());
                    a.setBranchId(doctor.getBranchId());
                    a.setCreatedByReceptionistId(1L);
                    a.setAppointmentType(AppointmentType.WALK_IN);
                    a.setVisitType(VisitType.STANDARD);
                    a.setAppointmentDate(LocalDate.now().minusDays(1));
                    a.setAppointmentTime(LocalTime.of(10, 0));
                    a.setReason("Fever and headache");
                    a.setStatus(AppointmentStatus.COMPLETED);
                    a.setCreatedAt(now);
                    a = appointmentRepository.save(a);
                    log.info("SEED: added patient #{} and COMPLETED appointment #{}.", patientId, a.getId());
                }
            });
        }
        log.info("SEED: finished.");
    }

    /** Runs one seed step; a failure is only logged so the other steps still run. */
    private void addTestDoctor(Long branchId, String name, String phone, String spec, String qual, String fee,
                        String joined, LocalDateTime now) {
        RcptDoctor d = new RcptDoctor();
        d.setBranchId(branchId);
        d.setFullName(name);
        d.setPhone(phone);
        d.setSpecialization(spec);
        d.setQualification(qual);
        d.setConsultationFee(new BigDecimal(fee));
        d.setDateJoined(LocalDate.parse(joined));
        d.setActive(true);
        d.setCreatedAt(now);
        doctorRepository.save(d);
    }

    private void step(String name, Runnable action) {
        try {
            action.run();
        } catch (Exception ex) {
            Throwable root = ex;
            while (root.getCause() != null) {
                root = root.getCause();
            }
            log.error("SEED step '{}' FAILED (skipped): {}", name, root.toString());
        }
    }

    private RcptDoctor doctor(Long branchId, String name, String phone, String spec, String qual, String fee, String joined,
                          LocalDateTime now) {
        RcptDoctor d = new RcptDoctor();
        d.setBranchId(branchId);
        d.setFullName(name);
        d.setPhone(phone);
        d.setSpecialization(spec);
        d.setQualification(qual);
        d.setConsultationFee(new BigDecimal(fee));
        d.setDateJoined(LocalDate.parse(joined));
        d.setActive(true);
        d.setCreatedAt(now);
        return doctorRepository.save(d);
    }

    private void schedule(Long doctorId, DayOfWeek day, String start, String end) {
        RcptDoctorSchedule s = new RcptDoctorSchedule();
        s.setDoctorId(doctorId);
        s.setDayOfWeek(day);
        s.setStartTime(LocalTime.parse(start));
        s.setEndTime(LocalTime.parse(end));
        s.setEffectiveFrom(LocalDate.of(2026, 1, 1));
        s.setEffectiveUntil(null);
        s.setActive(true);
        scheduleRepository.save(s);
    }

    private RcptClinicalTestType testType(String name, String description, String price) {
        RcptClinicalTestType t = new RcptClinicalTestType();
        t.setTestName(name);
        t.setDescription(description);
        t.setStandardPrice(new BigDecimal(price));
        t.setActive(true);
        return testTypeRepository.save(t);
    }

    private void medicalTest(Long recordId, Long typeId, String price, TestStatus status, LocalDateTime now) {
        MedicalRecordTest t = new MedicalRecordTest();
        t.setMedicalRecordId(recordId);
        t.setClinicalTestTypeId(typeId);
        t.setUnitPrice(new BigDecimal(price));
        t.setStatus(status);
        t.setCreatedAt(now);
        testRepository.save(t);
    }

    private void item(Long branchId, String name, String category, String unit, int qty, int reorder, String cost,
                      LocalDate expiry, LocalDateTime now) {
        MedicalInventory i = new MedicalInventory();
        i.setBranchId(branchId);
        i.setItemName(name);
        i.setItemCategory(category);
        i.setUnit(unit);
        i.setQuantityInStock(qty);
        i.setReorderLevel(reorder);
        i.setUnitCost(new BigDecimal(cost));
        i.setExpiryDate(expiry);
        i.setActive(true);
        i.setCreatedAt(now);
        i.setUpdatedAt(now);
        inventoryRepository.save(i);
    }
}
