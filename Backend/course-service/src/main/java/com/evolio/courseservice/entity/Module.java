package com.evolio.courseservice.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Module {

    private String id;
    private String title;
    private String description;
    private Integer position;
    private List<Resource> resources = new ArrayList<>();
}
