package com.patchsmith.entity;

import com.patchsmith.dto.CodeMethod;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Persistable;

/** The content of a Java file that has been parsed, known only by git's hash of it. */
@Entity
@Table(name = "code_files")
public class CodeFile implements Persistable<String> {

    @Id
    private String hash;

    @OneToMany(mappedBy = "file", cascade = CascadeType.PERSIST)
    private List<CodeChunk> chunks = new ArrayList<>();

    // the hash is set by us, so JPA cannot tell from it whether the row is new
    @Transient
    private boolean isNew = true;

    protected CodeFile() {
        // needed by JPA
    }

    public CodeFile(String hash) {
        this.hash = hash;
    }

    public void addMethod(CodeMethod method) {
        chunks.add(new CodeChunk(this, method));
    }

    @Override
    public String getId() { return hash; }

    @Override
    public boolean isNew() { return isNew; }

    @PostLoad
    @PostPersist
    void markSaved() {
        isNew = false;
    }
}
