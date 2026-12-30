package com.patchsmith.workflow;

import com.patchsmith.dto.Issue;
import io.temporal.activity.ActivityInterface;

/** The steps that touch the outside world: GitHub, the model, git, the disk and the database. */
@ActivityInterface
public interface RunActivities {

    Issue fetchIssue(Long runId, String issueUrl);

    void generateSpec(Long runId, Issue issue);

    /** Downloads the repository and returns the folder it is in. */
    String cloneRepository(Long runId, String issueUrl);

    void mapRepository(Long runId, String workspace);

    void deleteRepository(Long runId);

    void markCompleted(Long runId);

    void markFailed(Long runId, String reason);
}
