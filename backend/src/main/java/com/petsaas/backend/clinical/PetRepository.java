package com.petsaas.backend.clinical;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PetRepository extends JpaRepository<Pet, Long> {
    List<Pet> findByCustomerId(Long customerId);
    List<Pet> findAllByCustomer_Clinic_Id(Long clinicId);
    List<Pet> findAllByCustomer_IdAndCustomer_Clinic_Id(Long customerId, Long clinicId);
    Optional<Pet> findByIdAndCustomer_Clinic_Id(Long id, Long clinicId);
}
