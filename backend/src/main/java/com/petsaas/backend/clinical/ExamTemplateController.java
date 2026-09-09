package com.petsaas.backend.clinical;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/exam-templates")
@CrossOrigin(origins = "${APP_CORS_ORIGIN:http://localhost:5173}")
public class ExamTemplateController {

    private final ExamTemplateRepository examTemplateRepository;

    public ExamTemplateController(ExamTemplateRepository examTemplateRepository) {
        this.examTemplateRepository = examTemplateRepository;
    }

    @GetMapping
    public List<ExamTemplate> getAllTemplates(@RequestParam(required = false) String species) {
        return species == null ? examTemplateRepository.findAll()
                : examTemplateRepository.findBySpeciesIgnoreCase(species);
    }

    @GetMapping("/{id}")
    public ExamTemplate getTemplate(@PathVariable Long id) {
        return examTemplateRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Exam template not found"));
    }

    // Send the whole template with its fields array in one request, e.g.:
    // { "name": "Canine Annual Wellness", "species": "Dog", "visitType": "Wellness",
    //   "fields": [
    //     { "label": "Temperature (F)", "fieldType": "TEXT", "displayOrder": 1 },
    //     { "label": "Heart/Lungs", "fieldType": "DROPDOWN", "options": "Normal,Murmur,Irregular", "displayOrder": 2 },
    //     { "label": "Fleas/ticks seen", "fieldType": "CHECKBOX", "displayOrder": 3 }
    //   ]
    // }
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExamTemplate createTemplate(@RequestBody ExamTemplate template) {
        linkFieldsToTemplate(template);
        return examTemplateRepository.save(template);
    }

    @PutMapping("/{id}")
    public ExamTemplate updateTemplate(@PathVariable Long id, @RequestBody ExamTemplate updated) {
        ExamTemplate template = getTemplate(id);
        template.setName(updated.getName());
        template.setSpecies(updated.getSpecies());
        template.setVisitType(updated.getVisitType());

        // Replace the whole field list rather than trying to diff it - simplest correct
        // behavior for an admin-style "edit this template" screen.
        template.getFields().clear();
        if (updated.getFields() != null) {
            updated.getFields().forEach(field -> {
                field.setTemplate(template);
                template.getFields().add(field);
            });
        }
        return examTemplateRepository.save(template);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTemplate(@PathVariable Long id) {
        if (!examTemplateRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Exam template not found");
        }
        examTemplateRepository.deleteById(id);
    }

    private void linkFieldsToTemplate(ExamTemplate template) {
        if (template.getFields() != null) {
            template.getFields().forEach(field -> field.setTemplate(template));
        }
    }
}
