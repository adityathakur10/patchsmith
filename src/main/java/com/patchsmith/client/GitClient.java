package com.patchsmith.client;

import com.patchsmith.dto.IssueRef;
import com.patchsmith.dto.SourceFile;
import com.patchsmith.exception.RepositoryTooLargeException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Runs the git program to put a repository's code on disk. */
@Component
public class GitClient {

    private static final long TIMEOUT_MINUTES = 5;
    private static final long MAX_FILE_BYTES = 200 * 1024; // larger is usually generated code
    private static final int MAX_JAVA_FILES = 2_000;

    private final Path workspaces;

    public GitClient(@Value("${patchsmith.home:data}") Path home) {
        this.workspaces = home.toAbsolutePath().resolve("workspaces");
    }

    /** Downloads the latest code into a folder used only by this run. */
    public Path createWorkspace(IssueRef ref, Long runId) {
        String url = "https://github.com/" + ref.owner() + "/" + ref.repo() + ".git";
        return createWorkspace(url, runId);
    }

    // separate so that a test can pass a local repository instead of GitHub
    Path createWorkspace(String url, Long runId) {
        // an attempt that stopped halfway leaves a folder, which git would refuse to reuse
        deleteWorkspace(runId);
        Path workspace = workspace(runId);
        git("clone", "--quiet", "--depth", "1", url, workspace.toString());
        return workspace;
    }

    /** The Java files git tracks in the workspace, each with the hash of its content. */
    public List<SourceFile> listJavaFiles(Path workspace) {
        // -z ends each entry with a zero character and leaves unusual file names unchanged
        String output = git("-C", workspace.toString(), "ls-files", "-s", "-z", "--", "*.java");

        List<SourceFile> files = new ArrayList<>();
        for (String entry : output.split("\0")) {
            if (!entry.startsWith("100")) { // normal files only, not links
                continue;
            }
            // an entry looks like: 100644 <hash> 0<tab><path>
            String[] parts = entry.split("\t", 2);
            String hash = parts[0].split(" ")[1];
            String path = parts[1];
            if (workspace.resolve(path).toFile().length() <= MAX_FILE_BYTES) {
                files.add(new SourceFile(path, hash));
            }
        }
        if (files.size() > MAX_JAVA_FILES) {
            throw new RepositoryTooLargeException("Repository is too large: " + files.size()
                    + " Java files, the limit is " + MAX_JAVA_FILES);
        }
        return files;
    }

    public void deleteWorkspace(Long runId) {
        Path workspace = workspace(runId);
        if (Files.notExists(workspace)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(workspace)) {
            // reverse order empties each folder before the folder itself is deleted
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                path.toFile().setWritable(true); // Windows won't delete git's read-only files
                Files.delete(path);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Path workspace(Long runId) {
        return workspaces.resolve("run-" + runId);
    }

    /** Runs one git command and returns what it printed. */
    private String git(String... args) {
        // The command is a list and no shell is involved, so a name cannot add a command.
        List<String> command = new ArrayList<>(List.of("git",
                "-c", "core.longpaths=true",   // Windows limits path length otherwise
                "-c", "core.symlinks=false",   // a repository cannot link outside its folder
                "-c", "credential.helper="));  // public repositories only: never use saved logins
        command.addAll(List.of(args));
        try {
            // two files, so that a warning from git never gets mixed into its result
            Path output = Files.createTempFile("git-", ".out");
            Path errors = Files.createTempFile("git-", ".err");
            try {
                var builder = new ProcessBuilder(command)
                        .redirectOutput(output.toFile())
                        .redirectError(errors.toFile());
                builder.environment().put("GIT_TERMINAL_PROMPT", "0"); // fail, don't ask for a password
                Process process = builder.start();
                if (!process.waitFor(TIMEOUT_MINUTES, TimeUnit.MINUTES)) {
                    process.descendants().forEach(ProcessHandle::destroyForcibly);
                    process.destroyForcibly().waitFor();
                    throw new IllegalStateException("git " + String.join(" ", args) + " timed out");
                }
                if (process.exitValue() != 0) {
                    throw new IllegalStateException("git " + String.join(" ", args)
                            + " failed: " + Files.readString(errors).strip());
                }
                return Files.readString(output);
            } finally {
                Files.deleteIfExists(output);
                Files.deleteIfExists(errors);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while running git", e);
        }
    }
}
