package com.patchsmith.service;

import com.patchsmith.dto.CodeMethod;
import com.patchsmith.dto.MapSummary;
import com.patchsmith.dto.SourceFile;
import com.patchsmith.entity.CodeFile;
import com.patchsmith.repository.CodeFileRepository;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

/** Records the methods of every file that has not been parsed before. */
@Service
public class CodeIndexService {

    private static final Logger log = LoggerFactory.getLogger(CodeIndexService.class);

    private final JavaMethodParser parser;
    private final CodeFileRepository codeFiles;

    public CodeIndexService(JavaMethodParser parser, CodeFileRepository codeFiles) {
        this.parser = parser;
        this.codeFiles = codeFiles;
    }

    public MapSummary index(Path workspace, List<SourceFile> files) {
        int parsed = 0;
        int unreadable = 0;
        int newMethods = 0;
        for (SourceFile file : files) {
            if (codeFiles.existsById(file.hash())) {
                continue;
            }
            Optional<List<CodeMethod>> methods = read(
                        workspace.resolve(file.path()))
                        .flatMap(parser::parse);

            if (methods.isPresent()){
                parsed++;
            } else {
                log.warn("Skipping {}: it cannot be read as Java", file.path());
                unreadable++;
            }
            // an unreadable file is recorded too, so that it is not tried again every run
            var codeFile = new CodeFile(file.hash());
            methods.orElse(List.of()).forEach(codeFile::addMethod);
            try {
                codeFiles.save(codeFile);
                newMethods += methods.map(List::size).orElse(0);
            } catch (DataIntegrityViolationException e) {
                // fine if another run on the same repository saved this file a moment ago
                if (!codeFiles.existsById(file.hash())) {
                    throw e;
                }
            }
        }
        return new MapSummary(files.size(), parsed, unreadable, newMethods);
    }

    /** The text of a file, or empty if it is not UTF-8 text. */
    private Optional<String> read(Path file) {
        try {
            // PostgreSQL cannot store the zero character
            return Optional.of(Files.readString(file).replace("\0", ""));
        } catch (CharacterCodingException e) {
            return Optional.empty();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
