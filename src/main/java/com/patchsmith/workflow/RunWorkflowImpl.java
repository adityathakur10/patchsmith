package com.patchsmith.workflow;

import com.patchsmith.dto.Issue;
import com.patchsmith.exception.IssueUnavailableException;
import com.patchsmith.exception.RepositoryTooLargeException;
import io.temporal.activity.ActivityOptions;
import io.temporal.common.RetryOptions;
import io.temporal.failure.ActivityFailure;
import io.temporal.failure.ApplicationFailure;
import io.temporal.spring.boot.WorkflowImpl;
import io.temporal.workflow.Workflow;
import java.time.Duration;

// no @Component: Temporal creates a new instance of this class for each run
@WorkflowImpl(taskQueues = RunWorkflow.TASK_QUEUE)
public class RunWorkflowImpl implements RunWorkflow {

    // each step needs its own timeout and retries
    private final RunActivities github = stub(Duration.ofSeconds(30), 4, Duration.ofSeconds(5));
    private final RunActivities model = stub(Duration.ofMinutes(2), 4, Duration.ofSeconds(30));
    private final RunActivities database = stub(Duration.ofSeconds(10), 5, Duration.ofSeconds(1));
    private final RunActivities download = stub(Duration.ofMinutes(6), 3, Duration.ofSeconds(10));
    private final RunActivities indexing = stub(Duration.ofMinutes(10), 3, Duration.ofSeconds(5));
    private final RunActivities cleanup = stub(Duration.ofMinutes(1), 3, Duration.ofSeconds(5));

    @Override
    public void process(Long runId, String issueUrl) {
        try {
            Issue issue=github.fetchIssue(runId, issueUrl);
            model.generateSpec(runId,issue);
            String workspace = download.cloneRepository(runId, issueUrl);
            indexing.mapRepository(runId, workspace);
            database.markCompleted(runId);
        } catch (ActivityFailure e)    {
            String reason = e.getCause() instanceof ApplicationFailure failure
                    ? failure.getOriginalMessage()     // just our message
                    : e.getCause().getMessage();       // e.g. a timeout
            database.markFailed(runId, reason);
            deleteRepository(runId);
            throw e;
        }
        deleteRepository(runId);
    }

    // a folder that cannot be deleted should not change the result of the run
    private void deleteRepository(Long runId) {
        try {
            cleanup.deleteRepository(runId);
        } catch (ActivityFailure e) {
            Workflow.getLogger(RunWorkflowImpl.class)
                    .warn("Could not delete the folder of run {}", runId, e);
        }
    }

    private static RunActivities stub(Duration timeout, int maxAttempts, Duration firstWait) {
        return Workflow.newActivityStub(RunActivities.class, ActivityOptions.newBuilder()
                .setStartToCloseTimeout(timeout)
                .setRetryOptions(RetryOptions.newBuilder()
                        .setInitialInterval(firstWait)
                        .setBackoffCoefficient(2)
                        .setMaximumAttempts(maxAttempts)
                        .setDoNotRetry(IssueUnavailableException.class.getName(),
                                RepositoryTooLargeException.class.getName())
                        .build())
                .build());
    }
}
