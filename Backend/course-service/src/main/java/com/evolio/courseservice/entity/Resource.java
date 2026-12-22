package com.evolio.courseservice.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Resource {

    private String id;
    private String title;
    private String description;
    private ResourceType type;
    private String url;
    private Integer position;
    private LocalDateTime createdAt;
}
