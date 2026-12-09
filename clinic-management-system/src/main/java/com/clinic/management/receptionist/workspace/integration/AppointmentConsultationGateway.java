package com.clinic.management.receptionist.workspace.integration;

import com.clinic.management.receptionist.workspace.entity.RcptAppointment;
import com.clinic.management.receptionist.workspace.entity.AppointmentStatus;
import com.clinic.management.receptionist.workspace.repository.RcptAppointmentRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Real {@link ConsultationGateway}: reads the appointments table. COMPLETED = consultation finished. */
@Component
public class AppointmentConsultationGateway implements ConsultationGateway {

    private final RcptAppointmentRepository appointmentRepository;

    public AppointmentConsultationGateway(RcptAppointmentRepository appointmentRepository) {
        this.appointmentRepository = appointmentRepository;
    }

    @Override
    public Optional<ConsultationInfo> findConsultation(Long appointmentId) {
        if (appointmentId == null) {
            return Optional.empty();
        }
        return appointmentRepository.findById(appointmentId)
                .map((RcptAppointment a) -> new ConsultationInfo(a.getId(), a.getPatientId(),
                        a.getStatus() == AppointmentStatus.COMPLETED));
    }
}
