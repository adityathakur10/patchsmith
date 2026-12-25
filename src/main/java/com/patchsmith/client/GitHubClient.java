package com.patchsmith.client;

import com.patchsmith.dto.Issue;
import com.patchsmith.dto.IssueRef;
import com.patchsmith.exception.InvalidIssueUrlException;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

/** Reads public issues. No token is needed, but GitHub then allows only 60 requests an hour. */
@Component
public class GitHubClient {

    private static final Pattern ISSUE_URL = Pattern.compile(
            "https://github\\.com/([A-Za-z0-9-]+)/(?!\\.\\.?/)([A-Za-z0-9._-]+)/issues/([0-9]{1,9})/?");

    private final RestClient restClient;

    public GitHubClient() {
        var requestFactory = new JdkClientHttpRequestFactory();
        requestFactory.setReadTimeout(Duration.ofSeconds(20));
        this.restClient = RestClient.builder()
                .baseUrl("https://api.github.com")
                .defaultHeader("Accept", "application/vnd.github+json")
                .defaultHeader("User-Agent", "patchsmith")
                .requestFactory(requestFactory)
                .build();
    }

    public IssueRef parse(String url) {
        Matcher matcher = ISSUE_URL.matcher(url.strip());
        if (!matcher.matches()) {
            throw new InvalidIssueUrlException();
        }
        return new IssueRef(matcher.group(1), matcher.group(2), Integer.parseInt(matcher.group(3)));
    }

    public Issue fetchIssue(IssueRef ref) {
        JsonNode json = restClient.get()
                .uri("/repos/{owner}/{repo}/issues/{number}", ref.owner(), ref.repo(), ref.number())
                .retrieve()
                .body(JsonNode.class);
        // GitHub serves pull requests from the same endpoint
        if (json.has("pull_request")) {
            throw new IllegalStateException("This link is a pull request, not an issue");
        }
        return new Issue(json.path("title").asString(""), json.path("body").asString(""));
    }
}
