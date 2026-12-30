package com.petsaas.backend.clinical;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface MedicalNoteRepository extends JpaRepository<MedicalNote, Long> {
    List<MedicalNote> findByPetId(Long petId);
    List<MedicalNote> findAllByPet_Customer_Clinic_Id(Long clinicId);
    List<MedicalNote> findAllByPet_IdAndPet_Customer_Clinic_Id(Long petId, Long clinicId);
    Optional<MedicalNote> findByIdAndPet_Customer_Clinic_Id(Long id, Long clinicId);
}
