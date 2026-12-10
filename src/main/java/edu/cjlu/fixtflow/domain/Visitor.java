package edu.cjlu.fixtflow.domain;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * A person who brings a portable item to the repair clinic.
 */
public final class Visitor {

    private final String visitorId;
    private final String name;
    private String email;
    private String phone;
    private final Set<String> jobIds = new LinkedHashSet<>();

    public Visitor(String visitorId, String name, String email, String phone) {
        this.visitorId = requireText(visitorId, "visitorId");
        this.name = requireText(name, "name");
        this.email = requireText(email, "email");
        this.phone = requireText(phone, "phone");
    }

    public String getVisitorId() {
        return visitorId;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public Set<String> getJobIds() {
        return Collections.unmodifiableSet(jobIds);
    }

    public void updateContact(String email, String phone) {
        this.email = requireText(email, "email");
        this.phone = requireText(phone, "phone");
    }

    public void addJobId(String jobId) {
        jobIds.add(requireText(jobId, "jobId"));
    }

    public String getDisplayName() {
        return name + " (" + visitorId + ")";
    }

    private static String requireText(String value, String fieldName) {
        Objects.requireNonNull(value, fieldName + " must not be null");
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return trimmed;
    }
}
