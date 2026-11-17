package com.study.esnotes.pojo.es;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.study.esnotes.note.Note;
import com.study.esnotes.constant.EsIndexConstant;
import org.springframework.cglib.core.Local;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

@Document(indexName = EsIndexConstant.NOTE_INDEX, createIndex = false)
public record NoteDocument(@Field("note_id") @JsonProperty (value = "note_id")@Id long noteId,
                           @Field("author_id") @JsonProperty (value = "author_id")long authorId,
                           @JsonProperty("author_name") String authorName,
                           String title,
                           String content,
                           String category,
                           List<String> tags,
                           @JsonProperty("cover_url") String coverUrl,
                           String status,
                           @JsonProperty("comment_count") int commentCount,
                           @Field(type = FieldType.Date, format = {}, pattern = "uuuu-MM-dd HH:mm:ss")
                           @JsonProperty("updated_at")
                           LocalDateTime updatedAt,
                           @JsonProperty("published_at")
                           LocalDateTime publishedAt

) {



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
                          note.updatedAt(),
                    note.publishedAt()
                         );
        }
        return null;

    }
}
