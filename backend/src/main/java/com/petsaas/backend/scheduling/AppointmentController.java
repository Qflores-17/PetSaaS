package com.petsaas.backend.scheduling;

import com.petsaas.backend.clinical.Pet;
import com.petsaas.backend.clinical.PetRepository;
import com.petsaas.backend.staff.StaffPrincipal;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import static com.petsaas.backend.security.ClinicAccess.requireClinicId;

@RestController
@RequestMapping("/api/appointments")
@CrossOrigin(origins = "${APP_CORS_ORIGIN:http://localhost:5173}")
public class AppointmentController {
    private final AppointmentRepository appointmentRepository;
    private final PetRepository petRepository;

    public AppointmentController(AppointmentRepository appointmentRepository, PetRepository petRepository) {
        this.appointmentRepository = appointmentRepository;
        this.petRepository = petRepository;
    }

    @GetMapping
    public List<Appointment> getAllAppointments(@RequestParam(required = false) Long petId,
                                                @AuthenticationPrincipal StaffPrincipal staff) {
        Long clinicId = requireClinicId(staff);
        return petId == null ? appointmentRepository.findAllByPet_Customer_Clinic_Id(clinicId)
            : appointmentRepository.findAllByPet_IdAndPet_Customer_Clinic_Id(petId, clinicId);
    }

    private Appointment findScoped(Long id, Long clinicId) {
        return appointmentRepository.findByIdAndPet_Customer_Clinic_Id(id, clinicId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found"));
    }

    @GetMapping("/{id}")
    public Appointment getAppointment(@PathVariable Long id, @AuthenticationPrincipal StaffPrincipal staff) {
        return findScoped(id, requireClinicId(staff));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Appointment createAppointment(@RequestBody Appointment incoming,
                                         @AuthenticationPrincipal StaffPrincipal staff) {
        Pet pet = resolvePet(incoming.getPet(), requireClinicId(staff));
        requireScheduledAt(incoming);
        if (appointmentRepository.existsByPetIdAndScheduledAt(pet.getId(), incoming.getScheduledAt())) {
            throw conflict();
        }
        Appointment appointment = new Appointment();
        copyFields(appointment, incoming, pet);
        return save(appointment);
    }

    @PutMapping("/{id}")
    @Transactional
    public Appointment updateAppointment(@PathVariable Long id, @RequestBody Appointment updated,
                                         @AuthenticationPrincipal StaffPrincipal staff) {
        Long clinicId = requireClinicId(staff);
        Appointment appointment = findScoped(id, clinicId);
        Pet pet = resolvePet(updated.getPet(), clinicId);
        requireScheduledAt(updated);
        if (appointmentRepository.existsByPetIdAndScheduledAtAndIdNot(pet.getId(), updated.getScheduledAt(), id)) {
            throw conflict();
        }
        copyFields(appointment, updated, pet);
        return save(appointment);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void deleteAppointment(@PathVariable Long id, @AuthenticationPrincipal StaffPrincipal staff) {
        appointmentRepository.delete(findScoped(id, requireClinicId(staff)));
    }

    private Pet resolvePet(Pet pet, Long clinicId) {
        if (pet == null || pet.getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A pet id is required");
        }
        return petRepository.findByIdAndCustomer_Clinic_Id(pet.getId(), clinicId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pet not found"));
    }

    private void requireScheduledAt(Appointment appointment) {
        if (appointment.getScheduledAt() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Appointment time is required");
        }
    }

    private void copyFields(Appointment target, Appointment source, Pet pet) {
        target.setPet(pet);
        target.setService(source.getService());
        target.setScheduledAt(source.getScheduledAt());
        target.setStatus(source.getStatus());
        target.setNotes(source.getNotes());
    }

    private Appointment save(Appointment appointment) {
        try {
            return appointmentRepository.saveAndFlush(appointment);
        } catch (DataIntegrityViolationException e) {
            throw conflict();
        }
    }

    private ResponseStatusException conflict() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "This pet already has an appointment at that time");
    }
}
