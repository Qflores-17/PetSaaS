package com.petsaas.backend;

import com.petsaas.backend.clinic.*;
import com.petsaas.backend.clinical.*;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:petsaas_clinic_test;NON_KEYWORDS=VALUE",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.sql.init.mode=never"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ClinicIsolationTests {
    @Autowired DataSource dataSource;
    @Autowired ClinicRepository clinics;
    @Autowired CustomerRepository customers;
    Clinic clinicA, clinicB;
    Customer customerA, customerB;

    @BeforeEach
    void createFixtures() throws Exception {
        try (var connection = dataSource.getConnection()) {
            assertEquals("H2", connection.getMetaData().getDatabaseProductName());
        }
        clinicA = clinics.save(new Clinic("Test Clinic A"));
        clinicB = clinics.save(new Clinic("Test Clinic B"));
        customerA = new Customer("Test", "A", "a@example.test", "000");
        customerA.setClinic(clinicA);
        customerB = new Customer("Test", "B", "b@example.test", "000");
        customerB.setClinic(clinicB);
        customers.saveAndFlush(customerA);
        customers.saveAndFlush(customerB);
    }

    @Test
    void clinicAOnlyListsItsCustomers() {
        var results = customers.findAllByClinic_Id(clinicA.getId());
        assertEquals(1, results.size());
        assertEquals(customerA.getId(), results.getFirst().getId());
    }

    @Test
    void clinicACannotFindClinicBCustomer() {
        assertTrue(customers.findByIdAndClinic_Id(customerB.getId(), clinicA.getId()).isEmpty());
        assertTrue(customers.findByIdAndClinic_Id(customerA.getId(), clinicA.getId()).isPresent());
    }
}
