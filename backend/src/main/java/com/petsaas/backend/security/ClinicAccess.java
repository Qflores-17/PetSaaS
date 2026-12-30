package com.petsaas.backend.security;

import com.petsaas.backend.staff.StaffPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public final class ClinicAccess {
    private ClinicAccess() {}

    public static Long requireClinicId(StaffPrincipal staff) {
        if (staff == null || staff.getClinicId() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Clinic membership required");
        }
        return staff.getClinicId();
    }
}
