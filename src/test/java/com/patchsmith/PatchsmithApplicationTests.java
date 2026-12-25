package com.patchsmith;

import io.temporal.client.WorkflowClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class PatchsmithApplicationTests {

	@Autowired
	private WorkflowClient workflowClient;

	/** Needs the database and Temporal containers: docker compose up -d */
	@Test
	void startsAndReachesTemporal() {
		// throws if the server cannot be reached
		workflowClient.getWorkflowServiceStubs().healthCheck();
	}

}
