package com.nodus.domain.commit;

import com.nodus.domain.object.ObjectId;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

public record Commit(
        ObjectId treeId,
        List<ObjectId> parents,
        String author,
        Instant createdAt,
        String message
) {
    public Commit {
        Objects.requireNonNull(treeId, "treeId");
        Objects.requireNonNull(parents, "parents");
        Objects.requireNonNull(author, "author");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(message, "message");

        if (author.isBlank()) {
            throw new IllegalArgumentException("Commit author cannot be empty");
        }
        if (author.indexOf('\n') >= 0 || author.indexOf('\r') >= 0) {
            throw new IllegalArgumentException("Commit author cannot contain line breaks");
        }

        parents = List.copyOf(parents);
        for (ObjectId parent : parents) {
            Objects.requireNonNull(parent, "parent");
        }

        createdAt = createdAt.truncatedTo(java.time.temporal.ChronoUnit.SECONDS);
    }
}
