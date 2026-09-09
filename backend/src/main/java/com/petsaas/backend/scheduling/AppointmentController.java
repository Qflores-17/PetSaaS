package com.petsaas.backend.scheduling;

import com.petsaas.backend.clinical.Pet;
import com.petsaas.backend.clinical.PetRepository;

import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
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
    public List<Appointment> getAllAppointments(@RequestParam(required = false) Long petId) {
        return petId == null ? appointmentRepository.findAll() : appointmentRepository.findByPetId(petId);
    }

    @GetMapping("/{id}")
    public Appointment getAppointment(@PathVariable Long id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Appointment createAppointment(@RequestBody Appointment appointment) {
        appointment.setPet(resolvePet(appointment.getPet()));

        if (appointmentRepository.existsByPetIdAndScheduledAt(appointment.getPet().getId(), appointment.getScheduledAt())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This pet already has an appointment at that time");
        }

        try {
            return appointmentRepository.save(appointment);
        } catch (DataIntegrityViolationException e) {
            // Backstop for the rare case where two requests pass the check above at the same instant.
            // The database's unique constraint is what actually prevents the double-write.
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This pet already has an appointment at that time");
        }
    }

    @PutMapping("/{id}")
    public Appointment updateAppointment(@PathVariable Long id, @RequestBody Appointment updated) {
        Appointment appointment = getAppointment(id);
        appointment.setPet(resolvePet(updated.getPet()));

        if (appointmentRepository.existsByPetIdAndScheduledAtAndIdNot(
                appointment.getPet().getId(), updated.getScheduledAt(), id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This pet already has an appointment at that time");
        }

        appointment.setService(updated.getService());
        appointment.setScheduledAt(updated.getScheduledAt());
        appointment.setStatus(updated.getStatus());
        appointment.setNotes(updated.getNotes());

        try {
            return appointmentRepository.save(appointment);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This pet already has an appointment at that time");
        }
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAppointment(@PathVariable Long id) {
        if (!appointmentRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found");
        }
        appointmentRepository.deleteById(id);
    }

    private Pet resolvePet(Pet pet) {
        if (pet == null || pet.getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A pet id is required");
        }
        return petRepository.findById(pet.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pet not found"));
    }
}
