package com.patchsmith.repository;

import com.patchsmith.entity.CodeFile;
import org.springframework.data.jpa.repository.JpaRepository;

/** Saving a CodeFile also saves its methods, in the same transaction. */
public interface CodeFileRepository extends JpaRepository<CodeFile, String> {
}
