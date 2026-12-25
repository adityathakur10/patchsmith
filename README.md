# patchsmith

An LLM project in Java and Spring AI. The goal is a tool that turns a GitHub issue into a tested code change and a draft pull request.

**Status: work in progress.** Today it turns a GitHub issue into a structured specification. It does not change any code yet.

## What works now

`POST /runs` with a link to a public GitHub issue:

1. Fetches the issue's title and body from the GitHub API.
2. Asks an LLM (`openai/gpt-oss-120b` on Groq) for a specification: summary, acceptance criteria and open questions.
3. Converts the reply into a Java record, checks it is complete and retries once if not.
4. Saves each step in PostgreSQL with its input, output, token counts and latency.

`GET /runs/{id}` returns the result.

Example response (shortened):

```json
{
  "runId": 1,
  "status": "COMPLETED",
  "spec": {
    "summary": "...",
    "acceptanceCriteria": ["..."],
    "openQuestions": []
  }
}
```

## Stack

Java 21, Spring Boot 4, Spring AI 2, PostgreSQL, Flyway, JPA, Docker Compose.

## Roadmap

- [x] Issue to specification
- [ ] Temporal workflow (server and client connected, workflow not written yet)
- [ ] Clone the repository and map its classes and methods
- [ ] Keyword and embedding search over code (RAG)
- [ ] Plan and apply code edits
- [ ] Run tests in a Docker sandbox, with one repair attempt
- [ ] Draft pull request
- [ ] Evaluation on a fixed set of issues

## Lessons so far

Specifications were compared by hand against the original issues.

- `gpt-oss-20b` sometimes gave wrong line numbers or missed the main bug, even after prompt changes and temperature 0.
- `gpt-oss-120b` with the same prompt did noticeably better on the same issue.
- A valid JSON shape does not mean the content is true: one specification still treated the current buggy behaviour as wanted.

## Run

Requirements: Java 21, Maven, Docker Desktop and a free Groq API key.

Create a `.env` file in the project folder:

    GROQ_API_KEY=your-key

Then:

    docker compose up -d
    mvn spring-boot:run

Try it (PowerShell):

    Invoke-RestMethod http://localhost:8080/runs -Method Post -ContentType application/json -Body '{"issueUrl":"https://github.com/owner/repo/issues/1"}'
    Invoke-RestMethod http://localhost:8080/runs/1

The Temporal dashboard is at http://localhost:8233.

## Tests

    mvn test

The application test needs the Docker containers and the `.env` file. These run without them:

    mvn test "-Dtest=GitHubClientTest,SpecServiceTest"
