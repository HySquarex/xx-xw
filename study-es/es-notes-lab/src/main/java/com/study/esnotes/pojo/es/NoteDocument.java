package com.study.esnotes.pojo.es;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.study.esnotes.note.Note;

public record NoteDocument(@JsonProperty (value = "note_id")long noteId,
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



    public static NoteDocument fromNote(Note note, String authorName){
        if (Objects.nonNull(note)) {
            return new NoteDocument(note.id(),
                          note.authorId(),
                        authorName,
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
