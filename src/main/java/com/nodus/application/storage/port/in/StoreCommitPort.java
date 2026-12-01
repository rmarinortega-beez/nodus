package com.nodus.application.storage.port.in;

import com.nodus.domain.commit.Commit;
import com.nodus.domain.object.ObjectId;

import java.io.IOException;
import java.nio.file.Path;

public interface StoreCommitPort {
    ObjectId store(Commit commit, Path repositoryPath) throws IOException;
}
