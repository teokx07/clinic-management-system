
package com.clinic.management.doctor.repository;

import com.clinic.management.common.enums.ClinicDayOfWeek;
import com.clinic.management.doctor.entity.DoctorSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DoctorScheduleRepository
        extends JpaRepository<DoctorSchedule, Long> {

    List<DoctorSchedule> findAllByDoctorDoctorIdAndActiveTrue(
            Long doctorId
    );

    List<DoctorSchedule> findAllByDoctorDoctorIdAndDayOfWeekAndActiveTrue(
            Long doctorId,
            ClinicDayOfWeek dayOfWeek
    );

    List<DoctorSchedule> findAllByDoctorDoctorId(
            Long doctorId
    );
}
