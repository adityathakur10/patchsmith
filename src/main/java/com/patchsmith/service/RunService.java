package com.patchsmith.service;

import com.patchsmith.client.GitHubClient;
import com.patchsmith.dto.Issue;
import com.patchsmith.dto.IssueRef;
import com.patchsmith.dto.RunResponse;
import com.patchsmith.dto.Spec;
import com.patchsmith.dto.SpecResult;
import com.patchsmith.entity.AgentStep;
import com.patchsmith.entity.Run;
import com.patchsmith.exception.RunNotFoundException;
import com.patchsmith.repository.AgentStepRepository;
import com.patchsmith.repository.RunRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

/**
 * Runs the stage 1 flow. Deliberately not @Transactional: a database transaction
 * should not stay open while we wait for GitHub or the model.
 */
@Service
public class RunService {

    private static final Logger log = LoggerFactory.getLogger(RunService.class);
    private static final String FETCH_ISSUE = "fetch_issue";
    private static final String GENERATE_SPEC = "generate_spec";

    private final RunRepository runs;
    private final AgentStepRepository steps;
    private final GitHubClient gitHub;
    private final SpecService specService;
    private final JsonMapper json;

    public RunService(RunRepository runs, AgentStepRepository steps, GitHubClient gitHub,
                      SpecService specService, JsonMapper json) {
        this.runs = runs;
        this.steps = steps;
        this.gitHub = gitHub;
        this.specService = specService;
        this.json = json;
    }

    public RunResponse create(String issueUrl) {
        IssueRef ref = gitHub.parse(issueUrl); // reject a bad link before saving anything
        Run run = runs.save(new Run(issueUrl.strip()));
        try {
            long start = System.currentTimeMillis();
            Issue issue = gitHub.fetchIssue(ref);
            saveStep(run, FETCH_ISSUE, ref, issue, null, null, start);

            start = System.currentTimeMillis();
            SpecResult result = specService.generate(issue);
            saveStep(run, GENERATE_SPEC, issue, result.spec(),
                    result.inputTokens(), result.outputTokens(), start);

            run.complete();
            return toResponse(runs.save(run), result.spec());
        } catch (RuntimeException e) {
            log.error("Run {} failed", run.getId(), e);
            run.fail(e.getMessage());
            return toResponse(runs.save(run), null);
        }
    }

    public RunResponse get(Long id) {
        Run run = runs.findById(id).orElseThrow(() -> new RunNotFoundException(id));
        Spec spec = steps.findByRunIdAndStepKey(id, GENERATE_SPEC)
                .map(step -> json.readValue(step.getOutput(), Spec.class))
                .orElse(null);
        return toResponse(run, spec);
    }

    private void saveStep(Run run, String key, Object input, Object output,
                          Integer inputTokens, Integer outputTokens, long start) {
        steps.save(new AgentStep(run, key,
                json.writeValueAsString(input), json.writeValueAsString(output),
                inputTokens, outputTokens, System.currentTimeMillis() - start));
    }

    private RunResponse toResponse(Run run, Spec spec) {
        return new RunResponse(run.getId(), run.getStatus(), run.getError(), spec);
    }
}
