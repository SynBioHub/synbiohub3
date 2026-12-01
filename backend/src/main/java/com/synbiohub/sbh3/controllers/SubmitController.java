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

    @Operation(summary = "Make private collection public", description = "Publishes a private user collection as a new public collection (tabState=new) or merges it into an existing public collection (tabState=existing).")
    @PostMapping(value = "/user/{userId}/{collectionId}/{displayId}/{version}/makePublic",
            produces = "text/plain; charset=UTF-8")
    @PreAuthorize("hasAnyAuthority('USER', 'CURATOR', 'ADMIN')")
    public ResponseEntity<String> makePublic(
            @PathVariable String userId,
            @PathVariable String collectionId,
            @PathVariable String displayId,
            @PathVariable String version,
            @RequestParam Map<String, String> allParams) throws IOException, SBOLValidationException {
        return submitService.makePublic(userId, collectionId, displayId, version, allParams);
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

    @Operation(summary = "Remove object form (Unimplemented)", description = "Currently an empty stub.", deprecated = true)
    @GetMapping(value = "/remove")
    public void removeObject(@RequestParam Map<String, String> allParams) {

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
