package com.petsaas.backend.clinical;

import com.petsaas.backend.clinic.ClinicRepository;
import com.petsaas.backend.staff.StaffPrincipal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import static com.petsaas.backend.security.ClinicAccess.requireClinicId;

@RestController
@RequestMapping("/api/exam-templates")
@CrossOrigin(origins = "${APP_CORS_ORIGIN:http://localhost:5173}")
public class ExamTemplateController {
    private final ExamTemplateRepository templates;
    private final ExamRecordRepository records;
    private final ClinicRepository clinics;

    public ExamTemplateController(ExamTemplateRepository templates, ExamRecordRepository records, ClinicRepository clinics) {
        this.templates = templates; this.records = records; this.clinics = clinics;
    }

    public record FieldInput(String label, FieldType fieldType, String options, int displayOrder) {}
    public record TemplateInput(String name, String species, String visitType, List<FieldInput> fields) {}

    @GetMapping
    @Transactional(readOnly = true)
    public List<ExamTemplate> getAllTemplates(@RequestParam(required = false) String species,
            @AuthenticationPrincipal StaffPrincipal staff) {
        Long clinicId = requireClinicId(staff);
        return species == null ? templates.findAllByClinic_Id(clinicId)
            : templates.findAllByClinic_IdAndSpeciesIgnoreCase(clinicId, species);
    }

    @GetMapping("/{id}")
    public ExamTemplate getTemplate(@PathVariable Long id, @AuthenticationPrincipal StaffPrincipal staff) {
        return templates.findByIdAndClinic_Id(id, requireClinicId(staff))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Exam template not found"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public ExamTemplate createTemplate(@RequestBody TemplateInput input, @AuthenticationPrincipal StaffPrincipal staff) {
        Long clinicId = requireClinicId(staff);
        ExamTemplate template = new ExamTemplate();
        template.setClinic(clinics.findById(clinicId).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.FORBIDDEN, "Clinic membership required")));
        copyFields(template, input);
        return templates.save(template);
    }

    @PutMapping("/{id}")
    @Transactional
    public ExamTemplate updateTemplate(@PathVariable Long id, @RequestBody TemplateInput input,
            @AuthenticationPrincipal StaffPrincipal staff) {
        ExamTemplate template = mutableTemplate(id, requireClinicId(staff));
        copyFields(template, input);
        return templates.save(template);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void deleteTemplate(@PathVariable Long id, @AuthenticationPrincipal StaffPrincipal staff) {
        templates.delete(mutableTemplate(id, requireClinicId(staff)));
    }

    private ExamTemplate mutableTemplate(Long id, Long clinicId) {
        ExamTemplate template = templates.lockScoped(id, clinicId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Exam template not found"));
        if (records.existsByTemplate_Id(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Template has recorded exams; create a new template instead");
        }
        return template;
    }

    private void copyFields(ExamTemplate target, TemplateInput input) {
        if (input.name() == null || input.name().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Template name is required");
        }
        target.setName(input.name());
        target.setSpecies(input.species());
        target.setVisitType(input.visitType());
        target.getFields().clear();
        if (input.fields() == null) return;
        for (FieldInput source : input.fields()) {
            if (source == null || source.label() == null || source.label().isBlank() || source.fieldType() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Field label and type are required");
            }
            ExamField field = new ExamField();
            field.setTemplate(target);
            field.setLabel(source.label());
            field.setFieldType(source.fieldType());
            field.setOptions(source.options());
            field.setDisplayOrder(source.displayOrder());
            target.getFields().add(field);
        }
    }
}
