
package com.clinic.management.clinicaltest.service;

import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.branch.entity.Branch;
import com.clinic.management.clinicaltest.dto.ClinicalTestTypeResponse;
import com.clinic.management.clinicaltest.entity.ClinicalTestType;
import com.clinic.management.clinicaltest.repository.ClinicalTestTypeRepository;
import com.clinic.management.common.enums.UserRole;
import com.clinic.management.doctor.entity.Doctor;
import com.clinic.management.doctor.repository.DoctorRepository;
import com.clinic.management.receptionist.entity.Receptionist;
import com.clinic.management.receptionist.repository.ReceptionistRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ClinicalTestTypeService {

    private final ClinicalTestTypeRepository clinicalTestTypeRepository;
    private final DoctorRepository doctorRepository;
    private final ReceptionistRepository receptionistRepository;

    public ClinicalTestTypeService(
            ClinicalTestTypeRepository clinicalTestTypeRepository,
            DoctorRepository doctorRepository,
            ReceptionistRepository receptionistRepository
    ) {
        this.clinicalTestTypeRepository = clinicalTestTypeRepository;
        this.doctorRepository = doctorRepository;
        this.receptionistRepository = receptionistRepository;
    }

    public List<ClinicalTestTypeResponse> getActiveClinicalTestTypes(
            UserAccount actor
    ) {
        if (actor == null || !actor.isActive()) {
            throw new IllegalArgumentException(
                    "An active authenticated account is required."
            );
        }

        Branch branch;

        if (actor.getRole() == UserRole.DOCTOR) {
            Doctor doctor = doctorRepository
                    .findByUserAccountUserAccountId(actor.getUserAccountId())
                    .filter(Doctor::isActive)
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "No active Doctor profile is linked to this account."
                            )
                    );

            branch = doctor.getBranch();

        } else if (actor.getRole() == UserRole.RECEPTIONIST) {
            Receptionist receptionist = receptionistRepository
                    .findByUserAccountUserAccountId(actor.getUserAccountId())
                    .filter(Receptionist::isActive)
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "No active Receptionist profile is linked to this account."
                            )
                    );

            branch = receptionist.getBranch();

        } else {
            throw new IllegalArgumentException(
                    "Only Doctors and Receptionists can view the clinical test catalogue."
            );
        }

        if (branch == null || !branch.isActive()) {
            throw new IllegalArgumentException(
                    "The assigned Branch is inactive or unavailable."
            );
        }

        return clinicalTestTypeRepository
                .findAllByBranchAndActiveTrue(branch)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private ClinicalTestTypeResponse toResponse(
            ClinicalTestType clinicalTestType
    ) {
        return new ClinicalTestTypeResponse(
                clinicalTestType.getClinicalTestTypeId(),
                clinicalTestType.getTestName(),
                clinicalTestType.getDescription(),
                clinicalTestType.getStandardPrice()
        );
    }
}
