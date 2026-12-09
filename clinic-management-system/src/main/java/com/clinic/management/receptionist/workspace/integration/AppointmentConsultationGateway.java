package com.clinic.management.receptionist.workspace.integration;

import com.clinic.management.appointment.entity.Appointment;
import com.clinic.management.appointment.repository.AppointmentRepository;
import com.clinic.management.common.enums.AppointmentStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Component
public class AppointmentConsultationGateway implements ConsultationGateway {

    private final AppointmentRepository appointmentRepository;

    public AppointmentConsultationGateway(AppointmentRepository appointmentRepository) {
        this.appointmentRepository = appointmentRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ConsultationInfo> findConsultation(Long appointmentId) {
        if (appointmentId == null) {
            return Optional.empty();
        }
        return appointmentRepository.findById(appointmentId)
                .map((Appointment a) -> new ConsultationInfo(
                        a.getAppointmentId(),
                        a.getPatient().getPatientId(),
                        a.getStatus() == AppointmentStatus.COMPLETED));
    }
}