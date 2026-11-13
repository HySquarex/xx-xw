package com.study.esnotes.auth;

import com.fasterxml.jackson.annotation.JsonFormat;

public record CurrentUser(@JsonFormat(shape = JsonFormat.Shape.STRING) long id,
                          String username, String nickname, String role) {
}
