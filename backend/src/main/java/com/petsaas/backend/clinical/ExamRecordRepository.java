package com.petsaas.backend.clinical;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExamRecordRepository extends JpaRepository<ExamRecord, Long> {
    List<ExamRecord> findAllByPet_Customer_Clinic_IdAndTemplate_Clinic_Id(Long clinicId, Long templateClinicId);
    List<ExamRecord> findAllByPet_IdAndPet_Customer_Clinic_IdAndTemplate_Clinic_Id(Long petId, Long clinicId, Long templateClinicId);
    Optional<ExamRecord> findByIdAndPet_Customer_Clinic_IdAndTemplate_Clinic_Id(Long id, Long clinicId, Long templateClinicId);
    boolean existsByTemplate_Id(Long templateId);
}
