package com.patchsmith.workflow;

import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;

/** The order of the steps for one run. */
@WorkflowInterface
public interface RunWorkflow {

    @WorkflowMethod
    void process(Long runId, String issueUrl);
}
