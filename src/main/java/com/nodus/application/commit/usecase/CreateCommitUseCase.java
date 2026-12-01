package com.nodus.application.commit.usecase;

import com.nodus.application.commit.port.in.CreateCommitPort;
import com.nodus.application.index.port.in.BuildTreeFromIndexPort;
import com.nodus.application.index.port.out.IndexStorePort;
import com.nodus.application.init.port.out.RepositoryMetadataPort;
import com.nodus.application.reference.port.out.ReferenceStorePort;
import com.nodus.application.shared.InitializeRepositoryResult;
import com.nodus.application.storage.CommitStorageService;
import com.nodus.domain.commit.Commit;
import com.nodus.domain.index.Index;
import com.nodus.domain.object.ObjectId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Component
@RequiredArgsConstructor
public class CreateCommitUseCase implements CreateCommitPort {
    private static final String NODUS_DIRECTORY = ".nodus";

    private final RepositoryMetadataPort repositoryMetadata;
    private final IndexStorePort indexStore;
    private final BuildTreeFromIndexPort buildTreeFromIndex;
    private final ReferenceStorePort referenceStore;
    private final CommitStorageService commitStorageService;
    private final Clock clock;

    @Override
    public ObjectId commit(Path repositoryPath, String message, String author) throws IOException {
        Path repositoryRoot = repositoryPath.toAbsolutePath().normalize();
        Path nodusPath = repositoryRoot.resolve(NODUS_DIRECTORY);
        validateRepository(nodusPath);
        validateInput(message, author);

        Index index = indexStore.load(nodusPath);
        if (index.entries().isEmpty()) {
            throw new IOException("Nothing staged to commit.");
        }

        ObjectId rootTreeId = buildTreeFromIndex.build(repositoryRoot);
        String headTarget = referenceStore.readHeadTarget(nodusPath);
        ObjectId currentCommitId = referenceStore.readReference(nodusPath, headTarget).orElse(null);
        List<ObjectId> parents = currentCommitId == null ? List.of() : List.of(currentCommitId);

        if (currentCommitId != null) {
            Commit currentCommit = commitStorageService.load(nodusPath, currentCommitId);
            if (currentCommit.treeId().equals(rootTreeId)) {
                throw new IOException("Nothing staged to commit.");
            }
        }

        Commit commit = new Commit(rootTreeId, parents, author, Instant.now(clock), message);
        ObjectId commitId = commitStorageService.store(nodusPath, commit);
        referenceStore.updateReference(nodusPath, headTarget, commitId);
        return commitId;
    }

    private void validateRepository(Path nodusPath) throws IOException {
        if (repositoryMetadata.status(nodusPath) != InitializeRepositoryResult.ALREADY_INITIALIZED) {
            throw new IOException("Current directory is not a valid Nodus repository.");
        }
    }

    private void validateInput(String message, String author) throws IOException {
        if (message == null || message.isBlank()) {
            throw new IOException("Commit message cannot be empty.");
        }
        if (author == null || author.isBlank()) {
            throw new IOException("Commit author cannot be empty.");
        }
    }
}
