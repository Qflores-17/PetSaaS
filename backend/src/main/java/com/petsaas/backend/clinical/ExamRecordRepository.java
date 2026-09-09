package com.petsaas.backend.clinical;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ExamRecordRepository extends JpaRepository<ExamRecord, Long> {
    List<ExamRecord> findByPetId(Long petId);
}
