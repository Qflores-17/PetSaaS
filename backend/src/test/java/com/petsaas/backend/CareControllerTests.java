package com.petsaas.backend;

import com.petsaas.backend.clinical.MedicalNote;
import com.petsaas.backend.clinical.MedicalNoteController;
import com.petsaas.backend.clinical.MedicalNoteRepository;
import com.petsaas.backend.clinical.Pet;
import com.petsaas.backend.clinical.PetRepository;
import com.petsaas.backend.clinical.Vaccination;
import com.petsaas.backend.clinical.VaccinationController;
import com.petsaas.backend.clinical.VaccinationRepository;
import com.petsaas.backend.scheduling.Appointment;
import com.petsaas.backend.scheduling.AppointmentController;
import com.petsaas.backend.scheduling.AppointmentRepository;
import com.petsaas.backend.staff.StaffPrincipal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class CareControllerTests {

    @Test
    void appointmentUpdateUsesThePathRecordAndResolvesItsPet() {
        AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
        PetRepository petRepository = mock(PetRepository.class);
        AppointmentController controller = new AppointmentController(appointmentRepository, petRepository);
        StaffPrincipal staff = mock(StaffPrincipal.class);
        when(staff.getClinicId()).thenReturn(1L);

        Appointment existing = withId(new Appointment(), 7L);
        Appointment updated = withId(new Appointment(), 99L);
        Pet requestedPet = withId(new Pet(), 4L);
        Pet persistedPet = withId(new Pet(), 4L);
        LocalDateTime scheduledAt = LocalDateTime.of(2026, 8, 12, 14, 30);
        updated.setPet(requestedPet);
        updated.setService("Wellness exam");
        updated.setScheduledAt(scheduledAt);
        updated.setStatus("scheduled");
        updated.setNotes("First visit");

        when(appointmentRepository.findByIdAndPet_Customer_Clinic_Id(7L, 1L)).thenReturn(Optional.of(existing));
        when(petRepository.findByIdAndCustomer_Clinic_Id(4L, 1L)).thenReturn(Optional.of(persistedPet));
        when(appointmentRepository.saveAndFlush(existing)).thenReturn(existing);

        Appointment result = controller.updateAppointment(7L, updated, staff);

        assertSame(existing, result);
        assertEquals(7L, result.getId());
        assertSame(persistedPet, result.getPet());
        assertEquals("Wellness exam", result.getService());
        assertEquals(scheduledAt, result.getScheduledAt());
        verify(appointmentRepository).saveAndFlush(existing);
    }

    @Test
    void medicalNotesCanBeFilteredByPetId() {
        MedicalNoteRepository medicalNoteRepository = mock(MedicalNoteRepository.class);
        PetRepository petRepository = mock(PetRepository.class);
        MedicalNoteController controller = new MedicalNoteController(medicalNoteRepository, petRepository);
        StaffPrincipal staff = mock(StaffPrincipal.class);
        when(staff.getClinicId()).thenReturn(1L);
        List<MedicalNote> notes = List.of(new MedicalNote());

        when(medicalNoteRepository.findAllByPet_IdAndPet_Customer_Clinic_Id(12L, 1L)).thenReturn(notes);

        assertSame(notes, controller.getAllMedicalNotes(12L, staff));
        verify(medicalNoteRepository).findAllByPet_IdAndPet_Customer_Clinic_Id(12L, 1L);
        verify(medicalNoteRepository, never()).findAll();
    }

    @Test
    void vaccinationCreationRejectsAnUnknownPet() {
        VaccinationRepository vaccinationRepository = mock(VaccinationRepository.class);
        PetRepository petRepository = mock(PetRepository.class);
        VaccinationController controller = new VaccinationController(vaccinationRepository, petRepository);
        StaffPrincipal staff = mock(StaffPrincipal.class);
        when(staff.getClinicId()).thenReturn(1L);
        Vaccination vaccination = new Vaccination();
        vaccination.setPet(withId(new Pet(), 404L));

        when(petRepository.findByIdAndCustomer_Clinic_Id(404L, 1L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.createVaccination(vaccination, staff));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(vaccinationRepository, never()).save(any(Vaccination.class));
    }

    private static <T> T withId(T entity, Long id) {
        try {
            Field field = entity.getClass().getDeclaredField("id");
            field.setAccessible(true);
            field.set(entity, id);
            return entity;
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Could not set entity id for test", exception);
        }
    }
}
