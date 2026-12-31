package com.petsaas.backend.clinical;

import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ExamTemplateRepository extends JpaRepository<ExamTemplate, Long> {
    List<ExamTemplate> findAllByClinic_Id(Long clinicId);
    List<ExamTemplate> findAllByClinic_IdAndSpeciesIgnoreCase(Long clinicId, String species);
    Optional<ExamTemplate> findByIdAndClinic_Id(Long id, Long clinicId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from ExamTemplate t where t.id = :id and t.clinic.id = :clinicId")
    Optional<ExamTemplate> lockScoped(@Param("id") Long id, @Param("clinicId") Long clinicId);
}
