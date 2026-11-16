package com.study.esnotes.note;

import com.fasterxml.jackson.annotation.JsonFormat;

import javax.annotation.Tainted;
import java.beans.Transient;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

public record Note(@JsonFormat(shape = JsonFormat.Shape.STRING) long id,
                   @JsonFormat(shape = JsonFormat.Shape.STRING) long authorId,
                   @Transient String authorName, String title, String content, String category, List<String> tags,
                   String coverUrl, String status, int commentCount, LocalDateTime publishedAt,
                   LocalDateTime createdAt, LocalDateTime updatedAt) {
}
