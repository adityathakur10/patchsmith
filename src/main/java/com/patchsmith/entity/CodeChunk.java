package com.patchsmith.entity;

import com.patchsmith.dto.CodeMethod;
import jakarta.persistence.*;

/** One method: the piece of code that will be searched. */
@Entity
@Table(name = "code_chunks")
public class CodeChunk {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "file_hash")
    private CodeFile file;

    private String className;

    private String methodName;

    private int startLine;

    private int endLine;

    private String searchText;

    protected CodeChunk() {
        // needed by JPA
    }

    CodeChunk(CodeFile file, CodeMethod method) {
        this.file = file;
        this.className = method.className();
        this.methodName = method.methodName();
        this.startLine = method.startLine();
        this.endLine = method.endLine();
        this.searchText = method.text();
    }
}
