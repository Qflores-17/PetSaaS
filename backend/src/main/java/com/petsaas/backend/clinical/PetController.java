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
@RequestMapping("/api/pets")
@CrossOrigin(origins = "${APP_CORS_ORIGIN:http://localhost:5173}")
public class PetController {
    private final PetRepository petRepository;
    private final CustomerRepository customerRepository;

    public PetController(PetRepository petRepository, CustomerRepository customerRepository) {
        this.petRepository = petRepository;
        this.customerRepository = customerRepository;
    }

    @GetMapping
    public List<Pet> getAllPets(@RequestParam(required = false) Long customerId,
                               @AuthenticationPrincipal StaffPrincipal staff) {
        Long clinicId = requireClinicId(staff);
        return customerId == null
            ? petRepository.findAllByCustomer_Clinic_Id(clinicId)
            : petRepository.findAllByCustomer_IdAndCustomer_Clinic_Id(customerId, clinicId);
    }

    private Pet findScoped(Long id, Long clinicId) {
        return petRepository.findByIdAndCustomer_Clinic_Id(id, clinicId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pet not found"));
    }

    @GetMapping("/{id}")
    public Pet getPet(@PathVariable Long id, @AuthenticationPrincipal StaffPrincipal staff) {
        return findScoped(id, requireClinicId(staff));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Pet createPet(@RequestBody Pet incoming, @AuthenticationPrincipal StaffPrincipal staff) {
        Pet pet = new Pet();
        copyFields(pet, incoming, requireClinicId(staff));
        return petRepository.save(pet);
    }

    @PutMapping("/{id}")
    @Transactional
    public Pet updatePet(@PathVariable Long id, @RequestBody Pet updated,
                         @AuthenticationPrincipal StaffPrincipal staff) {
        Long clinicId = requireClinicId(staff);
        Pet pet = findScoped(id, clinicId);
        copyFields(pet, updated, clinicId);
        return petRepository.save(pet);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void deletePet(@PathVariable Long id, @AuthenticationPrincipal StaffPrincipal staff) {
        petRepository.delete(findScoped(id, requireClinicId(staff)));
    }

    private void copyFields(Pet target, Pet incoming, Long clinicId) {
        if (incoming.getCustomer() == null || incoming.getCustomer().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A customer id is required");
        }
        Customer customer = customerRepository.findByIdAndClinic_Id(incoming.getCustomer().getId(), clinicId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found"));
        target.setName(incoming.getName());
        target.setSpecies(incoming.getSpecies());
        target.setBreed(incoming.getBreed());
        target.setDateOfBirth(incoming.getDateOfBirth());
        target.setCustomer(customer);
    }
}
