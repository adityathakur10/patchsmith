package com.patchsmith.service;

import com.patchsmith.client.GitHubClient;
import com.patchsmith.dto.RunResponse;
import com.patchsmith.dto.Spec;
import com.patchsmith.entity.Run;
import com.patchsmith.exception.RunNotFoundException;
import com.patchsmith.repository.AgentStepRepository;
import com.patchsmith.repository.RunRepository;
import com.patchsmith.workflow.RunWorkflow;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowOptions;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

/**
 * Creates and reads runs. The work itself happens in the Temporal workflow.
 * Deliberately not @Transactional: the run must be saved before the workflow starts.
 */
@Service
public class RunService {

    private static final String GENERATE_SPEC = "generate_spec";

    private final RunRepository runs;
    private final AgentStepRepository steps;
    private final JsonMapper json;
    private final WorkflowClient workflowClient;
    private final GitHubClient gitHub;

    public RunService(RunRepository runs, AgentStepRepository steps,
                      JsonMapper json, WorkflowClient workflowClient,
                      GitHubClient gitHub) {
        this.runs = runs;
        this.steps = steps;
        this.json = json;
        this.workflowClient = workflowClient;
        this.gitHub = gitHub;
    }

    public RunResponse create(String issueUrl) {
        gitHub.parse(issueUrl); // rejects a bad link before anything is saved
        Run run = runs.save(new Run(issueUrl.strip()));
        RunWorkflow workflow = workflowClient.newWorkflowStub(RunWorkflow.class,
                WorkflowOptions.newBuilder()
                        .setWorkflowId("run-" + run.getId())
                        .setTaskQueue(RunWorkflow.TASK_QUEUE)
                        .build());

        WorkflowClient.start(workflow::process, run.getId(), run.getIssueUrl());
        return toResponse(run, null); // still RUNNING: the spec comes later
    }

    public RunResponse get(Long id) {
        Run run = runs.findById(id).orElseThrow(() -> new RunNotFoundException(id));
        Spec spec = steps.findByRunIdAndStepKey(id, GENERATE_SPEC)
                .map(step -> json.readValue(step.getOutput(), Spec.class))
                .orElse(null);
        return toResponse(run, spec);
    }

    private RunResponse toResponse(Run run, Spec spec) {
        return new RunResponse(run.getId(), run.getStatus(), run.getError(), spec);
    }
}
