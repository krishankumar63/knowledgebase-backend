package com.project.knowledge_base.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PdfChunk {
    private String filename;
    private String text;
    private int pageNumber;
}
