package com.xx.rpc.api;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@Builder
public class User implements Serializable {
    private Integer id;
    private String name;
    private String phone;
}
