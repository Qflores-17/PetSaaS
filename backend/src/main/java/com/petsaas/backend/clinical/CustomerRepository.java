package com.petsaas.backend.clinical;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
    List<Customer> findAllByClinic_Id(Long clinicId);
    Optional<Customer> findByIdAndClinic_Id(Long id, Long clinicId);
}
