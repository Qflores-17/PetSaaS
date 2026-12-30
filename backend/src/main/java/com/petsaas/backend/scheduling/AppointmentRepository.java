package com.petsaas.backend.scheduling;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    List<Appointment> findByPetId(Long petId);
    List<Appointment> findAllByPet_Customer_Clinic_Id(Long clinicId);
    List<Appointment> findAllByPet_IdAndPet_Customer_Clinic_Id(Long petId, Long clinicId);
    Optional<Appointment> findByIdAndPet_Customer_Clinic_Id(Long id, Long clinicId);

    boolean existsByPetIdAndScheduledAt(Long petId, LocalDateTime scheduledAt);

    boolean existsByPetIdAndScheduledAtAndIdNot(Long petId, LocalDateTime scheduledAt, Long id);
}
