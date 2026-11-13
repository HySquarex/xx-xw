package com.study.esnotes.pojo.es;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

public record NoteIndex(@JsonProperty (value = "note_id")long noteId,
                        @JsonProperty (value = "author_id")long authorId,
                        String authorName,
                        String title,
                        String content,
                        String category,
                        List<String> tags,
                        String coverUrl,
                        String status,
                        int commentCount,
                        LocalDateTime publishedAt,
                        LocalDateTime createdAt,
                        LocalDateTime updatedAt) {
}
