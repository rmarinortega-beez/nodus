package com.nodus.application.storage;

import com.nodus.domain.commit.Commit;
import com.nodus.domain.object.ObjectId;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Component
public class CommitCodec {
    private static final String NEWLINE = "\n";
    private static final String HEADER_SEPARATOR = "\n\n";

    public byte[] encode(Commit commit) {
        StringBuilder output = new StringBuilder();

        output.append("tree ").append(commit.treeId().value()).append(NEWLINE);
        commit.parents().forEach(parent -> output.append("parent ").append(parent.value()).append(NEWLINE));
        output.append("author ").append(commit.author()).append(NEWLINE);
        output.append("timestamp ").append(commit.createdAt().getEpochSecond()).append(NEWLINE);
        output.append(NEWLINE);
        output.append(commit.message());

        return output.toString().getBytes(StandardCharsets.UTF_8);
    }

    public Commit decode(byte[] content) {
        String payload = new String(content, StandardCharsets.UTF_8);
        int separatorIndex = payload.indexOf(HEADER_SEPARATOR);
        if (separatorIndex < 0) {
            throw new IllegalArgumentException("Invalid commit object: missing header separator");
        }

        String headers = payload.substring(0, separatorIndex);
        String message = payload.substring(separatorIndex + HEADER_SEPARATOR.length());

        ObjectId treeId = null;
        List<ObjectId> parents = new ArrayList<>();
        String author = null;
        Instant createdAt = null;
        boolean readingParents = false;

        for (String line : headers.split(NEWLINE, -1)) {
            if (line.isEmpty()) {
                throw new IllegalArgumentException("Invalid commit object: empty header");
            }

            if (line.startsWith("tree ")) {
                if (treeId != null) {
                    throw new IllegalArgumentException("Invalid commit object: duplicate tree header");
                }
                if (readingParents || author != null || createdAt != null) {
                    throw new IllegalArgumentException("Invalid commit object: tree header is out of order");
                }
                treeId = objectIdFromHeader(line, "tree");
            } else if (line.startsWith("parent ")) {
                if (treeId == null || author != null || createdAt != null) {
                    throw new IllegalArgumentException("Invalid commit object: parent header is out of order");
                }
                readingParents = true;
                parents.add(objectIdFromHeader(line, "parent"));
            } else if (line.startsWith("author ")) {
                if (author != null) {
                    throw new IllegalArgumentException("Invalid commit object: duplicate author header");
                }
                if (treeId == null || createdAt != null) {
                    throw new IllegalArgumentException("Invalid commit object: author header is out of order");
                }
                author = stringFromHeader(line, "author");
                if (author.isBlank()) {
                    throw new IllegalArgumentException("Invalid commit object: empty author");
                }
            } else if (line.startsWith("timestamp ")) {
                if (createdAt != null) {
                    throw new IllegalArgumentException("Invalid commit object: duplicate timestamp header");
                }
                if (treeId == null || author == null) {
                    throw new IllegalArgumentException("Invalid commit object: timestamp header is out of order");
                }
                createdAt = instantFromHeader(line);
            } else {
                throw new IllegalArgumentException("Invalid commit object: unknown header " + line);
            }
        }

        if (treeId == null) {
            throw new IllegalArgumentException("Invalid commit object: missing tree header");
        }
        if (author == null) {
            throw new IllegalArgumentException("Invalid commit object: missing author header");
        }
        if (createdAt == null) {
            throw new IllegalArgumentException("Invalid commit object: missing timestamp header");
        }

        return new Commit(treeId, parents, author, createdAt, message);
    }

    private ObjectId objectIdFromHeader(String line, String headerName) {
        String value = stringFromHeader(line, headerName);
        if (value.isBlank()) {
            throw new IllegalArgumentException("Invalid commit object: empty " + headerName);
        }

        return new ObjectId(value);
    }

    private String stringFromHeader(String line, String headerName) {
        return line.substring(headerName.length() + 1);
    }

    private Instant instantFromHeader(String line) {
        String value = stringFromHeader(line, "timestamp");
        if (value.isBlank()) {
            throw new IllegalArgumentException("Invalid commit object: empty timestamp");
        }

        try {
            return Instant.ofEpochSecond(Long.parseLong(value));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid commit object: invalid timestamp", e);
        }
    }
}
