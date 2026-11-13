package com.study.esnotes.note;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record NoteInput(@NotBlank @Size(max = 160) String title, @NotBlank String content,
                        @NotBlank @Size(max = 64) String category,
                        @NotNull List<@NotBlank @Size(max = 64) String> tags,
                        @Size(max = 2048) String coverUrl) {
}
