package com.patchsmith.client;

import static org.junit.jupiter.api.Assertions.*;

import com.patchsmith.dto.IssueRef;
import com.patchsmith.exception.InvalidIssueUrlException;
import org.junit.jupiter.api.Test;

class GitHubClientTest {

    private final GitHubClient client = new GitHubClient();

    @Test
    void readsOwnerRepoAndNumber() {
        assertEquals(new IssueRef("octo", "shop", 12),
                client.parse("https://github.com/octo/shop/issues/12"));
    }

    @Test
    void rejectsOtherLinks() {
        for (String url : new String[] {
                "https://github.com/octo/shop/pull/12",
                "https://example.com/octo/shop/issues/12",
                "https://github.com/octo/../issues/12",
                "not a link"}) {
            assertThrows(InvalidIssueUrlException.class, () -> client.parse(url), url);
        }
    }
}
