package com.nodus.application.reference.port.out;

import com.nodus.domain.object.ObjectId;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;

public interface ReferenceStorePort {
    void initialize(Path nodusPath) throws IOException;

    String readHeadTarget(Path nodusPath) throws IOException;

    Optional<ObjectId> readReference(Path nodusPath, String reference) throws IOException;

    void updateReference(Path nodusPath, String reference, ObjectId commitId) throws IOException;
}
