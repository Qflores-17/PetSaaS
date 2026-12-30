package com.petsaas.backend.staff;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

public class StaffPrincipal extends User {
    private final Long clinicId;

    public StaffPrincipal(StaffAccount account) {
        super(account.getUsername(), account.getPasswordHash(),
              account.isEnabled(), true, true, true,
              account.getRoles().stream()
                  .map(role -> new SimpleGrantedAuthority("ROLE_" + role.name()))
                  .toList());
        this.clinicId = account.getClinic().getId();
    }

    public Long getClinicId() { return clinicId; }
}
