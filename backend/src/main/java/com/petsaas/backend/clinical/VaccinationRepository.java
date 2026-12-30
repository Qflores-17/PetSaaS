package com.petsaas.backend.clinical;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface VaccinationRepository extends JpaRepository<Vaccination, Long> {
    List<Vaccination> findByPetId(Long petId);
    List<Vaccination> findAllByPet_Customer_Clinic_Id(Long clinicId);
    List<Vaccination> findAllByPet_IdAndPet_Customer_Clinic_Id(Long petId, Long clinicId);
    Optional<Vaccination> findByIdAndPet_Customer_Clinic_Id(Long id, Long clinicId);
}
