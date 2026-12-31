package com.petsaas.backend.clinical;

import com.petsaas.backend.scheduling.Appointment;
import com.petsaas.backend.scheduling.AppointmentRepository;
import com.petsaas.backend.staff.StaffPrincipal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import static com.petsaas.backend.security.ClinicAccess.requireClinicId;

@RestController
@RequestMapping("/api/exam-records")
@CrossOrigin(origins = "${APP_CORS_ORIGIN:http://localhost:5173}")
public class ExamRecordController {
    private final ExamRecordRepository records;
    private final ExamTemplateRepository templates;
    private final PetRepository pets;
    private final AppointmentRepository appointments;

    public ExamRecordController(ExamRecordRepository records, ExamTemplateRepository templates,
            PetRepository pets, AppointmentRepository appointments) {
        this.records = records; this.templates = templates; this.pets = pets; this.appointments = appointments;
    }

    public record IdRef(Long id) {}
    public record AnswerInput(IdRef field, String value) {}
    public record ExamInput(IdRef pet, IdRef template, IdRef appointment, List<AnswerInput> answers) {}

    @GetMapping
    @Transactional(readOnly = true)
    public List<ExamRecord> getAllExamRecords(@RequestParam(required = false) Long petId,
            @AuthenticationPrincipal StaffPrincipal staff) {
        Long clinicId = requireClinicId(staff);
        List<ExamRecord> scoped = petId == null
            ? records.findAllByPet_Customer_Clinic_IdAndTemplate_Clinic_Id(clinicId, clinicId)
            : records.findAllByPet_IdAndPet_Customer_Clinic_IdAndTemplate_Clinic_Id(petId, clinicId, clinicId);
        return scoped.stream().filter(this::consistent).toList();
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ExamRecord getExamRecord(@PathVariable Long id, @AuthenticationPrincipal StaffPrincipal staff) {
        Long clinicId = requireClinicId(staff);
        return records.findByIdAndPet_Customer_Clinic_IdAndTemplate_Clinic_Id(id, clinicId, clinicId)
            .filter(this::consistent)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Exam record not found"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public ExamRecord createExamRecord(@RequestBody ExamInput input, @AuthenticationPrincipal StaffPrincipal staff) {
        Long clinicId = requireClinicId(staff);
        Long petId = requiredId(input.pet(), "pet");
        Pet pet = pets.findByIdAndCustomer_Clinic_Id(petId, clinicId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pet not found"));
        ExamTemplate template = templates.lockScoped(requiredId(input.template(), "template"), clinicId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Exam template not found"));
        if (template.getSpecies() != null && !template.getSpecies().isBlank()
                && !template.getSpecies().equalsIgnoreCase(pet.getSpecies())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Template species does not match patient");
        }
        Appointment appointment = null;
        if (input.appointment() != null) {
            appointment = appointments.findByIdAndPet_Customer_Clinic_Id(requiredId(input.appointment(), "appointment"), clinicId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found"));
            if (!Objects.equals(appointment.getPet().getId(), petId)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Appointment does not belong to patient");
            }
        }
        ExamRecord record = new ExamRecord();
        record.setPet(pet); record.setTemplate(template); record.setAppointment(appointment);
        record.setRecordedAt(LocalDateTime.now());
        Set<Long> used = new HashSet<>();
        if (input.answers() != null) {
            for (AnswerInput item : input.answers()) {
                if (item == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Answer is required");
                Long fieldId = requiredId(item.field(), "field");
                ExamField field = template.getFields().stream()
                    .filter(f -> Objects.equals(f.getId(), fieldId)).findFirst()
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Field not found in template"));
                if (!used.add(fieldId)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Duplicate answer field");
                ExamAnswer answer = new ExamAnswer();
                answer.setExamRecord(record); answer.setField(field); answer.setValue(item.value());
                record.getAnswers().add(answer);
            }
        }
        return records.save(record);
    }

    private boolean consistent(ExamRecord record) {
        if (record.getAppointment() != null && !Objects.equals(record.getAppointment().getPet().getId(), record.getPet().getId())) return false;
        return record.getAnswers().stream().allMatch(answer ->
            Objects.equals(answer.getField().getTemplate().getId(), record.getTemplate().getId()));
    }

    private Long requiredId(IdRef ref, String label) {
        if (ref == null || ref.id() == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A " + label + " id is required");
        return ref.id();
    }
}
