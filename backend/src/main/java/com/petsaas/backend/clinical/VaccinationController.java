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
@RequestMapping("/api/vaccinations")
@CrossOrigin(origins = "${APP_CORS_ORIGIN:http://localhost:5173}")
public class VaccinationController {

    private final VaccinationRepository vaccinationRepository;
    private final PetRepository petRepository;

    public VaccinationController(VaccinationRepository vaccinationRepository, PetRepository petRepository) {
        this.vaccinationRepository = vaccinationRepository;
        this.petRepository = petRepository;
    }

    @GetMapping
    public List<Vaccination> getAllVaccinations(@RequestParam(required = false) Long petId) {
        return petId == null ? vaccinationRepository.findAll() : vaccinationRepository.findByPetId(petId);
    }

    @GetMapping("/{id}")
    public Vaccination getVaccination(@PathVariable Long id) {
        return vaccinationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vaccination not found"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Vaccination createVaccination(@RequestBody Vaccination vaccination) {
        vaccination.setPet(resolvePet(vaccination.getPet()));
        return vaccinationRepository.save(vaccination);
    }

    @PutMapping("/{id}")
    public Vaccination updateVaccination(@PathVariable Long id, @RequestBody Vaccination updated) {
        Vaccination vaccination = getVaccination(id);
        vaccination.setPet(resolvePet(updated.getPet()));
        vaccination.setVaccineName(updated.getVaccineName());
        vaccination.setAdministeredDate(updated.getAdministeredDate());
        vaccination.setDueDate(updated.getDueDate());
        vaccination.setStatus(updated.getStatus());
        return vaccinationRepository.save(vaccination);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteVaccination(@PathVariable Long id) {
        if (!vaccinationRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Vaccination not found");
        }
        vaccinationRepository.deleteById(id);
    }

    private Pet resolvePet(Pet pet) {
        if (pet == null || pet.getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A pet id is required");
        }
        return petRepository.findById(pet.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pet not found"));
    }
}
