package com.petsaas.backend;

import com.petsaas.backend.clinic.*;
import com.petsaas.backend.clinical.*;
import com.petsaas.backend.security.SecurityConfig;
import com.petsaas.backend.staff.*;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.Mockito.*;

@WebMvcTest({HealthController.class, CustomerController.class})
@Import({SecurityConfig.class, StaffUserDetailsService.class})
class ApiSecurityTests {
    @Autowired MockMvc mvc;
    @Autowired PasswordEncoder encoder;
    @MockitoBean CustomerRepository repository;
    @MockitoBean ClinicRepository clinics;
    @MockitoBean StaffAccountRepository accounts;

    @BeforeEach
    void setup() {
        Clinic clinic = mock(Clinic.class);
        when(clinic.getId()).thenReturn(1L);
        when(accounts.findByUsername("api-test")).thenReturn(Optional.of(
            new StaffAccount("api-test", encoder.encode("only-for-tests"),
                clinic, Set.of(StaffRole.RECEPTIONIST), true)));
    }

    @Test
    void healthIsPublic() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk());
    }

    @Test
    void anonymousCustomersAreDenied() throws Exception {
        mvc.perform(get("/api/customers")).andExpect(status().isUnauthorized());
        verifyNoInteractions(repository);
    }

    @Test
    void invalidPasswordIsDenied() throws Exception {
        mvc.perform(get("/api/customers").with(httpBasic("api-test", "wrong")))
            .andExpect(status().isUnauthorized());
        verifyNoInteractions(repository);
    }

    @Test
    void authenticatedCustomersAreAllowed() throws Exception {
        mvc.perform(get("/api/customers").with(httpBasic("api-test", "only-for-tests")))
            .andExpect(status().isOk());
        verify(repository).findAllByClinic_Id(1L);
        verify(repository, never()).findAll();
    }
}
