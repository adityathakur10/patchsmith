package com.patchsmith.service;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.patchsmith.dto.CodeMethod;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Finds the methods in Java source code. */
@Component
public class JavaMethodParser {

    /** Every method and constructor in the source, or empty if it is not valid Java. */
    public Optional<List<CodeMethod>> parse(String source) {
        var configuration = new ParserConfiguration()
                .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_21);
        // a new parser each time, because one parser cannot be shared between threads
        ParseResult<CompilationUnit> result = new JavaParser(configuration).parse(source);
        if (!result.isSuccessful()) {
            return Optional.empty();
        }
        List<String> lines = source.lines().toList();
        return Optional.of(result.getResult().orElseThrow()
                .findAll(CallableDeclaration.class).stream()
                .map(method -> toCodeMethod(method, lines))
                .toList());
    }

    private CodeMethod toCodeMethod(CallableDeclaration<?> method, List<String> lines) {
        int start = method.getBegin().orElseThrow().line;
        int end = method.getEnd().orElseThrow().line;
        // the comment above a method often says what it is for, so it is searched too
        int textStart = method.getComment()
                .flatMap(comment -> comment.getBegin())
                .map(position -> Math.min(position.line, start))
                .orElse(start);
        String className = method.findAncestor(TypeDeclaration.class)
                .map(type -> type.getNameAsString())
                .orElse("");
        String text = String.join("\n", lines.subList(textStart - 1, end));
        return new CodeMethod(className, method.getNameAsString(), start, end, text);
    }
}
