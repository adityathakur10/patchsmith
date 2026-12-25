package com.patchsmith.entity;

import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** One step of a run: what went in, what came out, and what it cost. */
@Entity
@Table(name = "agent_steps")
public class AgentStep {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "run_id")
    private Run run;

    private String stepKey;

    @JdbcTypeCode(SqlTypes.JSON)
    private String input;

    @JdbcTypeCode(SqlTypes.JSON)
    private String output;

    private Integer inputTokens;

    private Integer outputTokens;

    private long latencyMs;

    private Instant createdAt;

    protected AgentStep() {
        // needed by JPA
    }

    public AgentStep(Run run, String stepKey, String input, String output,
                     Integer inputTokens, Integer outputTokens, long latencyMs) {
        this.run = run;
        this.stepKey = stepKey;
        this.input = input;
        this.output = output;
        this.inputTokens = inputTokens;
        this.outputTokens = outputTokens;
        this.latencyMs = latencyMs;
        this.createdAt = Instant.now();
    }

    public String getOutput() { return output; }
}
