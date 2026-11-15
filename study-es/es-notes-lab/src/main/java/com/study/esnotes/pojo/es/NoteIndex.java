package com.study.esnotes.pojo.es;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.study.esnotes.note.Note;

import lombok.AllArgsConstructor;
import lombok.Data;

@AllArgsConstructor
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



    public static NoteIndex fromNote(Note note){
        if (Objects.nonNull(note)) {
            new NoteIndex(note.id(),
                          note.authorId(),
                          note.authorName(),
                          note.title(),
                          note.content(),
                          note.category(),
                          note.tags(),
                          note.coverUrl(),
                          note.status(),
                          note.commentCount(),
                          note.publishedAt(),
                          note.createdAt(),
                          note.updatedAt()
                         );
        }
        return null;

    }
}
