package com.nodus.application.storage.port.in;

import com.nodus.domain.commit.Commit;
import com.nodus.domain.object.ObjectId;

import java.io.IOException;
import java.nio.file.Path;

public interface LoadCommitPort {
    Commit load(ObjectId objectId, Path repositoryPath) throws IOException;
}
