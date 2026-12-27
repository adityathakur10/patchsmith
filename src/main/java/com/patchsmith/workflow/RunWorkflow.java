package com.patchsmith.workflow;

import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;

/** The order of the steps for one run. */
@WorkflowInterface
public interface RunWorkflow {

    /** The queue the workflow is started on and the worker watches. */
    String TASK_QUEUE = "patchsmith-runs";

    @WorkflowMethod
    void process(Long runId, String issueUrl);
}
