package com.petsaas.backend;

import com.petsaas.backend.clinic.*;
import com.petsaas.backend.staff.*;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.*;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:petsaas_staff_test;NON_KEYWORDS=VALUE",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.sql.init.mode=never"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(StaffUserDetailsService.class)
class StaffAuthenticationTests {
    @Autowired ClinicRepository clinics;
    @Autowired StaffAccountRepository accounts;
    @Autowired StaffUserDetailsService users;
    private final PasswordEncoder encoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();
    private Clinic clinic;
    private AuthenticationManager manager;
    private static final String TEST_PASSWORD = "example-test-password";

    @BeforeEach
    void setup() {
        clinic = clinics.save(new Clinic("Test Clinic"));
        accounts.saveAndFlush(new StaffAccount("staff@example.test",
            encoder.encode(TEST_PASSWORD), clinic,
            Set.of(StaffRole.RECEPTIONIST), true));
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(encoder);
        manager = new ProviderManager(provider);
    }

    @Test
    void validLoginReturnsClinicAndRoles() {
        var auth = manager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(
            "staff@example.test", TEST_PASSWORD));
        StaffPrincipal principal = assertInstanceOf(StaffPrincipal.class, auth.getPrincipal());
        assertTrue(auth.isAuthenticated());
        assertEquals(clinic.getId(), principal.getClinicId());
        assertTrue(auth.getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().equals("ROLE_RECEPTIONIST")));
        assertNull(principal.getPassword());
    }

    @Test
    void wrongPasswordIsRejected() {
        assertThrows(BadCredentialsException.class, () -> manager.authenticate(
            UsernamePasswordAuthenticationToken.unauthenticated("staff@example.test", "wrong")));
    }

    @Test
    void disabledAccountIsRejected() {
        accounts.saveAndFlush(new StaffAccount("disabled@example.test",
            encoder.encode(TEST_PASSWORD), clinic, Set.of(StaffRole.ADMIN), false));
        assertThrows(DisabledException.class, () -> manager.authenticate(
            UsernamePasswordAuthenticationToken.unauthenticated("disabled@example.test", TEST_PASSWORD)));
    }
}
