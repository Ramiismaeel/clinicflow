package com.clinicflow.tenant.probe;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.clinicflow.common.error.NotFoundException;

import lombok.RequiredArgsConstructor;

/**
 * Test-only endpoints shaped like the real ones that follow: an owner API that uses the token's
 * tenant, and a public API that uses the slug's tenant. The controller never passes a tenant id
 * anywhere; isolation must come from the filter alone.
 */
@RestController
@RequiredArgsConstructor
class TestNoteController {

    static final String NOT_FOUND = "Note not found";

    /** No tenant id here on purpose: a client-sent {@code tenantId} is an unknown, ignored property. */
    record CreateNote(String text) {
    }

    record NoteResponse(UUID id, UUID tenantId, String text) {
        static NoteResponse of(TestNote note) {
            return new NoteResponse(note.getId(), note.getTenantId(), note.getText());
        }
    }

    private final TestNoteRepository repository;

    @PostMapping("/api/test-notes")
    @ResponseStatus(HttpStatus.CREATED)
    NoteResponse create(@RequestBody CreateNote body) {
        return NoteResponse.of(repository.save(new TestNote(body.text())));
    }

    @GetMapping("/api/test-notes")
    List<NoteResponse> list() {
        return repository.findAll().stream().map(NoteResponse::of).toList();
    }

    /** Plain {@code findById}: relies on the filter's {@code applyToLoadByKey}. */
    @GetMapping("/api/test-notes/{id}")
    NoteResponse get(@PathVariable UUID id) {
        return repository.findById(id).map(NoteResponse::of).orElseThrow(() -> new NotFoundException(NOT_FOUND));
    }

    @GetMapping("/api/public/{slug}/test-notes")
    List<NoteResponse> publicList(@PathVariable String slug) {
        return list();
    }
}
