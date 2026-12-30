package com.petsaas.backend.clinical;

import com.petsaas.backend.staff.StaffPrincipal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import static com.petsaas.backend.security.ClinicAccess.requireClinicId;

@RestController
@RequestMapping("/api/vaccinations")
@CrossOrigin(origins = "${APP_CORS_ORIGIN:http://localhost:5173}")
public class VaccinationController {
    private final VaccinationRepository repository;
    private final PetRepository petRepository;

    public VaccinationController(VaccinationRepository repository, PetRepository petRepository) {
        this.repository = repository;
        this.petRepository = petRepository;
    }

    @GetMapping
    public List<Vaccination> getAllVaccinations(@RequestParam(required = false) Long petId,
                                       @AuthenticationPrincipal StaffPrincipal staff) {
        Long clinicId = requireClinicId(staff);
        return petId == null ? repository.findAllByPet_Customer_Clinic_Id(clinicId)
            : repository.findAllByPet_IdAndPet_Customer_Clinic_Id(petId, clinicId);
    }

    private Vaccination findScoped(Long id, Long clinicId) {
        return repository.findByIdAndPet_Customer_Clinic_Id(id, clinicId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vaccination not found"));
    }

    @GetMapping("/{id}")
    public Vaccination getVaccination(@PathVariable Long id, @AuthenticationPrincipal StaffPrincipal staff) {
        return findScoped(id, requireClinicId(staff));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Vaccination createVaccination(@RequestBody Vaccination incoming, @AuthenticationPrincipal StaffPrincipal staff) {
        Vaccination record = new Vaccination();
        copyFields(record, incoming, requireClinicId(staff));
        return repository.save(record);
    }

    @PutMapping("/{id}")
    @Transactional
    public Vaccination updateVaccination(@PathVariable Long id, @RequestBody Vaccination incoming,
                                @AuthenticationPrincipal StaffPrincipal staff) {
        Long clinicId = requireClinicId(staff);
        Vaccination record = findScoped(id, clinicId);
        copyFields(record, incoming, clinicId);
        return repository.save(record);
    }

    private void copyFields(Vaccination target, Vaccination source, Long clinicId) {
        if (source.getPet() == null || source.getPet().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A pet id is required");
        }
        Pet pet = petRepository.findByIdAndCustomer_Clinic_Id(source.getPet().getId(), clinicId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pet not found"));
        target.setPet(pet);
        target.setVaccineName(source.getVaccineName());
        target.setAdministeredDate(source.getAdministeredDate());
        target.setDueDate(source.getDueDate());
        target.setStatus(source.getStatus());
    }
}
