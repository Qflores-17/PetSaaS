package com.petsaas.backend.clinical;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ExamFieldRepository extends JpaRepository<ExamField, Long> {
    List<ExamField> findByTemplateIdOrderByDisplayOrderAsc(Long templateId);
}
