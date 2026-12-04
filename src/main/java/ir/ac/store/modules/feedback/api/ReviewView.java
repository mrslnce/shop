package ir.ac.store.modules.feedback.api;

import java.time.Instant;
import java.util.UUID;

public record ReviewView(UUID id, String authorName, String text, Instant createdAt) { }
