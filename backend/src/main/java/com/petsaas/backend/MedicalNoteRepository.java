package com.petsaas.backend;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface MedicalNoteRepository extends JpaRepository<MedicalNote, Long> {
    List<MedicalNote> findByPetId(Long petId);
}
