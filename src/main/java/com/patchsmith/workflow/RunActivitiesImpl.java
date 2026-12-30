package com.patchsmith.workflow;

import com.patchsmith.client.GitClient;
import com.patchsmith.client.GitHubClient;
import com.patchsmith.dto.Issue;
import com.patchsmith.dto.IssueRef;
import com.patchsmith.dto.MapSummary;
import com.patchsmith.dto.SpecResult;
import com.patchsmith.entity.AgentStep;
import com.patchsmith.entity.Run;
import com.patchsmith.repository.AgentStepRepository;
import com.patchsmith.repository.RunRepository;
import com.patchsmith.service.CodeIndexService;
import com.patchsmith.service.SpecService;
import io.temporal.spring.boot.ActivityImpl;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Path;
import java.util.Optional;

@Component
@ActivityImpl(taskQueues = RunWorkflow.TASK_QUEUE)
public class RunActivitiesImpl implements RunActivities{

    private static final String FETCH_ISSUE="fetch_issue";
    private static final String GENERATE_SPEC="generate_spec";
    private static final String MAP_REPOSITORY="map_repository";

    private final GitHubClient github;
    private final GitClient git;
    private final CodeIndexService codeIndex;
    private final RunRepository runRepo;
    private final AgentStepRepository stepRepo;
    private final JsonMapper json;
    private final SpecService specService;

    public RunActivitiesImpl(GitHubClient github, RunRepository runRepo, AgentStepRepository stepRepo,JsonMapper json,
                             SpecService specService, GitClient git, CodeIndexService codeIndex) {
        this.git = git;
        this.codeIndex = codeIndex;
        this.github = github;
        this.runRepo = runRepo;
        this.stepRepo = stepRepo;
        this.json=json;
        this.specService=specService;
    }

    @Override
    public Issue fetchIssue(Long runId,String issueUrl){
        Optional<AgentStep> saved=stepRepo.findByRunIdAndStepKey(runId,FETCH_ISSUE);
        if(saved.isPresent()){
            AgentStep step=saved.get();
            String output=step.getOutput();

            return json.readValue(output,Issue.class);
        }

        long start =System.currentTimeMillis();
        IssueRef issueRef= github.parse(issueUrl);
        Issue issue= github.fetchIssue(issueRef);
        
        Run run=runRepo.findById(runId).orElseThrow();
        
        stepRepo.save(new AgentStep(
            run,
            FETCH_ISSUE,
            json.writeValueAsString(issueRef),
            json.writeValueAsString(issue),
            null,
            null,
            System.currentTimeMillis() - start
        ));

        return issue;
        }

    
    @Override
    public void generateSpec(Long runId, Issue issue) {
        if(stepRepo.findByRunIdAndStepKey(runId,GENERATE_SPEC).isPresent()){
            return;
        }

        long start =System.currentTimeMillis();
        SpecResult result= specService.generate(issue);

        Run run=runRepo.findById(runId).orElseThrow();

        stepRepo.save(new AgentStep(
            run,
            GENERATE_SPEC,
            json.writeValueAsString(issue),
            json.writeValueAsString(result.spec()),
            result.inputTokens(),
            result.outputTokens(),
            System.currentTimeMillis() - start
        ));
    }

    // nothing to check first: downloading again simply replaces the folder
    @Override
    public String cloneRepository(Long runId, String issueUrl) {
        return git.createWorkspace(github.parse(issueUrl), runId).toString();
    }

    @Override
    public void mapRepository(Long runId, String workspace) {
        if (stepRepo.findByRunIdAndStepKey(runId, MAP_REPOSITORY).isPresent()) {
            return;
        }

        long start = System.currentTimeMillis();
        Path folder = Path.of(workspace);
        MapSummary summary = codeIndex.index(folder, git.listJavaFiles(folder));

        Run run = runRepo.findById(runId).orElseThrow();

        stepRepo.save(new AgentStep(
            run,
            MAP_REPOSITORY,
            json.writeValueAsString(workspace),
            json.writeValueAsString(summary),
            null,
            null,
            System.currentTimeMillis() - start
        ));
    }

    @Override
    public void deleteRepository(Long runId) {
        git.deleteWorkspace(runId);
    }

    @Override
    public void markCompleted(Long runId) {
        Run run=runRepo.findById(runId).orElseThrow();
        run.complete();
        runRepo.save(run);
    }

    @Override
    public void markFailed(Long runId, String reason) {
        Run run=runRepo.findById(runId).orElseThrow();
        run.fail(reason);
        runRepo.save(run);
    }
}
