package com.nodus.infrastructure.adapters.in.cli.commit;

import com.nodus.application.commit.port.in.CreateCommitPort;
import com.nodus.domain.object.ObjectId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.nio.file.Path;
import java.util.concurrent.Callable;

@Command(
        name = "commit",
        description = "Create a commit from the Nodus index"
)
@Component
@RequiredArgsConstructor
public class CommitCommand implements Callable<Integer> {
    @Option(names = {"-m", "--message"}, required = true, description = "Commit message")
    private String message;

    @Option(names = "--author", description = "Commit author")
    private String author;

    private final CreateCommitPort createCommitPort;
    private final Path currentDirectory = Path.of("").toAbsolutePath().normalize();

    @Override
    public Integer call() throws Exception {
        String resolvedAuthor = author == null ? System.getProperty("user.name", "unknown") : author;
        ObjectId commitId = createCommitPort.commit(currentDirectory, message, resolvedAuthor);
        System.out.println("Created commit: " + commitId.value());
        return 0;
    }
}
