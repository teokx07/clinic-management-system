-- Clinic Appointment and Health Management System
-- Database: clinic_management
-- Target: MySQL 8.4+

-- Clinic Management System
-- TARGET: ONLINE DATABASE
-- WARNING: Permanently deletes all existing table data.

USE clinic_management;

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS
    account_tokens,
    appointment_history,
    appointments,
    bill_items,
    bills,
    branch_operating_hours,
    branches,
    clinical_test_types,
    dispensing_records,
    doctor_schedules,
    doctors,
    medical_inventory,
    medical_record_tests,
    medical_records,
    medication_inventory,
    medications,
    notifications,
    ordered_tests,
    patients,
    payments,
    prescription_items,
    prescriptions,
    receptionists,
    reschedule_requests,
    stock_movements,
    test_result_history,
    user_accounts,
    clinic_branches;

SET FOREIGN_KEY_CHECKS = 1;


-- 01. BRANCHES

CREATE TABLE branches (
                          branch_id BIGINT NOT NULL AUTO_INCREMENT,
                          branch_name VARCHAR(100) NOT NULL,
                          phone VARCHAR(20) NOT NULL,
                          email VARCHAR(254) NOT NULL,
                          address VARCHAR(255) NOT NULL,
                          city VARCHAR(100) NOT NULL,
                          state VARCHAR(100) NOT NULL,
                          postcode VARCHAR(15) NOT NULL,
                          consultation_fee DECIMAL(10,2) NOT NULL DEFAULT 0.00,
                          is_active BOOLEAN NOT NULL DEFAULT TRUE,
                          created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                          updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

                          CONSTRAINT pk_branches PRIMARY KEY (branch_id),
                          CONSTRAINT uq_branches_email UNIQUE (email),
                          CONSTRAINT uq_branches_name_city UNIQUE (branch_name, city),
                          CONSTRAINT chk_branches_active CHECK (is_active IN (0, 1))
) ENGINE=InnoDB;


-- 02. USER_ACCOUNTS

CREATE TABLE user_accounts (
                               user_account_id BIGINT NOT NULL AUTO_INCREMENT,
                               email VARCHAR(254) NOT NULL,
                               password_hash VARCHAR(255) NOT NULL,
                               role VARCHAR(20) NOT NULL,
                               is_active BOOLEAN NOT NULL DEFAULT TRUE,
                               failed_login_attempts INT NOT NULL DEFAULT 0,
                               locked_until DATETIME(6) NULL,
                               created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                               updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

                               CONSTRAINT pk_user_accounts PRIMARY KEY (user_account_id),
                               CONSTRAINT uq_user_accounts_email UNIQUE (email),
                               CONSTRAINT chk_user_accounts_role
                                   CHECK (role IN ('PATIENT', 'DOCTOR', 'RECEPTIONIST')),
                               CONSTRAINT chk_user_accounts_failed_attempts
                                   CHECK (failed_login_attempts >= 0),
                               CONSTRAINT chk_user_accounts_active CHECK (is_active IN (0, 1))
) ENGINE=InnoDB;


-- 03. PATIENTS

CREATE TABLE patients (
                          patient_id BIGINT NOT NULL AUTO_INCREMENT,
                          user_account_id BIGINT NULL,
                          full_name VARCHAR(150) NOT NULL,
                          email VARCHAR(254) NOT NULL,
                          pending_email VARCHAR(254) NULL,
                          phone VARCHAR(20) NOT NULL,
                          date_of_birth DATE NOT NULL,
                          gender VARCHAR(20) NOT NULL,
                          address VARCHAR(255) NULL,
                          email_notifications_enabled BOOLEAN NOT NULL DEFAULT TRUE,
                          is_active BOOLEAN NOT NULL DEFAULT TRUE,
                          email_verified_at DATETIME(6) NULL,
                          created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                          updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

                          CONSTRAINT pk_patients PRIMARY KEY (patient_id),
                          CONSTRAINT uq_patients_user_account UNIQUE (user_account_id),
                          CONSTRAINT uq_patients_email UNIQUE (email),
                          CONSTRAINT uq_patients_pending_email UNIQUE (pending_email),
                          CONSTRAINT uq_patients_phone UNIQUE (phone),

                          CONSTRAINT fk_patients_user_account
                              FOREIGN KEY (user_account_id)
                                  REFERENCES user_accounts (user_account_id)
                                  ON UPDATE RESTRICT ON DELETE RESTRICT,

                          CONSTRAINT chk_patients_gender
                              CHECK (gender IN ('MALE', 'FEMALE', 'OTHER', 'PREFER_NOT_TO_SAY')),
                          CONSTRAINT chk_patients_active CHECK (is_active IN (0, 1)),
                          CONSTRAINT chk_patients_email_notifications
                              CHECK (email_notifications_enabled IN (0, 1))
) ENGINE=InnoDB;


-- 04. DOCTORS

CREATE TABLE doctors (
                         doctor_id BIGINT NOT NULL AUTO_INCREMENT,
                         user_account_id BIGINT NOT NULL,
                         branch_id BIGINT NOT NULL,
                         full_name VARCHAR(150) NOT NULL,
                         phone VARCHAR(20) NOT NULL,
                         qualification VARCHAR(255) NOT NULL,
                         specialisation VARCHAR(100) NULL,
                         is_active BOOLEAN NOT NULL DEFAULT TRUE,
                         created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                         updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

                         CONSTRAINT pk_doctors PRIMARY KEY (doctor_id),
                         CONSTRAINT uq_doctors_user_account UNIQUE (user_account_id),
                         CONSTRAINT uq_doctors_id_branch UNIQUE (doctor_id, branch_id),

                         CONSTRAINT fk_doctors_user_account
                             FOREIGN KEY (user_account_id)
                                 REFERENCES user_accounts (user_account_id)
                                 ON UPDATE RESTRICT ON DELETE RESTRICT,

                         CONSTRAINT fk_doctors_branch
                             FOREIGN KEY (branch_id)
                                 REFERENCES branches (branch_id)
                                 ON UPDATE RESTRICT ON DELETE RESTRICT,

                         CONSTRAINT chk_doctors_active CHECK (is_active IN (0, 1)),

                         INDEX idx_doctors_branch_active (branch_id, is_active)
) ENGINE=InnoDB;


-- 05. RECEPTIONISTS

CREATE TABLE receptionists (
                               receptionist_id BIGINT NOT NULL AUTO_INCREMENT,
                               user_account_id BIGINT NOT NULL,
                               branch_id BIGINT NOT NULL,
                               full_name VARCHAR(150) NOT NULL,
                               phone VARCHAR(20) NOT NULL,
                               is_active BOOLEAN NOT NULL DEFAULT TRUE,
                               created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                               updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

                               CONSTRAINT pk_receptionists PRIMARY KEY (receptionist_id),
                               CONSTRAINT uq_receptionists_user_account UNIQUE (user_account_id),
                               CONSTRAINT uq_receptionists_id_branch UNIQUE (receptionist_id, branch_id),

                               CONSTRAINT fk_receptionists_user_account
                                   FOREIGN KEY (user_account_id)
                                       REFERENCES user_accounts (user_account_id)
                                       ON UPDATE RESTRICT ON DELETE RESTRICT,

                               CONSTRAINT fk_receptionists_branch
                                   FOREIGN KEY (branch_id)
                                       REFERENCES branches (branch_id)
                                       ON UPDATE RESTRICT ON DELETE RESTRICT,

                               CONSTRAINT chk_receptionists_active CHECK (is_active IN (0, 1)),

                               INDEX idx_receptionists_branch_active (branch_id, is_active)
) ENGINE=InnoDB;


-- 06. BRANCH_OPERATING_HOURS

CREATE TABLE branch_operating_hours (
                                        operating_hours_id BIGINT NOT NULL AUTO_INCREMENT,
                                        branch_id BIGINT NOT NULL,
                                        day_of_week VARCHAR(10) NOT NULL,
                                        is_closed BOOLEAN NOT NULL DEFAULT FALSE,
                                        opening_time TIME NULL,
                                        closing_time TIME NULL,
                                        created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                                        updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

                                        CONSTRAINT pk_branch_operating_hours PRIMARY KEY (operating_hours_id),
                                        CONSTRAINT uq_branch_operating_hours_day UNIQUE (branch_id, day_of_week),

                                        CONSTRAINT fk_branch_operating_hours_branch
                                            FOREIGN KEY (branch_id)
                                                REFERENCES branches (branch_id)
                                                ON UPDATE RESTRICT ON DELETE RESTRICT,

                                        CONSTRAINT chk_branch_hours_day
                                            CHECK (day_of_week IN (
                                                                   'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY',
                                                                   'FRIDAY', 'SATURDAY', 'SUNDAY'
                                                )),

                                        CONSTRAINT chk_branch_hours_times CHECK (
                                            (is_closed = TRUE AND opening_time IS NULL AND closing_time IS NULL)
                                                OR
                                            (is_closed = FALSE
                                                AND opening_time IS NOT NULL
                                                AND closing_time IS NOT NULL
                                                AND opening_time < closing_time)
                                            )
) ENGINE=InnoDB;


-- 07. DOCTOR_SCHEDULES

CREATE TABLE doctor_schedules (
                                  doctor_schedule_id BIGINT NOT NULL AUTO_INCREMENT,
                                  doctor_id BIGINT NOT NULL,
                                  day_of_week VARCHAR(10) NOT NULL,
                                  start_time TIME NOT NULL,
                                  end_time TIME NOT NULL,
                                  effective_from DATE NOT NULL,
                                  effective_until DATE NULL,
                                  is_active BOOLEAN NOT NULL DEFAULT TRUE,
                                  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                                  updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

                                  CONSTRAINT pk_doctor_schedules PRIMARY KEY (doctor_schedule_id),

                                  CONSTRAINT fk_doctor_schedules_doctor
                                      FOREIGN KEY (doctor_id)
                                          REFERENCES doctors (doctor_id)
                                          ON UPDATE RESTRICT ON DELETE RESTRICT,

                                  CONSTRAINT chk_doctor_schedules_day
                                      CHECK (day_of_week IN (
                                                             'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY',
                                                             'FRIDAY', 'SATURDAY', 'SUNDAY'
                                          )),

                                  CONSTRAINT chk_doctor_schedules_times CHECK (start_time < end_time),

                                  CONSTRAINT chk_doctor_schedules_dates
                                      CHECK (effective_until IS NULL OR effective_until >= effective_from),

                                  CONSTRAINT chk_doctor_schedules_active CHECK (is_active IN (0, 1)),

                                  INDEX idx_doctor_schedules_lookup
                                      (doctor_id, day_of_week, is_active, effective_from, effective_until)
) ENGINE=InnoDB;


-- 08. CLINICAL_TEST_TYPES

CREATE TABLE clinical_test_types (
                                     clinical_test_type_id BIGINT NOT NULL AUTO_INCREMENT,
                                     branch_id BIGINT NOT NULL,
                                     test_name VARCHAR(150) NOT NULL,
                                     description TEXT NULL,
                                     standard_price DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
                                     is_active BOOLEAN NOT NULL DEFAULT TRUE,
                                     created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                                     updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

                                     CONSTRAINT pk_clinical_test_types PRIMARY KEY (clinical_test_type_id),
                                     CONSTRAINT uq_clinical_test_types_branch_name
                                         UNIQUE (branch_id, test_name),
                                     CONSTRAINT uq_clinical_test_types_id_branch
                                         UNIQUE (clinical_test_type_id, branch_id),

                                     CONSTRAINT fk_clinical_test_types_branch
                                         FOREIGN KEY (branch_id)
                                             REFERENCES branches (branch_id)
                                             ON UPDATE RESTRICT ON DELETE RESTRICT,

                                     CONSTRAINT chk_clinical_test_types_price CHECK (standard_price >= 0),
                                     CONSTRAINT chk_clinical_test_types_active CHECK (is_active IN (0, 1))
) ENGINE=InnoDB;


-- 09. MEDICATIONS

CREATE TABLE medications (
                             medication_id BIGINT NOT NULL AUTO_INCREMENT,
                             medication_name VARCHAR(150) NOT NULL,
                             description TEXT NULL,
                             unit VARCHAR(30) NOT NULL,
                             standard_price DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
                             is_active BOOLEAN NOT NULL DEFAULT TRUE,
                             created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                             updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

                             CONSTRAINT pk_medications PRIMARY KEY (medication_id),
                             CONSTRAINT uq_medications_name_unit UNIQUE (medication_name, unit),
                             CONSTRAINT chk_medications_price CHECK (standard_price >= 0),
                             CONSTRAINT chk_medications_active CHECK (is_active IN (0, 1))
) ENGINE=InnoDB;


-- 10. MEDICATION_INVENTORY

CREATE TABLE medication_inventory (
                                      inventory_id BIGINT NOT NULL AUTO_INCREMENT,
                                      branch_id BIGINT NOT NULL,
                                      medication_id BIGINT NOT NULL,
                                      batch_number VARCHAR(100) NOT NULL,
                                      expiry_date DATE NOT NULL,
                                      quantity_available INT NOT NULL DEFAULT 0,
                                      low_stock_threshold INT NOT NULL DEFAULT 0,
                                      created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                                      updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

                                      CONSTRAINT pk_medication_inventory PRIMARY KEY (inventory_id),
                                      CONSTRAINT uq_medication_inventory_id_branch
                                          UNIQUE (inventory_id, branch_id),
                                      CONSTRAINT uq_medication_inventory_batch
                                          UNIQUE (branch_id, medication_id, batch_number),

                                      CONSTRAINT fk_medication_inventory_branch
                                          FOREIGN KEY (branch_id)
                                              REFERENCES branches (branch_id)
                                              ON UPDATE RESTRICT ON DELETE RESTRICT,

                                      CONSTRAINT fk_medication_inventory_medication
                                          FOREIGN KEY (medication_id)
                                              REFERENCES medications (medication_id)
                                              ON UPDATE RESTRICT ON DELETE RESTRICT,

                                      CONSTRAINT chk_medication_inventory_quantity
                                          CHECK (quantity_available >= 0 AND low_stock_threshold >= 0),

                                      INDEX idx_medication_inventory_stock
                                          (branch_id, medication_id, expiry_date, quantity_available)
) ENGINE=InnoDB;


-- 11. STOCK_MOVEMENTS

CREATE TABLE stock_movements (
                                 stock_movement_id BIGINT NOT NULL AUTO_INCREMENT,
                                 inventory_id BIGINT NOT NULL,
                                 branch_id BIGINT NOT NULL,
                                 receptionist_id BIGINT NOT NULL,
                                 movement_type VARCHAR(30) NOT NULL,
                                 quantity_before INT NOT NULL,
                                 quantity_change INT NOT NULL,
                                 quantity_after INT NOT NULL,
                                 reason VARCHAR(255) NOT NULL,
                                 created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

                                 CONSTRAINT pk_stock_movements PRIMARY KEY (stock_movement_id),

                                 CONSTRAINT fk_stock_movements_inventory_branch
                                     FOREIGN KEY (inventory_id, branch_id)
                                         REFERENCES medication_inventory (inventory_id, branch_id)
                                         ON UPDATE RESTRICT ON DELETE RESTRICT,

                                 CONSTRAINT fk_stock_movements_receptionist_branch
                                     FOREIGN KEY (receptionist_id, branch_id)
                                         REFERENCES receptionists (receptionist_id, branch_id)
                                         ON UPDATE RESTRICT ON DELETE RESTRICT,

                                 CONSTRAINT chk_stock_movements_quantities CHECK (
                                     quantity_before >= 0 AND quantity_after >= 0
                                         AND quantity_before + quantity_change = quantity_after
                                     ),

                                 CONSTRAINT chk_stock_movements_type CHECK (
                                     movement_type IN (
                                                       'STOCK_ADDED', 'STOCK_ADJUSTED',
                                                       'STOCK_REDUCED', 'EXPIRED_WRITTEN_OFF'
                                         )
                                     ),

                                 INDEX idx_stock_movements_branch (branch_id, created_at),
                                 INDEX idx_stock_movements_inventory (inventory_id, created_at)
) ENGINE=InnoDB;


-- 12. APPOINTMENTS

CREATE TABLE appointments (
                              appointment_id BIGINT NOT NULL AUTO_INCREMENT,
                              patient_id BIGINT NOT NULL,
                              doctor_id BIGINT NOT NULL,
                              branch_id BIGINT NOT NULL,
                              appointment_date DATE NOT NULL,
                              start_time TIME NOT NULL,
                              visit_type VARCHAR(20) NOT NULL,
                              appointment_type VARCHAR(20) NOT NULL,
                              reason VARCHAR(500) NOT NULL,
                              status VARCHAR(30) NOT NULL DEFAULT 'CONFIRMED',
                              created_by_account_id BIGINT NOT NULL,
                              reminder_sent_at DATETIME(6) NULL,
                              created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                              updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

                              CONSTRAINT pk_appointments PRIMARY KEY (appointment_id),

                              CONSTRAINT uq_appointments_identity
                                  UNIQUE (appointment_id, patient_id, branch_id),

                              CONSTRAINT uq_appointments_id_branch
                                  UNIQUE (appointment_id, branch_id),

                              CONSTRAINT fk_appointments_patient
                                  FOREIGN KEY (patient_id)
                                      REFERENCES patients (patient_id)
                                      ON UPDATE RESTRICT ON DELETE RESTRICT,

                              CONSTRAINT fk_appointments_doctor_branch
                                  FOREIGN KEY (doctor_id, branch_id)
                                      REFERENCES doctors (doctor_id, branch_id)
                                      ON UPDATE RESTRICT ON DELETE RESTRICT,

                              CONSTRAINT fk_appointments_branch
                                  FOREIGN KEY (branch_id)
                                      REFERENCES branches (branch_id)
                                      ON UPDATE RESTRICT ON DELETE RESTRICT,

                              CONSTRAINT fk_appointments_created_by
                                  FOREIGN KEY (created_by_account_id)
                                      REFERENCES user_accounts (user_account_id)
                                      ON UPDATE RESTRICT ON DELETE RESTRICT,

                              CONSTRAINT chk_appointments_visit_type
                                  CHECK (visit_type IN ('STANDARD', 'LONG')),

                              CONSTRAINT chk_appointments_type
                                  CHECK (appointment_type IN ('SCHEDULED', 'WALK_IN')),

                              CONSTRAINT chk_appointments_status
                                  CHECK (status IN (
                                                    'CONFIRMED', 'CANCELLED', 'NO_SHOW',
                                                    'AWAITING_TEST_RESULTS', 'COMPLETED', 'EXPIRED'
                                      )),

                              CONSTRAINT chk_appointments_start_block
                                  CHECK (
                                      MINUTE(start_time) IN (0, 15, 30, 45)
                                      AND SECOND(start_time) = 0
),

    CONSTRAINT chk_appointments_end_time
        CHECK (
            TIME_TO_SEC(start_time)
            + CASE visit_type
                WHEN 'STANDARD' THEN 900
                WHEN 'LONG' THEN 1800
              END <= 86400
        ),

    INDEX idx_appointments_doctor_slot
        (doctor_id, appointment_date, status, start_time),

    INDEX idx_appointments_patient_slot
        (patient_id, appointment_date, status, start_time),

    INDEX idx_appointments_branch_date
        (branch_id, appointment_date, status),

    INDEX idx_appointments_created_by (created_by_account_id),

    INDEX idx_appointments_reminder
        (status, appointment_date, reminder_sent_at)
) ENGINE=InnoDB;


-- 13. APPOINTMENT_HISTORY

CREATE TABLE appointment_history (
                                     appointment_history_id BIGINT NOT NULL AUTO_INCREMENT,
                                     appointment_id BIGINT NOT NULL,
                                     action_type VARCHAR(30) NOT NULL,
                                     old_appointment_date DATE NULL,
                                     old_start_time TIME NULL,
                                     old_visit_type VARCHAR(20) NULL,
                                     new_appointment_date DATE NULL,
                                     new_start_time TIME NULL,
                                     new_visit_type VARCHAR(20) NULL,
                                     old_status VARCHAR(30) NULL,
                                     new_status VARCHAR(30) NULL,
                                     reason VARCHAR(500) NULL,
                                     changed_by_account_id BIGINT NOT NULL,
                                     changed_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

                                     CONSTRAINT pk_appointment_history PRIMARY KEY (appointment_history_id),

                                     CONSTRAINT fk_appointment_history_appointment
                                         FOREIGN KEY (appointment_id)
                                             REFERENCES appointments (appointment_id)
                                             ON UPDATE RESTRICT ON DELETE RESTRICT,

                                     CONSTRAINT fk_appointment_history_actor
                                         FOREIGN KEY (changed_by_account_id)
                                             REFERENCES user_accounts (user_account_id)
                                             ON UPDATE RESTRICT ON DELETE RESTRICT,

                                     CONSTRAINT chk_appointment_history_action
                                         CHECK (action_type IN (
                                                                'BOOKED', 'RESCHEDULED', 'CANCELLED', 'NO_SHOW',
                                                                'AWAITING_TEST_RESULTS', 'COMPLETED', 'STATUS_CHANGED'
                                             )),

                                     CONSTRAINT chk_appointment_history_old_visit_type
                                         CHECK (old_visit_type IS NULL OR old_visit_type IN ('STANDARD', 'LONG')),

                                     CONSTRAINT chk_appointment_history_new_visit_type
                                         CHECK (new_visit_type IS NULL OR new_visit_type IN ('STANDARD', 'LONG')),

                                     INDEX idx_appointment_history_appointment
                                         (appointment_id, changed_at)
) ENGINE=InnoDB;


-- 14. MEDICAL_RECORDS

CREATE TABLE medical_records (
                                 medical_record_id BIGINT NOT NULL AUTO_INCREMENT,
                                 appointment_id BIGINT NOT NULL,
                                 patient_id BIGINT NOT NULL,
                                 doctor_id BIGINT NOT NULL,
                                 version_number INT NOT NULL,
                                 is_current BOOLEAN NOT NULL DEFAULT TRUE,

                                 current_appointment_id BIGINT
                                     GENERATED ALWAYS AS (
                                         CASE WHEN is_current = TRUE THEN appointment_id ELSE NULL END
                                         ) STORED,

                                 symptoms TEXT NULL,
                                 diagnosis TEXT NULL,
                                 treatment_plan TEXT NULL,
                                 doctor_notes TEXT NULL,
                                 record_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
                                 medication_decision VARCHAR(20) NOT NULL DEFAULT 'PENDING',
                                 change_reason VARCHAR(500) NULL,
                                 created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                                 finalized_at DATETIME(6) NULL,

                                 CONSTRAINT pk_medical_records PRIMARY KEY (medical_record_id),

                                 CONSTRAINT uq_medical_records_appointment_version
                                     UNIQUE (appointment_id, version_number),

                                 CONSTRAINT uq_medical_records_id_appointment
                                     UNIQUE (medical_record_id, appointment_id),

                                 CONSTRAINT uq_medical_records_current_appointment
                                     UNIQUE (current_appointment_id),

                                 CONSTRAINT fk_medical_records_appointment
                                     FOREIGN KEY (appointment_id)
                                         REFERENCES appointments (appointment_id)
                                         ON UPDATE RESTRICT ON DELETE RESTRICT,

                                 CONSTRAINT fk_medical_records_patient
                                     FOREIGN KEY (patient_id)
                                         REFERENCES patients (patient_id)
                                         ON UPDATE RESTRICT ON DELETE RESTRICT,

                                 CONSTRAINT fk_medical_records_doctor
                                     FOREIGN KEY (doctor_id)
                                         REFERENCES doctors (doctor_id)
                                         ON UPDATE RESTRICT ON DELETE RESTRICT,

                                 CONSTRAINT chk_medical_records_version CHECK (version_number >= 1),

                                 CONSTRAINT chk_medical_records_status
                                     CHECK (record_status IN ('DRAFT', 'AWAITING_TEST_RESULTS', 'FINALIZED', 'VOIDED')),

                                 CONSTRAINT chk_medical_records_medication_decision
                                     CHECK (medication_decision IN ('PENDING', 'NO_MEDICATION', 'PRESCRIBED')),

                                 CONSTRAINT chk_medical_records_current CHECK (is_current IN (0, 1)),

                                 INDEX idx_medical_records_patient (patient_id, created_at),
                                 INDEX idx_medical_records_doctor (doctor_id, created_at)
) ENGINE=InnoDB;


-- 15. ORDERED_TESTS

CREATE TABLE ordered_tests (
                               ordered_test_id BIGINT NOT NULL AUTO_INCREMENT,
                               medical_record_id BIGINT NOT NULL,
                               appointment_id BIGINT NOT NULL,
                               branch_id BIGINT NOT NULL,
                               clinical_test_type_id BIGINT NOT NULL,
                               ordered_by_doctor_id BIGINT NOT NULL,
                               test_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
                               result_value TEXT NULL,
                               result_notes TEXT NULL,
                               recorded_by_receptionist_id BIGINT NULL,
                               recorded_at DATETIME(6) NULL,
                               reviewed_by_doctor_id BIGINT NULL,
                               reviewed_at DATETIME(6) NULL,
                               created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                               updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

                               CONSTRAINT pk_ordered_tests PRIMARY KEY (ordered_test_id),
                               CONSTRAINT uq_ordered_tests_id_branch
                                   UNIQUE (ordered_test_id, branch_id),

                               CONSTRAINT fk_ordered_tests_medical_record_appointment
                                   FOREIGN KEY (medical_record_id, appointment_id)
                                       REFERENCES medical_records (medical_record_id, appointment_id)
                                       ON UPDATE RESTRICT ON DELETE RESTRICT,

                               CONSTRAINT fk_ordered_tests_appointment_branch
                                   FOREIGN KEY (appointment_id, branch_id)
                                       REFERENCES appointments (appointment_id, branch_id)
                                       ON UPDATE RESTRICT ON DELETE RESTRICT,

                               CONSTRAINT fk_ordered_tests_type_branch
                                   FOREIGN KEY (clinical_test_type_id, branch_id)
                                       REFERENCES clinical_test_types (clinical_test_type_id, branch_id)
                                       ON UPDATE RESTRICT ON DELETE RESTRICT,

                               CONSTRAINT fk_ordered_tests_ordering_doctor_branch
                                   FOREIGN KEY (ordered_by_doctor_id, branch_id)
                                       REFERENCES doctors (doctor_id, branch_id)
                                       ON UPDATE RESTRICT ON DELETE RESTRICT,

                               CONSTRAINT fk_ordered_tests_recording_receptionist_branch
                                   FOREIGN KEY (recorded_by_receptionist_id, branch_id)
                                       REFERENCES receptionists (receptionist_id, branch_id)
                                       ON UPDATE RESTRICT ON DELETE RESTRICT,

                               CONSTRAINT fk_ordered_tests_reviewing_doctor_branch
                                   FOREIGN KEY (reviewed_by_doctor_id, branch_id)
                                       REFERENCES doctors (doctor_id, branch_id)
                                       ON UPDATE RESTRICT ON DELETE RESTRICT,

                               CONSTRAINT chk_ordered_tests_status
                                   CHECK (test_status IN ('PENDING', 'RECORDED', 'REVIEWED')),

                               INDEX idx_ordered_tests_appointment (appointment_id, test_status),
                               INDEX idx_ordered_tests_medical_record (medical_record_id, test_status)
) ENGINE=InnoDB;


-- 16. TEST_RESULT_HISTORY

CREATE TABLE test_result_history (
                                     test_result_history_id BIGINT NOT NULL AUTO_INCREMENT,
                                     ordered_test_id BIGINT NOT NULL,
                                     branch_id BIGINT NOT NULL,
                                     previous_result_value TEXT NOT NULL,
                                     previous_result_notes TEXT NULL,
                                     previous_test_status VARCHAR(20) NOT NULL,
                                     previous_recorded_by_receptionist_id BIGINT NULL,
                                     previous_reviewed_by_doctor_id BIGINT NULL,
                                     changed_by_receptionist_id BIGINT NOT NULL,
                                     change_reason VARCHAR(500) NOT NULL,
                                     previous_recorded_at DATETIME(6) NULL,
                                     previous_reviewed_at DATETIME(6) NULL,
                                     changed_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

                                     CONSTRAINT pk_test_result_history PRIMARY KEY (test_result_history_id),

                                     CONSTRAINT fk_test_result_history_ordered_test_branch
                                         FOREIGN KEY (ordered_test_id, branch_id)
                                             REFERENCES ordered_tests (ordered_test_id, branch_id)
                                             ON UPDATE RESTRICT ON DELETE RESTRICT,

                                     CONSTRAINT fk_test_result_history_previous_recorder
                                         FOREIGN KEY (previous_recorded_by_receptionist_id)
                                             REFERENCES receptionists (receptionist_id)
                                             ON UPDATE RESTRICT ON DELETE RESTRICT,

                                     CONSTRAINT fk_test_result_history_previous_reviewer
                                         FOREIGN KEY (previous_reviewed_by_doctor_id)
                                             REFERENCES doctors (doctor_id)
                                             ON UPDATE RESTRICT ON DELETE RESTRICT,

                                     CONSTRAINT fk_test_result_history_receptionist_branch
                                         FOREIGN KEY (changed_by_receptionist_id, branch_id)
                                             REFERENCES receptionists (receptionist_id, branch_id)
                                             ON UPDATE RESTRICT ON DELETE RESTRICT,

                                     CONSTRAINT chk_test_result_history_previous_status
                                         CHECK (previous_test_status IN ('RECORDED', 'REVIEWED')),

                                     INDEX idx_test_result_history_test (ordered_test_id, changed_at)
) ENGINE=InnoDB;


-- 17. PRESCRIPTIONS

CREATE TABLE prescriptions (
                               prescription_id BIGINT NOT NULL AUTO_INCREMENT,
                               appointment_id BIGINT NOT NULL,
                               medical_record_id BIGINT NOT NULL,
                               doctor_id BIGINT NOT NULL,
                               version_number INT NOT NULL,
                               is_current BOOLEAN NOT NULL DEFAULT TRUE,

                               current_appointment_id BIGINT
                                   GENERATED ALWAYS AS (
                                       CASE WHEN is_current = TRUE THEN appointment_id ELSE NULL END
                                       ) STORED,

                               prescription_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
                               change_reason VARCHAR(500) NULL,
                               created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                               cancelled_at DATETIME(6) NULL,

                               CONSTRAINT pk_prescriptions PRIMARY KEY (prescription_id),

                               CONSTRAINT uq_prescriptions_appointment_version
                                   UNIQUE (appointment_id, version_number),

                               CONSTRAINT uq_prescriptions_current_appointment
                                   UNIQUE (current_appointment_id),

                               CONSTRAINT fk_prescriptions_appointment
                                   FOREIGN KEY (appointment_id)
                                       REFERENCES appointments (appointment_id)
                                       ON UPDATE RESTRICT ON DELETE RESTRICT,

                               CONSTRAINT fk_prescriptions_medical_record_appointment
                                   FOREIGN KEY (medical_record_id, appointment_id)
                                       REFERENCES medical_records (medical_record_id, appointment_id)
                                       ON UPDATE RESTRICT ON DELETE RESTRICT,

                               CONSTRAINT fk_prescriptions_doctor
                                   FOREIGN KEY (doctor_id)
                                       REFERENCES doctors (doctor_id)
                                       ON UPDATE RESTRICT ON DELETE RESTRICT,

                               CONSTRAINT chk_prescriptions_version CHECK (version_number >= 1),

                               CONSTRAINT chk_prescriptions_status
                                   CHECK (prescription_status IN ('ACTIVE', 'CANCELLED')),

                               CONSTRAINT chk_prescriptions_current CHECK (is_current IN (0, 1)),

                               INDEX idx_prescriptions_appointment (appointment_id, version_number)
) ENGINE=InnoDB;


-- 18. PRESCRIPTION_ITEMS

CREATE TABLE prescription_items (
                                    prescription_item_id BIGINT NOT NULL AUTO_INCREMENT,
                                    prescription_id BIGINT NOT NULL,
                                    medication_id BIGINT NOT NULL,
                                    dosage VARCHAR(100) NOT NULL,
                                    frequency VARCHAR(100) NOT NULL,
                                    duration_days INT NOT NULL,
                                    prescribed_quantity INT NOT NULL,
                                    instructions TEXT NOT NULL,
                                    dispensing_status VARCHAR(25) NOT NULL DEFAULT 'NOT_DISPENSED',
                                    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

                                    CONSTRAINT pk_prescription_items PRIMARY KEY (prescription_item_id),

                                    CONSTRAINT fk_prescription_items_prescription
                                        FOREIGN KEY (prescription_id)
                                            REFERENCES prescriptions (prescription_id)
                                            ON UPDATE RESTRICT ON DELETE RESTRICT,

                                    CONSTRAINT fk_prescription_items_medication
                                        FOREIGN KEY (medication_id)
                                            REFERENCES medications (medication_id)
                                            ON UPDATE RESTRICT ON DELETE RESTRICT,

                                    CONSTRAINT chk_prescription_items_duration CHECK (duration_days > 0),
                                    CONSTRAINT chk_prescription_items_quantity CHECK (prescribed_quantity > 0),

                                    CONSTRAINT chk_prescription_items_dispensing_status
                                        CHECK (dispensing_status IN (
                                                                     'NOT_DISPENSED', 'PARTIALLY_DISPENSED', 'FULLY_DISPENSED'
                                            )),

                                    INDEX idx_prescription_items_prescription (prescription_id),
                                    INDEX idx_prescription_items_medication (medication_id)
) ENGINE=InnoDB;


-- 19. DISPENSING_RECORDS

CREATE TABLE dispensing_records (
                                    dispensing_record_id BIGINT NOT NULL AUTO_INCREMENT,
                                    prescription_item_id BIGINT NOT NULL,
                                    inventory_id BIGINT NOT NULL,
                                    branch_id BIGINT NOT NULL,
                                    receptionist_id BIGINT NULL,
                                    quantity_dispensed INT NOT NULL,
                                    dispensed_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

                                    CONSTRAINT pk_dispensing_records PRIMARY KEY (dispensing_record_id),

                                    CONSTRAINT fk_dispensing_records_prescription_item
                                        FOREIGN KEY (prescription_item_id)
                                            REFERENCES prescription_items (prescription_item_id)
                                            ON UPDATE RESTRICT ON DELETE RESTRICT,

                                    CONSTRAINT fk_dispensing_records_inventory_branch
                                        FOREIGN KEY (inventory_id, branch_id)
                                            REFERENCES medication_inventory (inventory_id, branch_id)
                                            ON UPDATE RESTRICT ON DELETE RESTRICT,

                                    CONSTRAINT fk_dispensing_records_receptionist_branch
                                        FOREIGN KEY (receptionist_id, branch_id)
                                            REFERENCES receptionists (receptionist_id, branch_id)
                                            ON UPDATE RESTRICT ON DELETE RESTRICT,

                                    CONSTRAINT chk_dispensing_records_quantity
                                        CHECK (quantity_dispensed > 0),

                                    INDEX idx_dispensing_records_item (prescription_item_id, dispensed_at),
                                    INDEX idx_dispensing_records_inventory (inventory_id, dispensed_at)
) ENGINE=InnoDB;


-- 20. BILLS

CREATE TABLE bills (
                       bill_id BIGINT NOT NULL AUTO_INCREMENT,
                       appointment_id BIGINT NOT NULL,
                       patient_id BIGINT NOT NULL,
                       branch_id BIGINT NOT NULL,
                       bill_number VARCHAR(50) NOT NULL,
                       total_amount DECIMAL(10, 2) NOT NULL,
                       paid_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
                       outstanding_balance DECIMAL(10, 2) NOT NULL,
                       payment_status VARCHAR(20) NOT NULL DEFAULT 'UNPAID',
                       created_by_receptionist_id BIGINT NOT NULL,
                       created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                       paid_at DATETIME(6) NULL,

                       CONSTRAINT pk_bills PRIMARY KEY (bill_id),
                       CONSTRAINT uq_bills_id_branch UNIQUE (bill_id, branch_id),
                       CONSTRAINT uq_bills_appointment UNIQUE (appointment_id),
                       CONSTRAINT uq_bills_number UNIQUE (bill_number),

                       CONSTRAINT fk_bills_appointment_patient_branch
                           FOREIGN KEY (appointment_id, patient_id, branch_id)
                               REFERENCES appointments (appointment_id, patient_id, branch_id)
                               ON UPDATE RESTRICT ON DELETE RESTRICT,

                       CONSTRAINT fk_bills_created_by_branch
                           FOREIGN KEY (created_by_receptionist_id, branch_id)
                               REFERENCES receptionists (receptionist_id, branch_id)
                               ON UPDATE RESTRICT ON DELETE RESTRICT,

                       CONSTRAINT chk_bills_total CHECK (total_amount >= 0),

                       CONSTRAINT chk_bills_payment_balance CHECK (
                           paid_amount >= 0 AND outstanding_balance >= 0
                               AND paid_amount + outstanding_balance = total_amount
                           ),

                       CONSTRAINT chk_bills_payment_status
                           CHECK (payment_status IN ('UNPAID', 'PARTIALLY_PAID', 'PAID')),

                       INDEX idx_bills_patient (patient_id, created_at),
                       INDEX idx_bills_branch (branch_id, created_at)
) ENGINE=InnoDB;


-- 21. BILL_ITEMS

CREATE TABLE bill_items (
                            bill_item_id BIGINT NOT NULL AUTO_INCREMENT,
                            bill_id BIGINT NOT NULL,
                            description VARCHAR(255) NOT NULL,
                            item_type VARCHAR(30) NOT NULL,
                            quantity INT NOT NULL,
                            unit_price DECIMAL(10, 2) NOT NULL,
                            subtotal DECIMAL(10, 2) NOT NULL,
                            ordered_test_id BIGINT NULL,
                            dispensing_record_id BIGINT NULL,
                            created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

                            CONSTRAINT pk_bill_items PRIMARY KEY (bill_item_id),

                            CONSTRAINT fk_bill_items_bill
                                FOREIGN KEY (bill_id)
                                    REFERENCES bills (bill_id)
                                    ON UPDATE RESTRICT ON DELETE RESTRICT,

                            CONSTRAINT fk_bill_items_ordered_test
                                FOREIGN KEY (ordered_test_id)
                                    REFERENCES ordered_tests (ordered_test_id)
                                    ON UPDATE RESTRICT ON DELETE RESTRICT,

                            CONSTRAINT fk_bill_items_dispensing_record
                                FOREIGN KEY (dispensing_record_id)
                                    REFERENCES dispensing_records (dispensing_record_id)
                                    ON UPDATE RESTRICT ON DELETE RESTRICT,

                            CONSTRAINT uq_bill_items_ordered_test UNIQUE (ordered_test_id),
                            CONSTRAINT uq_bill_items_dispensing_record UNIQUE (dispensing_record_id),

                            CONSTRAINT chk_bill_items_type
                                CHECK (item_type IN ('CONSULTATION', 'TEST', 'MEDICATION')),

                            CONSTRAINT chk_bill_items_amounts
                                CHECK (quantity > 0 AND unit_price >= 0 AND subtotal >= 0),

                            CONSTRAINT chk_bill_items_source CHECK (
                                (item_type = 'CONSULTATION'
                                    AND ordered_test_id IS NULL
                                    AND dispensing_record_id IS NULL)
                                    OR
                                (item_type = 'TEST'
                                    AND ordered_test_id IS NOT NULL
                                    AND dispensing_record_id IS NULL)
                                    OR
                                (item_type = 'MEDICATION'
                                    AND ordered_test_id IS NULL
                                    AND dispensing_record_id IS NOT NULL)
                                ),

                            INDEX idx_bill_items_bill (bill_id),
                            INDEX idx_bill_items_test (ordered_test_id),
                            INDEX idx_bill_items_dispensing (dispensing_record_id)
) ENGINE=InnoDB;


-- 22. PAYMENTS

CREATE TABLE payments (
                          payment_id BIGINT NOT NULL AUTO_INCREMENT,
                          bill_id BIGINT NOT NULL,
                          branch_id BIGINT NOT NULL,
                          payment_method VARCHAR(20) NOT NULL,
                          payment_status VARCHAR(20) NOT NULL,
                          amount DECIMAL(10, 2) NOT NULL,
                          payment_reference VARCHAR(100) NULL,
                          receipt_number VARCHAR(50) NULL,

                          successful_bill_id BIGINT
                              GENERATED ALWAYS AS (
                                  CASE WHEN payment_status = 'SUCCESS' THEN bill_id ELSE NULL END
                                  ) STORED,

                          processed_by_receptionist_id BIGINT NULL,
                          paid_at DATETIME(6) NULL,
                          created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

                          CONSTRAINT pk_payments PRIMARY KEY (payment_id),
                          CONSTRAINT uq_payments_receipt_number UNIQUE (receipt_number),
                          CONSTRAINT uq_payments_successful_bill UNIQUE (successful_bill_id),

                          CONSTRAINT fk_payments_bill_branch
                              FOREIGN KEY (bill_id, branch_id)
                                  REFERENCES bills (bill_id, branch_id)
                                  ON UPDATE RESTRICT ON DELETE RESTRICT,

                          CONSTRAINT fk_payments_processed_by_branch
                              FOREIGN KEY (processed_by_receptionist_id, branch_id)
                                  REFERENCES receptionists (receptionist_id, branch_id)
                                  ON UPDATE RESTRICT ON DELETE RESTRICT,

                          CONSTRAINT chk_payments_method
                              CHECK (payment_method IN ('CASH', 'BANK', 'E_WALLET', 'CARD')),

                          CONSTRAINT chk_payments_status
                              CHECK (payment_status IN ('PENDING', 'SUCCESS', 'FAILED')),

                          CONSTRAINT chk_payments_amount CHECK (amount > 0),

                          CONSTRAINT chk_payments_actor CHECK (
                              (payment_method = 'CASH'
                                  AND processed_by_receptionist_id IS NOT NULL)
                                  OR
                              (payment_method IN ('BANK', 'E_WALLET', 'CARD')
                                  AND processed_by_receptionist_id IS NULL)
                              ),

                          CONSTRAINT chk_payments_success_receipt
                              CHECK (
                                  payment_status <> 'SUCCESS'
                                      OR (receipt_number IS NOT NULL AND paid_at IS NOT NULL)
                                  ),

                          INDEX idx_payments_bill (bill_id, created_at)
) ENGINE=InnoDB;


-- 23. NOTIFICATIONS

CREATE TABLE notifications (
                               notification_id BIGINT NOT NULL AUTO_INCREMENT,
                               user_account_id BIGINT NOT NULL,
                               actor_user_account_id BIGINT NULL,
                               title VARCHAR(150) NOT NULL,
                               message TEXT NOT NULL,
                               notification_type VARCHAR(40) NOT NULL,
                               related_entity_type VARCHAR(40) NULL,
                               related_entity_id BIGINT NULL,
                               old_value TEXT NULL,
                               new_value TEXT NULL,
                               is_read BOOLEAN NOT NULL DEFAULT FALSE,
                               read_at DATETIME(6) NULL,
                               created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

                               CONSTRAINT pk_notifications PRIMARY KEY (notification_id),

                               CONSTRAINT fk_notifications_user_account
                                   FOREIGN KEY (user_account_id)
                                       REFERENCES user_accounts (user_account_id)
                                       ON UPDATE RESTRICT ON DELETE RESTRICT,

                               CONSTRAINT fk_notifications_actor
                                   FOREIGN KEY (actor_user_account_id)
                                       REFERENCES user_accounts (user_account_id)
                                       ON UPDATE RESTRICT ON DELETE RESTRICT,

                               CONSTRAINT chk_notifications_read CHECK (is_read IN (0, 1)),

                               INDEX idx_notifications_inbox
                                   (user_account_id, is_read, created_at),

                               INDEX idx_notifications_related
                                   (related_entity_type, related_entity_id)
) ENGINE=InnoDB;


-- 24. ACCOUNT_TOKENS

CREATE TABLE account_tokens (
                                account_token_id BIGINT NOT NULL AUTO_INCREMENT,
                                user_account_id BIGINT NULL,
                                patient_id BIGINT NULL,
                                token_hash VARCHAR(255) NOT NULL,
                                token_type VARCHAR(30) NOT NULL,
                                expires_at DATETIME(6) NOT NULL,
                                used_at DATETIME(6) NULL,
                                created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

                                CONSTRAINT pk_account_tokens PRIMARY KEY (account_token_id),
                                CONSTRAINT uq_account_tokens_hash UNIQUE (token_hash),

                                CONSTRAINT fk_account_tokens_user_account
                                    FOREIGN KEY (user_account_id)
                                        REFERENCES user_accounts (user_account_id)
                                        ON UPDATE RESTRICT ON DELETE RESTRICT,

                                CONSTRAINT fk_account_tokens_patient
                                    FOREIGN KEY (patient_id)
                                        REFERENCES patients (patient_id)
                                        ON UPDATE RESTRICT ON DELETE RESTRICT,

                                CONSTRAINT chk_account_tokens_target CHECK (
                                    (user_account_id IS NOT NULL AND patient_id IS NULL)
                                        OR
                                    (user_account_id IS NULL AND patient_id IS NOT NULL)
                                    ),

                                CONSTRAINT chk_account_tokens_type
                                    CHECK (token_type IN (
                                                          'EMAIL_VERIFICATION', 'PASSWORD_RESET', 'EMAIL_CHANGE'
                                        )),

                                INDEX idx_account_tokens_expiry (expires_at, used_at)
) ENGINE=InnoDB;


-- END OF SCHEMA
-- Expected table count: 24