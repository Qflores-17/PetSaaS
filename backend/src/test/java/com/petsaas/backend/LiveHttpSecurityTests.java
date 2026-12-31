package com.petsaas.backend;

import com.petsaas.backend.clinic.*;
import com.petsaas.backend.clinical.*;
import com.petsaas.backend.staff.*;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "spring.datasource.url=jdbc:h2:mem:petsaas_live_http_test;NON_KEYWORDS=VALUE",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.flyway.enabled=false",
    "spring.sql.init.mode=never",
    "server.address=127.0.0.1"
})
class LiveHttpSecurityTests {
    @Value("${local.server.port}") int port;
    @Autowired ClinicRepository clinics;
    @Autowired CustomerRepository customers;
    @Autowired StaffAccountRepository accounts;
    @Autowired PasswordEncoder encoder;

    @Test
    void foreignRecordReturns404AndDirectErrorRouteRemainsDenied() throws Exception {
        Clinic north = clinics.saveAndFlush(new Clinic("North test"));
        Clinic south = clinics.saveAndFlush(new Clinic("South test"));
        Customer foreign = new Customer("Demo", "South", "south@example.test", "");
        foreign.setClinic(south);
        customers.saveAndFlush(foreign);
        String password = "example-http-test-password";
        accounts.saveAndFlush(new StaffAccount("north@example.test", encoder.encode(password), north,
                Set.of(StaffRole.RECEPTIONIST), true));
        String basic = Base64.getEncoder().encodeToString(("north@example.test:" + password).getBytes(StandardCharsets.UTF_8));
        HttpClient client = HttpClient.newHttpClient();
        var foreignResponse = client.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/customers/" + foreign.getId()))
                .header("Authorization", "Basic " + basic).build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(404, foreignResponse.statusCode());
        assertFalse(foreignResponse.body().contains("south@example.test"));
        var directError = client.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/error"))
                .header("Authorization", "Basic " + basic).build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(403, directError.statusCode());
    }
}
