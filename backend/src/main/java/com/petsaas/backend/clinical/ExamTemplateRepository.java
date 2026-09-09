package com.petsaas.backend.clinical;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ExamTemplateRepository extends JpaRepository<ExamTemplate, Long> {
    List<ExamTemplate> findBySpeciesIgnoreCase(String species);
}
