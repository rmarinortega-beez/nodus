package com.nodus.infrastructure.adapters.out.filesystem.reference;

import com.nodus.application.reference.port.out.ReferenceStorePort;
import com.nodus.domain.object.ObjectId;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;

@Component
public class FileSystemReferenceStore implements ReferenceStorePort {
    private static final String HEAD_FILE = "HEAD";
    private static final String HEAD_PREFIX = "ref: ";
    private static final String DEFAULT_HEAD_TARGET = "refs/heads/main";
    private static final String REFERENCES_PREFIX = "refs/heads/";

    @Override
    public void initialize(Path nodusPath) throws IOException {
        Files.createDirectories(nodusPath.resolve("refs").resolve("heads"));
        Path headPath = nodusPath.resolve(HEAD_FILE);

        if (Files.exists(headPath)) {
            readHeadTarget(nodusPath);
            return;
        }

        Files.writeString(headPath, HEAD_PREFIX + DEFAULT_HEAD_TARGET + "\n", StandardCharsets.UTF_8);
    }

    @Override
    public String readHeadTarget(Path nodusPath) throws IOException {
        Path headPath = nodusPath.resolve(HEAD_FILE);
        if (!Files.exists(headPath)) {
            throw new IOException("Nodus HEAD does not exist.");
        }

        String content = Files.readString(headPath, StandardCharsets.UTF_8);
        if (!content.endsWith("\n")) {
            throw new IOException("Invalid Nodus HEAD: missing newline.");
        }

        String target = content.substring(0, content.length() - 1);
        if (!target.startsWith(HEAD_PREFIX) || !isSupportedReference(target.substring(HEAD_PREFIX.length()))) {
            throw new IOException("Invalid Nodus HEAD reference.");
        }

        return target.substring(HEAD_PREFIX.length());
    }

    @Override
    public Optional<ObjectId> readReference(Path nodusPath, String reference) throws IOException {
        Path referencePath = referencePath(nodusPath, reference);
        if (!Files.exists(referencePath)) {
            return Optional.empty();
        }

        String content = Files.readString(referencePath, StandardCharsets.UTF_8);
        if (!content.endsWith("\n")) {
            throw new IOException("Invalid reference " + reference + ": missing newline.");
        }

        String objectId = content.substring(0, content.length() - 1);
        if (objectId.isBlank() || objectId.indexOf('\n') >= 0 || objectId.indexOf('\r') >= 0) {
            throw new IOException("Invalid reference " + reference + ".");
        }

        return Optional.of(new ObjectId(objectId));
    }

    @Override
    public void updateReference(Path nodusPath, String reference, ObjectId commitId) throws IOException {
        Path referencePath = referencePath(nodusPath, reference);
        Files.createDirectories(referencePath.getParent());
        Path temporaryPath = Files.createTempFile(referencePath.getParent(), referencePath.getFileName() + ".tmp-", "");
        try {
            Files.writeString(temporaryPath, commitId.value() + "\n", StandardCharsets.UTF_8);
            try {
                Files.move(temporaryPath, referencePath,
                        StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporaryPath, referencePath, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporaryPath);
        }
    }

    private Path referencePath(Path nodusPath, String reference) throws IOException {
        if (!isSupportedReference(reference)) {
            throw new IOException("Unsupported or unsafe reference: " + reference);
        }

        Path refsRoot = nodusPath.resolve("refs").resolve("heads").toAbsolutePath().normalize();
        Path path = nodusPath.resolve(reference).toAbsolutePath().normalize();
        if (!path.startsWith(refsRoot)) {
            throw new IOException("Reference escapes refs/heads: " + reference);
        }
        return path;
    }

    private boolean isSupportedReference(String reference) {
        if (!reference.startsWith(REFERENCES_PREFIX)) {
            return false;
        }

        String branch = reference.substring(REFERENCES_PREFIX.length());
        return branch.matches("[A-Za-z0-9._-]+");
    }
}
