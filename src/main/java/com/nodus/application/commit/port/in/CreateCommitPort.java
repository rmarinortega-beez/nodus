package com.nodus.application.commit.port.in;

import com.nodus.domain.object.ObjectId;

import java.io.IOException;
import java.nio.file.Path;

public interface CreateCommitPort {
    ObjectId commit(Path repositoryPath, String message, String author) throws IOException;
}
