package com.synbiohub.sbh3.controllers;

import com.synbiohub.sbh3.services.SubmitService;
import com.synbiohub.sbh3.submit.SubmitPayload;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.sbolstandard.core2.SBOLDocument;
import org.sbolstandard.core2.SBOLValidationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.Map;

@Tag(name = "Submissions", description = "Endpoints for creating and submitting registry objects")
@RestController
@RequiredArgsConstructor
@Slf4j
public class SubmitController {
    private final SubmitService submitService;

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<String> handleSubmissionError(ResponseStatusException exception) {
        String reason = exception.getReason();
        if (reason == null || reason.isBlank()) {
            reason = "Submission request failed.";
        }
        log.warn("Submission request rejected ({}): {}", exception.getStatusCode().value(), reason);
        return ResponseEntity.status(exception.getStatusCode())
                .contentType(MediaType.TEXT_PLAIN)
                .body(reason);
    }

    /**
     * Create a new collection or submit file contents into an existing collection.
     * <p>
     * String form fields are bound via {@code allParams} (e.g. id, version, name, description,
     * citations, overwrite_merge, rootCollections, plugin). The uploaded design file is bound
     * separately because multipart files are not included in a {@code Map<String, String>}.
     */
    @PostMapping(value = "/submit",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = "text/plain; charset=UTF-8")
    @PreAuthorize("hasAnyAuthority('USER', 'CURATOR', 'ADMIN')")
    public ResponseEntity<String> submit(
            @ModelAttribute SubmitPayload allParams,
            @RequestPart(value = "file", required = false) MultipartFile file) throws IOException, SBOLValidationException {
        return submitService.submit(allParams, file);
    }

    @Operation(summary = "Make object public (Unimplemented)", description = "Currently an empty stub.", deprecated = true)
    @PreAuthorize("hasAuthority('CURATOR')")
    @PostMapping(value = "/makePublic")
    public ResponseEntity<String> makePublic(@RequestParam Map<String, String> allParams) {
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @GetMapping(value = "/user/{userId}/{collectionId}/{displayId}/{version}/removeCollection",
            produces = "text/plain;charset=UTF-8")
    @PreAuthorize("hasAnyAuthority('USER', 'CURATOR', 'ADMIN')")
    public ResponseEntity<String> removeUserCollection(
            @PathVariable String userId,
            @PathVariable String collectionId,
            @PathVariable String displayId,
            @PathVariable String version) throws IOException {
        return submitService.removeCollection(false, userId, collectionId, displayId, version);
    }

    @GetMapping(value = "/public/{collectionId}/{displayId}/{version}/removeCollection",
            produces = "text/plain;charset=UTF-8")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<String> removePublicCollection(
            @PathVariable String collectionId,
            @PathVariable String displayId,
            @PathVariable String version) throws IOException {
        return submitService.removeCollection(true, null, collectionId, displayId, version);
    }

    @Operation(summary = "Remove private object", description = "Deletes a private object and all references to it.")
    @GetMapping(value = "/user/{userId}/{collectionId}/{displayId}/{version}/remove",
            produces = "text/plain;charset=UTF-8")
    @PreAuthorize("hasAnyAuthority('USER', 'CURATOR', 'ADMIN')")
    public ResponseEntity<String> removeUserObject(
            @PathVariable String userId,
            @PathVariable String collectionId,
            @PathVariable String displayId,
            @PathVariable String version) throws IOException {
        return submitService.removeObject(false, userId, collectionId, displayId, version);
    }

    @Operation(summary = "Remove public object", description = "Deletes a public object and all references to it (admin only; requires removePublicEnabled).")
    @GetMapping(value = "/public/{collectionId}/{displayId}/{version}/remove",
            produces = "text/plain;charset=UTF-8")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<String> removePublicObject(
            @PathVariable String collectionId,
            @PathVariable String displayId,
            @PathVariable String version) throws IOException {
        return submitService.removeObject(true, null, collectionId, displayId, version);
    }

    @Operation(summary = "Remove object (flat)", description = "Removes the object specified by uri and all references to it.")
    @GetMapping(value = "/remove", produces = "text/plain;charset=UTF-8")
    @PreAuthorize("hasAnyAuthority('USER', 'CURATOR', 'ADMIN')")
    public ResponseEntity<String> removeObject(@RequestParam Map<String, String> allParams) throws IOException {
        return submitService.removeObject(allParams.get("uri"));
    }

    @Operation(summary = "Replace object (Unimplemented)", description = "Currently an empty stub.", deprecated = true)
    @GetMapping(value = "/replace")
    public void replaceObject(@RequestParam Map<String, String> allParams) {
        // should just call remove object then add object
    }

    @Operation(summary = "Update icon (Unimplemented)", description = "Currently an empty stub.", deprecated = true)
    @PostMapping(value = "/icon")
    public ResponseEntity<String> updateIcon(@RequestParam Map<String, String> allParams) {
        return new ResponseEntity<>(HttpStatus.OK);
    }
}
