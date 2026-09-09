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
@RequestMapping("/api/medical-notes")
@CrossOrigin(origins = "${APP_CORS_ORIGIN:http://localhost:5173}")
public class MedicalNoteController {

    private final MedicalNoteRepository medicalNoteRepository;
    private final PetRepository petRepository;

    public MedicalNoteController(MedicalNoteRepository medicalNoteRepository, PetRepository petRepository) {
        this.medicalNoteRepository = medicalNoteRepository;
        this.petRepository = petRepository;
    }

    @GetMapping
    public List<MedicalNote> getAllMedicalNotes(@RequestParam(required = false) Long petId) {
        return petId == null ? medicalNoteRepository.findAll() : medicalNoteRepository.findByPetId(petId);
    }

    @GetMapping("/{id}")
    public MedicalNote getMedicalNote(@PathVariable Long id) {
        return medicalNoteRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Medical note not found"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MedicalNote createMedicalNote(@RequestBody MedicalNote medicalNote) {
        medicalNote.setPet(resolvePet(medicalNote.getPet()));
        return medicalNoteRepository.save(medicalNote);
    }

    @PutMapping("/{id}")
    public MedicalNote updateMedicalNote(@PathVariable Long id, @RequestBody MedicalNote updated) {
        MedicalNote medicalNote = getMedicalNote(id);
        medicalNote.setPet(resolvePet(updated.getPet()));
        medicalNote.setTitle(updated.getTitle());
        medicalNote.setDescription(updated.getDescription());
        medicalNote.setRecordedAt(updated.getRecordedAt());
        return medicalNoteRepository.save(medicalNote);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMedicalNote(@PathVariable Long id) {
        if (!medicalNoteRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Medical note not found");
        }
        medicalNoteRepository.deleteById(id);
    }

    private Pet resolvePet(Pet pet) {
        if (pet == null || pet.getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A pet id is required");
        }
        return petRepository.findById(pet.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pet not found"));
    }
}
