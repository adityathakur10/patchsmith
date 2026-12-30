package com.patchsmith.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.patchsmith.dto.SourceFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Uses a small repository created on disk, so it needs no internet. */
class GitClientTest {

    @TempDir
    Path temp;

    @Test
    void givesEveryRunItsOwnCopyOfTheLatestCode() throws Exception {
        Path source = temp.resolve("source");
        run("git", "init", "--quiet", source.toString());
        commit(source, "version one");

        var client = new GitClient(temp.resolve("home"));
        String url = source.toUri().toString();

        Path first = client.createWorkspace(url, 1L);
        commit(source, "version two");
        Path second = client.createWorkspace(url, 2L);

        assertEquals("version one", Files.readString(first.resolve("App.java")));
        assertEquals("version two", Files.readString(second.resolve("App.java")));

        // a retry of the same run starts again instead of failing
        Path retried = client.createWorkspace(url, 1L);
        assertEquals("version two", Files.readString(retried.resolve("App.java")));

        client.deleteWorkspace(1L);
        assertFalse(Files.exists(retried));
        assertTrue(Files.exists(second), "other runs keep their folder");
    }

    @Test
    void listsJavaFilesWithTheHashOfTheirContent() throws Exception {
        Path source = temp.resolve("source");
        run("git", "init", "--quiet", source.toString());
        Files.createDirectory(source.resolve("src"));
        Files.writeString(source.resolve("src/Copy.java"), "hello\n");
        Files.writeString(source.resolve("notes.txt"), "not Java");
        Files.writeString(source.resolve("Huge.java"), "x".repeat(300 * 1024));
        commit(source, "hello\n"); // writes App.java

        var client = new GitClient(temp.resolve("home"));
        Path workspace = client.createWorkspace(source.toUri().toString(), 1L);

        // git's hash of "hello" and a line break; the same content gives the same hash
        String hash = "ce013625030ba8dba906f756967f9e9ca394464a";
        assertEquals(
                List.of(new SourceFile("App.java", hash), new SourceFile("src/Copy.java", hash)),
                client.listJavaFiles(workspace));
    }

    private void commit(Path repo, String content) throws Exception {
        Files.writeString(repo.resolve("App.java"), content);
        run("git", "-C", repo.toString(), "add", ".");
        run("git", "-C", repo.toString(), "-c", "user.name=test", "-c", "user.email=test@example.com",
                "commit", "--quiet", "-m", content);
    }

    private void run(String... command) throws IOException, InterruptedException {
        // Not inheritIO(): git would share Maven's input pipe, and on Windows that stalls it.
        int exit = new ProcessBuilder(command)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(ProcessBuilder.Redirect.INHERIT)
                .start()
                .waitFor();
        assertEquals(0, exit, String.join(" ", command));
    }
}
