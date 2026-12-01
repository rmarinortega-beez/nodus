package com.nodus.application.storage.usecase;

import com.nodus.application.init.port.out.RepositoryMetadataPort;
import com.nodus.application.shared.InitializeRepositoryResult;
import com.nodus.application.storage.CommitStorageService;
import com.nodus.application.storage.port.in.LoadCommitPort;
import com.nodus.domain.commit.Commit;
import com.nodus.domain.object.ObjectId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;

@Component
@RequiredArgsConstructor
public class LoadCommitUseCase implements LoadCommitPort {
    private final RepositoryMetadataPort repositoryMetadata;
    private final CommitStorageService commitStorageService;

    @Override
    public Commit load(ObjectId objectId, Path repositoryPath) throws IOException {
        Path nodusPath = repositoryPath.resolve(".nodus");
        if (repositoryMetadata.status(nodusPath) != InitializeRepositoryResult.ALREADY_INITIALIZED) {
            throw new IOException("Current directory is not a valid Nodus repository.");
        }

        return commitStorageService.load(nodusPath, objectId);
    }
}
