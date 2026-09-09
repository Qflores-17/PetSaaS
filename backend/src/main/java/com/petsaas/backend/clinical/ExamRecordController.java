package com.petsaas.backend.clinical;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.petsaas.backend.scheduling.AppointmentRepository;

@RestController
@RequestMapping("/api/exam-records")
@CrossOrigin(origins = "${APP_CORS_ORIGIN:http://localhost:5173}")
public class ExamRecordController {

    private final ExamRecordRepository examRecordRepository;
    private final ExamTemplateRepository examTemplateRepository;
    private final ExamFieldRepository examFieldRepository;
    private final PetRepository petRepository;
    private final AppointmentRepository appointmentRepository;

    public ExamRecordController(ExamRecordRepository examRecordRepository,
            ExamTemplateRepository examTemplateRepository,
            ExamFieldRepository examFieldRepository,
            PetRepository petRepository,
            AppointmentRepository appointmentRepository) {
        this.examRecordRepository = examRecordRepository;
        this.examTemplateRepository = examTemplateRepository;
        this.examFieldRepository = examFieldRepository;
        this.petRepository = petRepository;
        this.appointmentRepository = appointmentRepository;
    }

    @GetMapping
    public List<ExamRecord> getAllExamRecords(@RequestParam(required = false) Long petId) {
        return petId == null ? examRecordRepository.findAll() : examRecordRepository.findByPetId(petId);
    }

    @GetMapping("/{id}")
    public ExamRecord getExamRecord(@PathVariable Long id) {
        return examRecordRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Exam record not found"));
    }

    // Fill out an exam in one request, e.g.:
    // { "pet": {"id": 1}, "template": {"id": 3}, "appointment": {"id": 12},
    //   "answers": [ {"field": {"id": 7}, "value": "101.2"}, {"field": {"id": 8}, "value": "Normal"} ] }
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExamRecord createExamRecord(@RequestBody ExamRecord examRecord) {
        examRecord.setPet(resolvePet(examRecord.getPet()));
        examRecord.setTemplate(resolveTemplate(examRecord.getTemplate()));
        examRecord.setAppointment(resolveOptionalAppointment(examRecord.getAppointment()));

        if (examRecord.getRecordedAt() == null) {
            examRecord.setRecordedAt(LocalDateTime.now());
        }

        if (examRecord.getAnswers() != null) {
            examRecord.getAnswers().forEach(answer -> {
                answer.setExamRecord(examRecord);
                answer.setField(resolveField(answer.getField()));
            });
        }

        return examRecordRepository.save(examRecord);
    }

    private Pet resolvePet(Pet pet) {
        if (pet == null || pet.getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A pet id is required");
        }
        return petRepository.findById(pet.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pet not found"));
    }

    private ExamTemplate resolveTemplate(ExamTemplate template) {
        if (template == null || template.getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A template id is required");
        }
        return examTemplateRepository.findById(template.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Exam template not found"));
    }

    private com.petsaas.backend.scheduling.Appointment resolveOptionalAppointment(
            com.petsaas.backend.scheduling.Appointment appointment) {
        if (appointment == null || appointment.getId() == null) {
            return null;
        }
        return appointmentRepository.findById(appointment.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Appointment not found"));
    }

    private ExamField resolveField(ExamField field) {
        if (field == null || field.getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A field id is required for each answer");
        }
        return examFieldRepository.findById(field.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Exam field not found"));
    }
}
