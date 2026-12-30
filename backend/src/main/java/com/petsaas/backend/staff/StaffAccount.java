package com.petsaas.backend.staff;

import com.petsaas.backend.clinic.Clinic;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

@Entity
@Table(name = "staff_accounts")
public class StaffAccount {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 254)
    private String username;

    @JsonIgnore
    @Column(nullable = false)
    private String passwordHash;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "clinic_id", nullable = false)
    private Clinic clinic;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "staff_roles", joinColumns = @JoinColumn(name = "staff_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private Set<StaffRole> roles = new HashSet<>();

    @Column(nullable = false)
    private boolean enabled;

    protected StaffAccount() {}

    public StaffAccount(String username, String passwordHash, Clinic clinic,
                        Set<StaffRole> roles, boolean enabled) {
        this.username = Objects.requireNonNull(username).trim().toLowerCase(Locale.ROOT);
        this.passwordHash = Objects.requireNonNull(passwordHash);
        this.clinic = Objects.requireNonNull(clinic);
        this.roles = new HashSet<>(roles);
        this.enabled = enabled;
        if (this.username.isBlank() || this.roles.isEmpty()) {
            throw new IllegalArgumentException("Username and role required");
        }
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    @JsonIgnore public String getPasswordHash() { return passwordHash; }
    public Clinic getClinic() { return clinic; }
    public Set<StaffRole> getRoles() { return Set.copyOf(roles); }
    public boolean isEnabled() { return enabled; }
}
