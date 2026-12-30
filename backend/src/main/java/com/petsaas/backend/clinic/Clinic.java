package com.petsaas.backend.clinic;

import jakarta.persistence.*;

@Entity
@Table(name = "clinics")
public class Clinic {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    protected Clinic() {}

    public Clinic(String name) {
        this.name = name;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
}
