# Clinic Management System

## 1. Project Overview

The Clinic Management System is a web-based application designed to manage the daily operations of a multi-branch clinic.

The system manages patient accounts, doctors, receptionists, appointments, clinical tests, medical records, prescriptions, medicine inventory, automatic medicine dispensing, billing, payments and notifications.

The system has exactly three user roles:

1. Patient
2. Doctor
3. Receptionist

There is no Pharmacist role.

The Receptionist manages medicine inventory and clinical test result updates. Medicine dispensing is handled automatically by the system after a doctor creates a prescription.

## 2. Technology Stack

### Backend
- Java 25
- Spring Boot
- Spring MVC
- Spring Data JPA
- Hibernate
- Spring Security
- Spring Validation
- Maven

### Frontend
- HTML
- CSS
- JavaScript
- Thymeleaf

### Database
- MySQL

### Other
- Spring Mail
- BCrypt password hashing

## 3. User Roles and Responsibilities

### 3.1 Patient

Patients can:

- Register an account.
- Verify email addresses.
- Log in and log out.
- Reset passwords.
- View and update permitted personal information.
- View clinic branches.
- View doctors and availability.
- Book appointments.
- Select appointment visit types.
- Reschedule appointments according to business rules.
- Cancel their own appointments according to business rules.
- View appointment history.
- View their own finalized medical records.
- View their own prescriptions.
- View their own bills.
- Make payments.
- View payment history and receipts.
- View notifications.
- Mark notifications as read.

Patients cannot:

- Access other patients' information.
- Create or modify clinical records.
- Create or modify prescriptions.
- Manually change appointment statuses.
- Modify inventory.
- Manually dispense medicines.
- Modify bills or payment records.
- Change their own user role.
- Access staff management functions.

### 3.2 Doctor

Doctors can:

- Log in and log out.
- View and update permitted profile information.
- View their assigned branch.
- View their own appointment schedules.
- View appointments assigned to them.
- View authorized patient information.
- Start and update medical records.
- Select required clinical tests.
- Save medical records awaiting test results.
- Receive notifications when test results are updated.
- Receive notifications when all requested tests are completed.
- Review clinical test results.
- Complete medical records.
- Enter diagnoses.
- Enter treatment information.
- Enter other clinical findings.
- Finalize medical records.
- Amend finalized medical records according to versioning rules.
- Create prescriptions for medical records.
- Add prescription items.
- View prescription and dispensing information.
- Receive relevant notifications.

Doctors cannot:

- Access unrelated doctors' private appointments.
- Modify another doctor's profile or branch assignment.
- Manage medicine inventory.
- Manually dispense medicine.
- Process payments.
- Modify bills.
- Manage receptionist accounts.
- Change their own role.

### 3.3 Receptionist

Receptionists can:

- Log in and log out.
- View and update permitted profile information.
- Register walk-in patients.
- Search existing patients.
- Update permitted administrative patient information.
- Manage appointments within their assigned branch.
- View doctor schedules and appointment availability.
- Book appointments on behalf of patients.
- Reschedule and cancel appointments according to business rules.
- Receive clinical test requests associated with medical records.
- View all tests requested by doctors.
- Update individual clinical test results and statuses.
- View test completion progress.
- Manage the medicine catalogue where authorized.
- Manage branch medicine inventory.
- Add medicine batches.
- Record batch numbers and expiry dates.
- Update stock quantities.
- Configure low-stock thresholds.
- Monitor low-stock medicines.
- Monitor expired and soon-to-expire medicines.
- View dispensing history.
- Manage billing.
- View generated bills.
- Process payments.
- Generate receipts.
- View payment history.
- View branch statistics.
- Receive notifications.

Receptionists cannot:

- Create diagnoses.
- Create or modify medical records.
- Create or modify prescriptions.
- Manually dispense medicine.
- Override automatic dispensing quantities.
- Modify finalized clinical information.
- Access another branch's restricted operational information.
- Change their own role.

**Important:** Medicine dispensing is automatic. Receptionists only manage inventory and clinical test result updates.

## 4. Core System Modules

### 4.1 Account Management

- Patient registration.
- Email verification.
- Login and logout.
- Password reset.
- Account activation and deactivation.
- Role management.
- Patient account linking.
- Account token management.

Patient accounts can be linked to existing patient profiles after successful email verification.

Account linking must preserve the existing patient ID and associated appointments, medical records, prescriptions, bills and payments.

The system must not automatically link patient profiles based only on matching email addresses or phone numbers.

### 4.2 Branch Management

- Create and manage clinic branches.
- Maintain branch information.
- Assign doctors to branches.
- Assign receptionists to branches.
- Restrict operational access according to branch assignment.
- Maintain branch-specific appointments and inventory.

### 4.3 Patient Management

- Patient registration.
- Patient profile management.
- Walk-in patient registration.
- Patient search.
- Patient account linking.
- Patient appointment history.
- Patient medical information.

Walk-in patients can exist without an online user account.

### 4.4 Doctor Management

- Doctor profile management.
- Doctor branch assignment.
- Doctor availability.
- Doctor appointment schedules.
- Doctor appointment history.

### 4.5 Appointment Management

Patients and receptionists can create appointments.

The appointment booking process requires:

- Patient.
- Branch.
- Doctor.
- Appointment date.
- Appointment start time.
- Visit type.

#### Visit Types

The system has exactly two visit types:

| Visit Type | Duration | Appointment Blocks |
|---|---:|---:|
| Standard | 15 minutes | 1 block |
| Long | 30 minutes | 2 consecutive blocks |

Each appointment block represents 15 minutes.

The visit type determines the appointment duration.

The system must:

- Display available appointment slots.
- Check doctor availability.
- Check existing appointments.
- Reserve the required number of consecutive blocks.
- Prevent overlapping appointments.
- Calculate appointment end time based on visit type.
- Store the selected visit type.

A Long appointment requires two consecutive available blocks.

For example, a Long appointment starting at 09:00 occupies 09:00–09:30. Another appointment cannot overlap either block.

#### Appointment Functions

- Patient appointment booking.
- Receptionist appointment booking.
- Appointment rescheduling.
- Appointment cancellation.
- Doctor appointment schedules.
- Patient appointment history.
- Appointment availability checking.
- Appointment status management.

Booking is automatically confirmed after all booking requirements are satisfied.

There is no separate approval process or reservation expiry workflow.

Appointment statuses:

- `CONFIRMED`
- `CANCELLED`
- `NO_SHOW`
- `AWAITING_TEST_RESULTS`
- `COMPLETED`

These existing enum values must be preserved.

### 4.6 Medical Record Management

Medical records are created and managed by doctors.

The medical record workflow is divided into two main stages.

#### Stage 1: Initial Consultation and Test Requests

1. Doctor opens the patient's appointment.
2. Doctor starts the medical record.
3. Doctor assesses the patient.
4. Doctor selects the required clinical tests.
5. Doctor saves the medical record.
6. Medical record status becomes `AWAITING_TEST_RESULTS`.
7. Requested tests become available to the Receptionist.

At this stage, the doctor has not completed the final diagnosis and treatment information.

#### Stage 2: Test Completion and Medical Record Finalization

1. Receptionist receives the requested clinical tests.
2. Receptionist updates each test individually.
3. The system records the test results and completion status.
4. The system sends a notification to the doctor whenever a test is updated.
5. The system checks whether all requested tests are completed.
6. When all tests are completed, the doctor receives a notification.
7. Doctor reviews the results.
8. Doctor fills in the diagnosis.
9. Doctor fills in treatment information.
10. Doctor completes the remaining clinical fields.
11. Doctor finalizes the medical record.

The medical record must remain `AWAITING_TEST_RESULTS` until all requested tests have been completed.

If no clinical tests are requested, the doctor can proceed with completing the medical record without waiting for test results.

#### Medical Record Functions

- Create medical records.
- Update medical records.
- Select clinical tests.
- View requested tests.
- Track test completion.
- Record diagnoses.
- Record treatment information.
- Record clinical findings.
- Finalize medical records.
- Amend finalized records according to versioning rules.
- Maintain medical record history.

Patients can view their own finalized medical records.

Receptionists cannot create diagnoses or modify clinical records.

### 4.7 Clinical Test Management

Clinical tests are selected by doctors as part of the medical record.

#### Doctor Functions

- View clinical test catalogue.
- Select required tests.
- Associate tests with the medical record.
- Save test requests.
- Review test results.
- Receive notifications when tests are updated.
- Receive notification when all requested tests are completed.

#### Receptionist Functions

- View requested tests.
- View associated medical records.
- View patient and appointment information needed for test administration.
- Update individual test statuses.
- Enter test results.
- Save test completion information.

#### Clinical Test Rules

- Every test request must belong to a medical record.
- Every test must be associated with the correct patient and appointment.
- Receptionists can update test results but cannot modify diagnoses or treatment.
- Each requested test must be tracked independently.
- A medical record cannot proceed to finalization while required tests remain incomplete.
- The doctor must review the results before completing the medical record.
- Every test update must trigger a notification to the responsible doctor.
- Completion of all requested tests must trigger a notification to the doctor.

### 4.8 Prescription Management

Prescriptions are created by doctors after the medical record has been completed.

#### Prescription Workflow

1. Doctor opens the completed medical record.
2. Doctor creates a prescription associated with that medical record.
3. Doctor adds prescription items.
4. Doctor specifies the required medicine information.
5. Prescription is saved.
6. The system initiates automatic dispensing.

#### Prescription Item Information

- Medicine.
- Dosage.
- Frequency.
- Duration.
- Prescribed quantity.
- Instructions.

#### Prescription Rules

- Prescriptions must belong to the correct medical record.
- Prescriptions must be associated with the correct appointment, patient and doctor.
- Prescription items must reference valid medicines.
- Prescription history must be retained.
- Prescription amendments must preserve historical dispensing information.
- Only active and current prescriptions can be dispensed.

Prescription statuses:

- `ACTIVE`
- `CANCELLED`

Prescription item dispensing statuses:

- `NOT_DISPENSED`
- `PARTIALLY_DISPENSED`
- `FULLY_DISPENSED`

### 4.9 Medical Inventory Management

Medicine inventory is managed by the Receptionist.

The inventory is separated by clinic branch.

#### Medication Catalogue

- Maintain centralized medication information.
- Store medication names.
- Store descriptions.
- Store measurement units.
- Store standard prices.
- Activate or deactivate medications.

#### Branch Inventory

- Maintain branch-specific medicine stock.
- Add inventory batches.
- Record batch numbers.
- Record expiry dates.
- Track available quantities.
- Configure low-stock thresholds.
- Update inventory quantities.
- View branch inventory.
- Identify low-stock medicines.
- Identify expired and soon-to-expire batches.

The same medicine can have multiple inventory batches with different expiry dates.

#### Stock Management

- Record stock additions.
- Record stock adjustments.
- Record stock reductions.
- Record expired medicine write-offs.
- Maintain stock movement history.
- Track responsible receptionist.
- Track affected medicine and batch.
- Track quantities before and after adjustments.
- Record reasons for stock movements.

Stock changes must be traceable rather than silently overwriting quantities.

### 4.10 Automatic Medicine Dispensing

Medicine dispensing is performed automatically by the system after a doctor creates a prescription and its items.

The Receptionist does not manually dispense medicines.

#### Automatic Dispensing Workflow

1. Doctor saves the prescription.
2. System retrieves the prescription items.
3. System validates the prescription.
4. System identifies the branch associated with the prescription.
5. System checks available medicine inventory.
6. System selects eligible inventory batches.
7. System prioritizes batches with the earliest expiry dates (FEFO).
8. System determines the quantity available for each prescribed item.
9. System dispenses the available quantity.
10. System deducts the dispensed quantity from inventory.
11. System creates dispensing records.
12. System updates prescription item dispensing statuses.
13. System makes actual dispensing quantities available for billing.

#### Full Dispensing

When sufficient stock is available:

- The full prescribed quantity is dispensed.
- Inventory is deducted by the prescribed quantity.
- Dispensing status becomes `FULLY_DISPENSED`.

#### Partial Dispensing

When available stock is lower than the prescribed quantity:

- The system dispenses the available quantity.
- Inventory is deducted only by the actual dispensed quantity.
- Dispensing status becomes `PARTIALLY_DISPENSED`.
- The remaining prescribed quantity is recorded.

Example:

| Description | Quantity |
|---|---:|
| Prescribed quantity | 10 |
| Available stock | 6 |
| Actual dispensed quantity | 6 |
| Remaining quantity | 4 |
| Quantity charged | 6 |

If the medicine costs RM2 per unit, the medicine charge is RM12, not RM20.

#### No Stock Available

When no eligible stock exists:

- Nothing is dispensed.
- No inventory is deducted.
- Dispensing quantity remains zero.
- The item remains `NOT_DISPENSED`.
- No medicine charge is added to the bill for that item.

#### Dispensing Rules

- Only active and current prescriptions can be dispensed.
- Dispensing must use inventory from the correct branch.
- Expired medicine cannot be dispensed.
- The system must not dispense more than the prescribed quantity.
- The system must not deduct more stock than is available.
- Partial dispensing is supported.
- Dispensing records must be created for actual quantities dispensed.
- Inventory deductions and dispensing records must be transactional.
- Repeated processing must not duplicate dispensing quantities.
- Only actual dispensed quantities can be charged.

### 4.11 Billing Management

Bills are generated for the patient's appointment and applicable services.

Possible bill items include:

- Consultation charges.
- Clinical test charges.
- Medicine charges.
- Other applicable clinic services.

#### Medicine Billing Rules

Medicine charges must be calculated using actual dispensed quantities.

Formula:

`Medicine Charge = Actual Dispensed Quantity × Unit Price`

Example:

- Prescribed quantity: 10.
- Actual dispensed quantity: 6.
- Unit price: RM2.
- Medicine charge: RM12.

The system must never charge for the four units that were not dispensed.

If no medicine is dispensed, no medicine charge is added.

Clinical test charges must reflect the applicable tests performed according to clinic billing rules.

#### Billing Functions

- Generate bills.
- Associate bills with patients.
- Associate bills with appointments.
- Create bill items.
- Calculate bill totals.
- Track bill status.
- View patient bills.
- View billing history.

### 4.12 Payment Management

- Process payments.
- Associate payments with bills.
- Maintain payment references.
- Record payment methods.
- Track payment statuses.
- View payment history.
- Generate receipts.

Payment status must reflect the actual payment processing result.

A payment must not be marked successful simply because a payment request was submitted.

The bill must reflect the actual paid amount and outstanding balance.

### 4.13 Notification Management

The system generates notifications for relevant users.

Examples:

- Appointment notifications.
- Clinical test update notifications.
- All clinical tests completed notifications.
- Prescription-related notifications where applicable.
- Payment-related notifications.
- Other relevant clinic notifications.

For clinical tests:

- Every test update notifies the responsible doctor.
- Completion of all requested tests notifies the doctor that the medical record is ready for review.

Users can:

- View notifications.
- View unread notifications.
- Mark individual notifications as read.
- Mark all notifications as read.
- View unread notification counts.

## 5. Complete End-to-End Workflow

```text
PATIENT
  |
  v
Book Appointment
  |
  +--> Select Branch
  +--> Select Doctor
  +--> Select Date and Time
  +--> Select Visit Type
         |
         +--> Standard: 15 minutes
         |
         +--> Long: 30 minutes
  |
  v
System Checks Availability
  |
  v
Appointment CONFIRMED
  |
  v
DOCTOR
  |
  v
Conduct Consultation
  |
  v
Create Medical Record
  |
  v
Select Required Clinical Tests
  |
  v
Save Medical Record
  |
  v
Medical Record AWAITING_TEST_RESULTS
  |
  v
RECEPTIONIST
  |
  v
Receive Requested Tests
  |
  v
Update Each Test and Result
  |
  v
System Notifies Doctor
  |
  v
System Checks All Tests
  |
  +--> Tests Incomplete: Continue Waiting
  |
  +--> All Tests Complete: Notify Doctor
                              |
                              v
                            DOCTOR
                              |
                              v
                      Review Test Results
                              |
                              v
                    Complete Medical Record
                              |
                              v
                       Finalize Record
                              |
                              v
                     Create Prescription
                              |
                              v
                     Add Prescription Items
                              |
                              v
                     AUTOMATIC DISPENSING
                              |
                  +-----------+-----------+
                  |           |           |
                  v           v           v
                Full       Partial      No Stock
              Dispensing  Dispensing   Dispensing
                  |           |           |
                  +-----------+-----------+
                              |
                              v
                       Create Dispensing Records
                              |
                              v
                       Update Inventory
                              |
                              v
                         GENERATE BILL
                              |
               +--------------+--------------+
               |              |              |
               v              v              v
           Consultation    Clinical Tests   Actual
              Charges        Charges       Medicine
                                             Charges
               |              |              |
               +--------------+--------------+
                              |
                              v
                         PATIENT PAYMENT
                              |
                              v
                     Verify Payment Result
                              |
                              v
                      Update Bill and Payment
                              |
                              v
                       Generate Receipt
```

If no clinical tests are required, the doctor can proceed directly to completing the medical record.

If no prescription is required, the system skips prescription and dispensing and proceeds to billing.

## 6. Important Business Rules

### Appointment Rules

- Standard appointments occupy one 15-minute block.
- Long appointments occupy two consecutive 15-minute blocks.
- Appointment duration is determined by visit type.
- Overlapping appointments are prohibited.
- Booking is automatically confirmed after successful validation.
- Patients can only manage their own appointments.
- Receptionists can manage appointments within their assigned branch.
- Doctors can access their assigned appointments.

### Clinical Test Rules

- Doctors select clinical tests within medical records.
- Receptionists receive all tests requested by the doctor.
- Receptionists update tests individually.
- Each test update generates a notification to the doctor.
- Medical records remain `AWAITING_TEST_RESULTS` while required tests are incomplete.
- The doctor receives notification when all requested tests are completed.
- The doctor reviews results before completing the medical record.

### Medical Record Rules

- Medical records belong to the correct patient and appointment.
- Only authorized doctors can create and modify clinical records.
- Doctors complete diagnosis and treatment information after required test results are available.
- Finalized records follow versioning rules when amended.
- Patients can view their own finalized records.
- Receptionists cannot modify clinical diagnoses or treatment.

### Prescription Rules

- Prescriptions are created by doctors.
- Prescriptions belong to completed medical records.
- Prescription items contain the required medicine information.
- Only active and current prescriptions can be dispensed.
- Prescription history must be preserved.

### Inventory and Dispensing Rules

- Inventory is maintained separately by branch.
- Receptionists manage inventory.
- Dispensing is automatic.
- The system selects eligible medicine batches using FEFO.
- Expired medicine cannot be dispensed.
- Full dispensing is supported.
- Partial dispensing is supported.
- Actual dispensed quantities determine inventory deductions.
- Actual dispensed quantities determine medicine charges.
- Undispensed quantities must never be charged.
- Inventory deductions and dispensing records must remain transactionally consistent.
- Repeated processing must not duplicate dispensing.

### Billing and Payment Rules

- Bills belong to the correct patient and appointment.
- Consultation and test charges follow clinic billing rules.
- Medicine charges are calculated using actual dispensed quantities.
- Payments must be associated with valid bills.
- Payment statuses must reflect actual processing results.
- Payment history must be retained.

### Branch Rules

- Doctors belong to their assigned branches.
- Receptionists belong to their assigned branches.
- Inventory belongs to its assigned branch.
- Receptionists cannot manage inventory belonging to another branch.
- Appointments and dispensing operations must respect branch assignments.

## 7. Database Structure

Main entities include:

- User Accounts
- Account Tokens
- Branches
- Patients
- Doctors
- Receptionists
- Appointments
- Medical Records
- Medical Record Versions
- Clinical Tests
- Clinical Test Requests
- Clinical Test Results
- Medications
- Medication Inventory
- Prescriptions
- Prescription Items
- Dispensing Records
- Stock Movement Records
- Bills
- Bill Items
- Payments
- Notifications

Relationships must maintain data consistency.

Important relationships:

- Appointment belongs to a patient, doctor and branch.
- Medical record belongs to the correct appointment, patient and doctor.
- Clinical test requests belong to medical records.
- Clinical test results belong to their corresponding test requests.
- Prescription belongs to the medical record.
- Prescription items reference medications.
- Medication inventory belongs to a branch and medication.
- Dispensing records link prescription items to inventory batches.
- Bills belong to patients and appointments.
- Payments belong to bills.

The final database structure must be reconciled against the existing SQL schema and JPA entities before adding or changing tables.

## 8. Project Structure

The backend follows a modular package structure.

```text
com.clinic.management
├── account
│   ├── controller
│   ├── dto
│   ├── entity
│   ├── repository
│   └── service
├── appointment
│   ├── controller
│   ├── dto
│   ├── entity
│   ├── repository
│   └── service
├── bill
├── branch
├── common
│   ├── enums
│   └── exception
├── doctor
├── medicalrecord
├── medication
│   ├── controller
│   ├── dto
│   ├── entity
│   ├── repository
│   └── service
├── notification
├── patient
├── payment
├── prescription
│   ├── controller
│   ├── dto
│   ├── entity
│   ├── repository
│   └── service
├── receptionist
└── security
```

Frontend templates:

```text
templates
├── patient
├── doctor
├── receptionist
├── account
└── common
```

## 9. Configuration and Setup

### Requirements

- Java 25
- Maven
- MySQL
- IntelliJ IDEA or another Java IDE

### Environment Variables

```properties
DB_URL
DB_USERNAME
DB_PASSWORD
MAIL_USERNAME
MAIL_PASSWORD
```

The application uses Hibernate schema validation. The database schema must match the JPA entities.

### Running the Application

1. Clone the repository.
2. Open the project in IntelliJ IDEA.
3. Configure MySQL.
4. Configure environment variables.
5. Build the project with Maven.
6. Run the Spring Boot application.

## 10. Development Priorities

Implementation should follow this sequence:

1. Audit and reconcile existing entities, enums and database schema.
2. Complete DTOs and repositories.
3. Complete service-layer business logic.
4. Complete all controllers and endpoints.
5. Complete account and role workflows.
6. Complete patient, doctor and receptionist workflows.
7. Complete Standard and Long appointment booking and scheduling.
8. Complete medical record management.
9. Complete clinical test requests, receptionist test updates and doctor notifications.
10. Complete prescription management.
11. Implement automatic full and partial medicine dispensing.
12. Ensure inventory deduction and dispensing records are transactional.
13. Complete billing using actual dispensed quantities.
14. Complete payment workflows.
15. Complete notification workflows.
16. Complete role-specific frontend pages.
17. Run compilation and application tests.
18. Perform a complete backend and frontend audit.

## 11. Completion Criteria

The system is complete when:

- All three roles function correctly.
- Patients can book Standard and Long appointments.
- Appointment blocks are allocated correctly.
- Appointment overlaps are prevented.
- Doctors can create medical records and request clinical tests.
- Receptionists can receive and update requested clinical tests.
- Doctors receive notifications for test updates and completion.
- Medical records remain awaiting results until all required tests are completed.
- Doctors can complete and finalize medical records.
- Doctors can create prescriptions and prescription items.
- The system automatically dispenses medicine.
- Full and partial dispensing work correctly.
- Insufficient stock does not cause invalid inventory deductions.
- Dispensing history is maintained.
- Medicine charges use actual dispensed quantities only.
- Clinical test and consultation charges are included according to billing rules.
- Bills and payments work correctly.
- Patients can view their own medical and payment information.
- Branch restrictions and role permissions are enforced.
- All frontend pages connect to the correct backend functions.
- The application compiles and passes required tests.

---

## 12. Definitive Role Structure

| Role | Main Responsibilities |
|---|---|
| Patient | Registration, appointments, personal medical records, bills and payments |
| Doctor | Consultations, clinical test requests, test review, medical records and prescriptions |
| Receptionist | Patient administration, appointments, clinical test result updates, inventory, billing and payments |

**Automatic system responsibility:**

- Appointment duration allocation.
- Appointment availability validation.
- Clinical test completion tracking.
- Doctor notifications for test updates.
- Automatic medicine dispensing.
- Full and partial stock deduction.
- Dispensing record creation.
- Medicine billing based on actual dispensed quantities.

There is no Pharmacist role. The system handles medicine dispensing automatically.