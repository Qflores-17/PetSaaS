package com.petsaas.backend;

import com.petsaas.backend.clinical.*;
import com.petsaas.backend.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.Mockito.*;

@WebMvcTest({CustomerController.class, MedicalNoteController.class})
@Import(SecurityConfig.class)
class ApiRoleTests {
    @Autowired MockMvc mvc;
    @MockitoBean CustomerRepository customers;
    @MockitoBean MedicalNoteRepository notes;
    @MockitoBean PetRepository pets;

    @Test
    @WithMockUser(roles = "RECEPTIONIST")
    void receptionistCanReadCustomers() throws Exception {
        mvc.perform(get("/api/customers"))
            .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "RECEPTIONIST")
    void receptionistCannotReadMedicalNotes() throws Exception {
        mvc.perform(get("/api/medical-notes"))
            .andExpect(status().isForbidden());
        verifyNoInteractions(notes);
    }

    @Test
    @WithMockUser(roles = "VETERINARIAN")
    void veterinarianCanReadMedicalNotes() throws Exception {
        mvc.perform(get("/api/medical-notes"))
            .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "VETERINARIAN")
    void veterinarianCannotDeleteCustomers() throws Exception {
        mvc.perform(delete("/api/customers/1").with(csrf()))
            .andExpect(status().isForbidden());
        verifyNoInteractions(customers);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanDeleteCustomers() throws Exception {
        when(customers.existsById(1L)).thenReturn(true);
        mvc.perform(delete("/api/customers/1").with(csrf()))
            .andExpect(status().isNoContent());
        verify(customers).deleteById(1L);
    }

    @Test
    @WithMockUser(roles = "USER")
    void unknownStaffRoleCannotReadCustomers() throws Exception {
        mvc.perform(get("/api/customers"))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCannotDeleteWithoutCsrf() throws Exception {
        mvc.perform(delete("/api/customers/1"))
            .andExpect(status().isForbidden());
        verifyNoInteractions(customers);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void unlistedRoutesAreDenied() throws Exception {
        mvc.perform(get("/api/unlisted"))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "VETERINARIAN")
    void clinicalDeletionIsBlocked() throws Exception {
        mvc.perform(delete("/api/medical-notes/1").with(csrf()))
            .andExpect(status().isForbidden());
        verifyNoInteractions(notes);
    }

    @Test
    @WithMockUser(roles = {"ADMIN", "VETERINARIAN"})
    void dualRoleStaffCanReadMedicalNotes() throws Exception {
        mvc.perform(get("/api/medical-notes"))
            .andExpect(status().isOk());
    }
}
