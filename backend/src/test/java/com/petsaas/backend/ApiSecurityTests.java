package com.petsaas.backend;

import com.petsaas.backend.clinical.CustomerController;
import com.petsaas.backend.clinical.CustomerRepository;
import com.petsaas.backend.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.Mockito.verifyNoInteractions;

@WebMvcTest(controllers = {HealthController.class, CustomerController.class},
    properties = {"spring.security.user.name=api-test",
                  "spring.security.user.password=only-for-tests",
                  "spring.security.user.roles=RECEPTIONIST"})
@Import(SecurityConfig.class)
class ApiSecurityTests {
    @Autowired
    MockMvc mvc;

    @MockitoBean
    CustomerRepository repository;

    @Test
    void healthIsPublic() throws Exception {
        mvc.perform(get("/api/health"))
            .andExpect(status().isOk());
    }

    @Test
    void anonymousCustomersAreDenied() throws Exception {
        mvc.perform(get("/api/customers"))
            .andExpect(status().isUnauthorized());
        verifyNoInteractions(repository);
    }

    @Test
    void invalidPasswordIsDenied() throws Exception {
        mvc.perform(get("/api/customers")
            .with(httpBasic("api-test", "wrong")))
            .andExpect(status().isUnauthorized());
        verifyNoInteractions(repository);
    }

    @Test
    void authenticatedCustomersAreAllowed() throws Exception {
        mvc.perform(get("/api/customers")
            .with(httpBasic("api-test", "only-for-tests")))
            .andExpect(status().isOk());
    }
}
