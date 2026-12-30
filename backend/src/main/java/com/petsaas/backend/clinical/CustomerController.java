package com.petsaas.backend.clinical;

import com.petsaas.backend.clinic.ClinicRepository;
import com.petsaas.backend.staff.StaffPrincipal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/customers")
@CrossOrigin(origins = "${APP_CORS_ORIGIN:http://localhost:5173}")
public class CustomerController {
    private final CustomerRepository repository;
    private final ClinicRepository clinics;

    public CustomerController(CustomerRepository repository, ClinicRepository clinics) {
        this.repository = repository;
        this.clinics = clinics;
    }

    private Long requireClinic(StaffPrincipal staff) {
        if (staff == null || staff.getClinicId() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Clinic membership required");
        }
        return staff.getClinicId();
    }

    private Customer findScoped(Long id, Long clinicId) {
        return repository.findByIdAndClinic_Id(id, clinicId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found"));
    }

    @GetMapping
    public List<Customer> getAllCustomers(@AuthenticationPrincipal StaffPrincipal staff) {
        return repository.findAllByClinic_Id(requireClinic(staff));
    }

    @GetMapping("/{id}")
    public Customer getCustomer(@PathVariable Long id,
                                @AuthenticationPrincipal StaffPrincipal staff) {
        return findScoped(id, requireClinic(staff));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Customer createCustomer(@RequestBody Customer incoming,
                                   @AuthenticationPrincipal StaffPrincipal staff) {
        Long clinicId = requireClinic(staff);
        Customer customer = new Customer(incoming.getFirstName(), incoming.getLastName(),
            incoming.getEmail(), incoming.getPhone());
        customer.setClinic(clinics.findById(clinicId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN)));
        return repository.save(customer);
    }

    @PutMapping("/{id}")
    @Transactional
    public Customer updateCustomer(@PathVariable Long id, @RequestBody Customer updated,
                                   @AuthenticationPrincipal StaffPrincipal staff) {
        Customer customer = findScoped(id, requireClinic(staff));
        customer.setFirstName(updated.getFirstName());
        customer.setLastName(updated.getLastName());
        customer.setEmail(updated.getEmail());
        customer.setPhone(updated.getPhone());
        return repository.save(customer);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void deleteCustomer(@PathVariable Long id,
                               @AuthenticationPrincipal StaffPrincipal staff) {
        repository.delete(findScoped(id, requireClinic(staff)));
    }
}
