package com.patchsmith.workflow;

import com.patchsmith.dto.Issue;
import io.temporal.activity.ActivityInterface;

/** The steps that touch the outside world: GitHub, the model and the database. */
@ActivityInterface
public interface RunActivities {

    Issue fetchIssue(Long runId, String issueUrl);

    void generateSpec(Long runId, Issue issue);

    void markCompleted(Long runId);

    void markFailed(Long runId, String reason);
}
