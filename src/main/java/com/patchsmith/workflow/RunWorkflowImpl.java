package com.patchsmith.workflow;

import com.patchsmith.dto.Issue;
import com.patchsmith.exception.IssueUnavailableException;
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

    @Override
    public void process(Long runId, String issueUrl) {
        try {
            Issue issue=github.fetchIssue(runId, issueUrl);
            model.generateSpec(runId,issue);
            database.markCompleted(runId);
        } catch (ActivityFailure e)    {
            String reason = e.getCause() instanceof ApplicationFailure failure
                    ? failure.getOriginalMessage()     // just our message
                    : e.getCause().getMessage();       // e.g. a timeout
            database.markFailed(runId, reason);
            throw e;
        }

    }

    private static RunActivities stub(Duration timeout, int maxAttempts, Duration firstWait) {
        return Workflow.newActivityStub(RunActivities.class, ActivityOptions.newBuilder()
                .setStartToCloseTimeout(timeout)
                .setRetryOptions(RetryOptions.newBuilder()
                        .setInitialInterval(firstWait)
                        .setBackoffCoefficient(2)
                        .setMaximumAttempts(maxAttempts)
                        .setDoNotRetry(IssueUnavailableException.class.getName())
                        .build())
                .build());
    }
}
