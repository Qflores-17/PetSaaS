package com.petsaas.backend.scheduling;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    List<Appointment> findByPetId(Long petId);

    boolean existsByPetIdAndScheduledAt(Long petId, LocalDateTime scheduledAt);

    boolean existsByPetIdAndScheduledAtAndIdNot(Long petId, LocalDateTime scheduledAt, Long id);
}
