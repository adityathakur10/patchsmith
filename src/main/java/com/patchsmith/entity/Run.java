package com.patchsmith.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "runs")
public class Run {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String issueUrl;

    @Enumerated(EnumType.STRING)
    private RunStatus status;

    private String error;

    private Instant createdAt;

    protected Run() {
        // needed by JPA
    }

    public Run(String issueUrl) {
        this.issueUrl = issueUrl;
        this.status = RunStatus.RUNNING;
        this.createdAt = Instant.now();
    }

    public void complete() {
        this.status = RunStatus.COMPLETED;
    }

    public void fail(String reason) {
        this.status = RunStatus.FAILED;
        this.error = reason;
    }

    public Long getId() { return id; }
    public String getIssueUrl() { return issueUrl; }
    public RunStatus getStatus() { return status; }
    public String getError() { return error; }
}
