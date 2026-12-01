package com.nodus.application.storage;

import com.nodus.domain.commit.Commit;
import com.nodus.domain.object.ObjectId;
import com.nodus.domain.object.ObjectType;
import com.nodus.domain.object.StoredRecord;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;

@Component
@RequiredArgsConstructor
public class CommitStorageService {
    private final CommitCodec commitCodec;
    private final ObjectStorageService objectStorageService;

    public ObjectId store(Path nodusPath, Commit commit) throws IOException {
        byte[] content = commitCodec.encode(commit);
        return objectStorageService.store(nodusPath, ObjectType.COMMIT, content);
    }

    public Commit load(Path nodusPath, ObjectId commitId) throws IOException {
        StoredRecord storedRecord = objectStorageService.load(nodusPath, commitId);
        if (storedRecord.type() != ObjectType.COMMIT) {
            throw new IOException("Object with ID " + commitId.value() + " is not a commit.");
        }

        try {
            return commitCodec.decode(storedRecord.content());
        } catch (IllegalArgumentException e) {
            throw new IOException("Commit object with ID " + commitId.value() + " has an invalid format.", e);
        }
    }
}
