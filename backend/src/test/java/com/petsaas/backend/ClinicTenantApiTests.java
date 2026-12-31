package com.petsaas.backend;

import com.petsaas.backend.clinic.*;
import com.petsaas.backend.clinical.*;
import com.petsaas.backend.staff.*;
import com.petsaas.backend.scheduling.*;
import java.time.LocalDateTime;
import java.time.LocalDate;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import javax.sql.DataSource;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:petsaas_api_tenant_test;NON_KEYWORDS=VALUE",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.sql.init.mode=never"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@AutoConfigureMockMvc
@Transactional
class ClinicTenantApiTests {
    @Autowired MockMvc mvc;
    @Autowired DataSource dataSource;
    @Autowired ClinicRepository clinics;
    @Autowired CustomerRepository customers;
    @Autowired PetRepository pets;
    @Autowired AppointmentRepository appointments;
    @Autowired MedicalNoteRepository notes;
    @Autowired VaccinationRepository vaccinations;
    @Autowired StaffAccountRepository accounts;
    @Autowired PasswordEncoder encoder;
    private static final String PW = "fictional-test-password";
    private Clinic clinicA, clinicB;
    private Customer customerA, customerB;
    private Pet petA, petB;
    private Appointment appointmentA, appointmentB;

    @BeforeEach
    void setup() throws Exception {
        try (var connection = dataSource.getConnection()) {
            assertEquals("H2", connection.getMetaData().getDatabaseProductName());
        }
        clinicA = clinics.save(new Clinic("Clinic A"));
        clinicB = clinics.save(new Clinic("Clinic B"));
        customerA = new Customer("ClinicA", "Customer", "a@example.test", "000");
        customerA.setClinic(clinicA);
        customerB = new Customer("ClinicB", "Customer", "b@example.test", "000");
        customerB.setClinic(clinicB);
        customers.saveAndFlush(customerA);
        customers.saveAndFlush(customerB);
        petA = new Pet(); petA.setName("Pet A"); petA.setCustomer(customerA);
        petB = new Pet(); petB.setName("Pet B"); petB.setCustomer(customerB);
        pets.saveAndFlush(petA);
        pets.saveAndFlush(petB);
        appointmentA = new Appointment(); appointmentA.setPet(petA);
        appointmentA.setScheduledAt(LocalDateTime.parse("2027-01-15T10:00:00"));
        appointmentA.setService("Clinic A appointment");
        appointmentB = new Appointment(); appointmentB.setPet(petB);
        appointmentB.setScheduledAt(LocalDateTime.parse("2027-01-15T10:00:00"));
        appointmentB.setService("Clinic B appointment");
        appointments.saveAndFlush(appointmentA);
        appointments.saveAndFlush(appointmentB);
        accounts.saveAndFlush(new StaffAccount("a-reception", encoder.encode(PW), clinicA,
            Set.of(StaffRole.RECEPTIONIST), true));
        accounts.saveAndFlush(new StaffAccount("b-reception", encoder.encode(PW), clinicB,
            Set.of(StaffRole.RECEPTIONIST), true));
        accounts.saveAndFlush(new StaffAccount("a-admin", encoder.encode(PW), clinicA,
            Set.of(StaffRole.ADMIN), true));
    }

    @Test
    void listIgnoresForgedClinicId() throws Exception {
        mvc.perform(get("/api/customers").param("clinicId", clinicB.getId().toString())
            .with(httpBasic("a-reception", PW)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].firstName").value("ClinicA"));
    }

    @Test
    void crossClinicReadIsHidden() throws Exception {
        mvc.perform(get("/api/customers/{id}", customerB.getId())
            .with(httpBasic("a-reception", PW)))
            .andExpect(status().isNotFound());
    }

    @Test
    void crossClinicUpdateIsBlocked() throws Exception {
        mvc.perform(put("/api/customers/{id}", customerB.getId()).with(csrf())
            .with(httpBasic("a-reception", PW)).contentType(MediaType.APPLICATION_JSON)
            .content("{\"firstName\":\"Changed\"}"))
            .andExpect(status().isNotFound());
        assertEquals("ClinicB", customers.findById(customerB.getId()).orElseThrow().getFirstName());
    }

    @Test
    void evenAdminCannotDeleteOtherClinicCustomer() throws Exception {
        mvc.perform(delete("/api/customers/{id}", customerB.getId()).with(csrf())
            .with(httpBasic("a-admin", PW)))
            .andExpect(status().isNotFound());
        assertTrue(customers.existsById(customerB.getId()));
    }

    @Test
    void createIgnoresForgedClinicOwnership() throws Exception {
        mvc.perform(post("/api/customers").with(csrf()).with(httpBasic("a-reception", PW))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"firstName\":\"New\",\"clinic\":{\"id\":" + clinicB.getId() + "}}"))
            .andExpect(status().isCreated());
        assertEquals(2, customers.findAllByClinic_Id(clinicA.getId()).size());
        assertEquals(1, customers.findAllByClinic_Id(clinicB.getId()).size());
    }

    @Test
    void sameClinicReadIsAllowed() throws Exception {
        mvc.perform(get("/api/customers/{id}", customerB.getId())
            .with(httpBasic("b-reception", PW)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.firstName").value("ClinicB"));
    }

    @Test
    void roleWithoutClinicIsDenied() throws Exception {
        mvc.perform(get("/api/customers").with(user("unbound").roles("RECEPTIONIST")))
            .andExpect(status().isForbidden());
    }

    @Test
    void petListOnlyIncludesOwnClinic() throws Exception {
        mvc.perform(get("/api/pets").with(httpBasic("a-reception", PW)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].name").value("Pet A"));
    }

    @Test
    void petFilterCannotRevealOtherClinic() throws Exception {
        mvc.perform(get("/api/pets").param("customerId", customerB.getId().toString())
            .with(httpBasic("a-reception", PW)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void crossClinicPetReadIsHidden() throws Exception {
        mvc.perform(get("/api/pets/{id}", petB.getId()).with(httpBasic("a-reception", PW)))
            .andExpect(status().isNotFound());
    }

    @Test
    void petCannotTransferToOtherClinicCustomer() throws Exception {
        mvc.perform(put("/api/pets/{id}", petA.getId()).with(csrf())
            .with(httpBasic("a-reception", PW)).contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\":\"Transferred\",\"customer\":{\"id\":" + customerB.getId() + "}}"))
            .andExpect(status().isNotFound());
        assertEquals(customerA.getId(), pets.findById(petA.getId()).orElseThrow().getCustomer().getId());
    }

    @Test
    void crossClinicPetCreationIsBlocked() throws Exception {
        mvc.perform(post("/api/pets").with(csrf()).with(httpBasic("a-reception", PW))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\":\"New Pet\",\"customer\":{\"id\":" + customerB.getId() + "}}"))
            .andExpect(status().isNotFound());
        assertEquals(1, pets.findAllByCustomer_Clinic_Id(clinicB.getId()).size());
    }

    @Test
    void adminCannotDeleteOtherClinicPet() throws Exception {
        mvc.perform(delete("/api/pets/{id}", petB.getId()).with(csrf())
            .with(httpBasic("a-admin", PW))).andExpect(status().isNotFound());
        assertTrue(pets.existsById(petB.getId()));
    }

    @Test
    void appointmentListOnlyIncludesOwnClinic() throws Exception {
        mvc.perform(get("/api/appointments").with(httpBasic("a-reception", PW)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].service").value("Clinic A appointment"));
    }

    @Test
    void appointmentFilterCannotExposeOtherClinic() throws Exception {
        mvc.perform(get("/api/appointments").param("petId", petB.getId().toString())
            .with(httpBasic("a-reception", PW)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void crossClinicAppointmentReadIsHidden() throws Exception {
        mvc.perform(get("/api/appointments/{id}", appointmentB.getId())
            .with(httpBasic("a-reception", PW))).andExpect(status().isNotFound());
    }

    @Test
    void crossClinicAppointmentCreationIsBlocked() throws Exception {
        mvc.perform(post("/api/appointments").with(csrf()).with(httpBasic("a-reception", PW))
            .contentType(MediaType.APPLICATION_JSON)
            .content(appointmentJson(petB.getId(), "2027-01-15T11:00:00")))
            .andExpect(status().isNotFound());
    }

    @Test
    void appointmentCannotBeMovedToOtherClinicPet() throws Exception {
        mvc.perform(put("/api/appointments/{id}", appointmentA.getId()).with(csrf())
            .with(httpBasic("a-reception", PW)).contentType(MediaType.APPLICATION_JSON)
            .content(appointmentJson(petB.getId(), "2027-01-15T11:00:00")))
            .andExpect(status().isNotFound());
        assertEquals(petA.getId(), appointments.findById(appointmentA.getId()).orElseThrow().getPet().getId());
    }

    @Test
    void adminCannotDeleteOtherClinicAppointment() throws Exception {
        mvc.perform(delete("/api/appointments/{id}", appointmentB.getId()).with(csrf())
            .with(httpBasic("a-admin", PW))).andExpect(status().isNotFound());
        assertTrue(appointments.existsById(appointmentB.getId()));
    }

    @Test
    void duplicateAppointmentReturnsConflict() throws Exception {
        mvc.perform(post("/api/appointments").with(csrf()).with(httpBasic("a-reception", PW))
            .contentType(MediaType.APPLICATION_JSON)
            .content(appointmentJson(petA.getId(), "2027-01-15T10:00:00")))
            .andExpect(status().isConflict());
    }

    @Test
    void sameClinicAppointmentCanBeBooked() throws Exception {
        mvc.perform(post("/api/appointments").with(csrf()).with(httpBasic("a-reception", PW))
            .contentType(MediaType.APPLICATION_JSON)
            .content(appointmentJson(petA.getId(), "2027-01-15T11:00:00")))
            .andExpect(status().isCreated());
        assertEquals(2, appointments.findAllByPet_Customer_Clinic_Id(clinicA.getId()).size());
    }

    private String appointmentJson(Long petId, String time) {
        return "{\"pet\":{\"id\":" + petId + "},\"scheduledAt\":\"" + time + "\",\"service\":\"Wellness exam\"}";
    }

    private record ClinicalIds(Long own, Long foreign) {}

    private ClinicalIds seedClinical(String resource) {
        accounts.saveAndFlush(new StaffAccount("a-vet", encoder.encode(PW), clinicA,
            Set.of(StaffRole.VETERINARIAN), true));
        accounts.saveAndFlush(new StaffAccount("b-vet", encoder.encode(PW), clinicB,
            Set.of(StaffRole.VETERINARIAN), true));
        if (resource.equals("medical-notes")) {
            MedicalNote a = new MedicalNote(); a.setPet(petA); a.setTitle("Clinic A note");
            a.setRecordedAt(LocalDate.of(2027, 1, 15));
            MedicalNote b = new MedicalNote(); b.setPet(petB); b.setTitle("Clinic B note");
            b.setRecordedAt(LocalDate.of(2027, 1, 15));
            return new ClinicalIds(notes.saveAndFlush(a).getId(), notes.saveAndFlush(b).getId());
        }
        Vaccination a = new Vaccination(); a.setPet(petA); a.setVaccineName("Clinic A vaccine");
        Vaccination b = new Vaccination(); b.setPet(petB); b.setVaccineName("Clinic B vaccine");
        return new ClinicalIds(vaccinations.saveAndFlush(a).getId(), vaccinations.saveAndFlush(b).getId());
    }

    private String clinicalJson(String resource, Long petId) {
        String pet = "{\"pet\":{\"id\":" + petId + "},";
        return resource.equals("medical-notes")
            ? pet + "\"title\":\"Changed note\",\"recordedAt\":\"2027-01-15\"}"
            : pet + "\"vaccineName\":\"Changed vaccine\",\"status\":\"CURRENT\"}";
    }

    private long clinicalCount(String resource) {
        return resource.equals("medical-notes") ? notes.count() : vaccinations.count();
    }

    private Long clinicalPet(String resource, Long id) {
        return resource.equals("medical-notes")
            ? notes.findById(id).orElseThrow().getPet().getId()
            : vaccinations.findById(id).orElseThrow().getPet().getId();
    }

    @ParameterizedTest
    @ValueSource(strings = {"medical-notes", "vaccinations"})
    void clinicalListIgnoresForgedClinicId(String resource) throws Exception {
        ClinicalIds ids = seedClinical(resource);
        mvc.perform(get("/api/" + resource).param("clinicId", clinicB.getId().toString())
            .with(httpBasic("a-vet", PW)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].id").value(ids.own()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"medical-notes", "vaccinations"})
    void clinicalFilterCannotExposeForeignPet(String resource) throws Exception {
        seedClinical(resource);
        mvc.perform(get("/api/" + resource).param("petId", petB.getId().toString())
            .with(httpBasic("a-vet", PW)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }

    @ParameterizedTest
    @ValueSource(strings = {"medical-notes", "vaccinations"})
    void clinicalReadRespectsClinic(String resource) throws Exception {
        ClinicalIds ids = seedClinical(resource);
        mvc.perform(get("/api/" + resource + "/{id}", ids.foreign())
            .with(httpBasic("a-vet", PW))).andExpect(status().isNotFound());
        mvc.perform(get("/api/" + resource + "/{id}", ids.foreign())
            .with(httpBasic("b-vet", PW))).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"medical-notes", "vaccinations"})
    void crossClinicClinicalCreateIsBlocked(String resource) throws Exception {
        seedClinical(resource);
        mvc.perform(post("/api/" + resource).with(csrf()).with(httpBasic("a-vet", PW))
            .contentType(MediaType.APPLICATION_JSON).content(clinicalJson(resource, petB.getId())))
            .andExpect(status().isNotFound());
        assertEquals(2, clinicalCount(resource));
    }

    @ParameterizedTest
    @ValueSource(strings = {"medical-notes", "vaccinations"})
    void foreignClinicalUpdateIsBlocked(String resource) throws Exception {
        ClinicalIds ids = seedClinical(resource);
        mvc.perform(put("/api/" + resource + "/{id}", ids.foreign()).with(csrf())
            .with(httpBasic("a-vet", PW)).contentType(MediaType.APPLICATION_JSON)
            .content(clinicalJson(resource, petA.getId()))).andExpect(status().isNotFound());
        assertEquals(petB.getId(), clinicalPet(resource, ids.foreign()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"medical-notes", "vaccinations"})
    void clinicalRecordCannotMoveToForeignPet(String resource) throws Exception {
        ClinicalIds ids = seedClinical(resource);
        mvc.perform(put("/api/" + resource + "/{id}", ids.own()).with(csrf())
            .with(httpBasic("a-vet", PW)).contentType(MediaType.APPLICATION_JSON)
            .content(clinicalJson(resource, petB.getId()))).andExpect(status().isNotFound());
        assertEquals(petA.getId(), clinicalPet(resource, ids.own()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"medical-notes", "vaccinations"})
    void sameClinicClinicalCreateAndUpdateWork(String resource) throws Exception {
        ClinicalIds ids = seedClinical(resource);
        mvc.perform(post("/api/" + resource).with(csrf()).with(httpBasic("a-vet", PW))
            .contentType(MediaType.APPLICATION_JSON).content(clinicalJson(resource, petA.getId())))
            .andExpect(status().isCreated());
        mvc.perform(put("/api/" + resource + "/{id}", ids.own()).with(csrf())
            .with(httpBasic("a-vet", PW)).contentType(MediaType.APPLICATION_JSON)
            .content(clinicalJson(resource, petA.getId()))).andExpect(status().isOk());
        assertEquals(3, clinicalCount(resource));
        assertEquals(petA.getId(), clinicalPet(resource, ids.own()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"medical-notes", "vaccinations"})
    void clinicalDeleteRemainsForbidden(String resource) throws Exception {
        ClinicalIds ids = seedClinical(resource);
        mvc.perform(delete("/api/" + resource + "/{id}", ids.own()).with(csrf())
            .with(httpBasic("a-vet", PW))).andExpect(status().isForbidden());
        assertEquals(2, clinicalCount(resource));
    }
}
