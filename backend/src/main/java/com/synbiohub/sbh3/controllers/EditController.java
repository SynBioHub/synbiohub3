package com.synbiohub.sbh3.controllers;

import com.synbiohub.sbh3.services.EditService;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Map;

@Tag(name = "Edit", description = "Endpoints for editing registry objects (Most are currently unimplemented stubs)")
@RestController
@RequiredArgsConstructor
public class EditController {

    private static final String USER_AUTH = "hasAnyAuthority('USER', 'CURATOR', 'ADMIN')";

    private final EditService editService;
    /**
     * Returns the metadata for the object from the specified search query.
     * @param allParams Key/value pairs of all parameters
     * @return Metadata for the object from the specified search query in JSON format
     */
    @Operation(summary = "Update mutable description", description = "Updates the description of an object via SPARQL query. Requires JWT in X-authorization header.")
    @ApiResponse(responseCode = "200", description = "Description updated successfully")
    @ApiResponse(responseCode = "401", description = "Unauthorized or not the object owner")
    @PreAuthorize("hasAnyAuthority('USER', 'CURATOR', 'ADMIN')")
    @PostMapping(value = "/updateMutableDescription")
    @ResponseBody
    public ResponseEntity<String> updateMutableDescription(
            @Parameter(description = "Key/value pairs including uri and value") @RequestParam Map<String, String> allParams)
            throws IOException {
        return editService.updateMutableDescription(allParams);
    }

    @Operation(summary = "Update mutable notes", description = "Updates the notes of an object via SPARQL query. Requires JWT in X-authorization header.")
    @ApiResponse(responseCode = "200", description = "Notes updated successfully")
    @ApiResponse(responseCode = "401", description = "Unauthorized or not the object owner")
    @PreAuthorize("hasAnyAuthority('USER', 'CURATOR', 'ADMIN')")
    @PostMapping(value = "/updateMutableNotes")
    @ResponseBody
    public ResponseEntity<String> updateMutableNotes(
            @Parameter(description = "Key/value pairs including uri and value") @RequestParam Map<String, String> allParams)
            throws IOException {
        return editService.updateMutableNotes(allParams);
    }

    @Operation(summary = "Update mutable source", description = "Updates the source/provenance of an object via SPARQL query. Requires JWT in X-authorization header.")
    @ApiResponse(responseCode = "200", description = "Source updated successfully")
    @ApiResponse(responseCode = "401", description = "Unauthorized or not the object owner")
    @PreAuthorize("hasAnyAuthority('USER', 'CURATOR', 'ADMIN')")
    @PostMapping(value = "/updateMutableSource")
    @ResponseBody
    public ResponseEntity<String> updateMutableSource(
            @Parameter(description = "Key/value pairs including uri and value") @RequestParam Map<String, String> allParams)
            throws IOException {
        return editService.updateMutableSource(allParams);
    }

    @Operation(summary = "Update citations", description = "Replaces PubMed citation IDs on an object. Value is comma-separated PMIDs, or empty to clear. Requires JWT in X-authorization header.")
    @ApiResponse(responseCode = "200", description = "Citations updated successfully")
    @ApiResponse(responseCode = "400", description = "Invalid citation format")
    @ApiResponse(responseCode = "401", description = "Unauthorized or not the object owner")
    @PreAuthorize("hasAnyAuthority('USER', 'CURATOR', 'ADMIN')")
    @PostMapping(value = "/updateCitations")
    @ResponseBody
    public ResponseEntity<String> updateCitations(
            @Parameter(description = "Key/value pairs including uri and value") @RequestParam Map<String, String> allParams)
            throws IOException {
        return editService.updateCitations(allParams);
    }

    @Operation(summary = "Edit object field", description = "Updates a single RDF predicate on a private object. Body: object, previous (edit), pred (annotation).")
    @ApiResponse(responseCode = "200", description = "Field updated; plain-text display value returned")
    @ApiResponse(responseCode = "401", description = "Unauthorized or not the object owner")
    @PreAuthorize(USER_AUTH)
    @PostMapping(value = "/user/{userId}/{collectionId}/{displayId}/{version}/edit/{field}", produces = "text/plain;charset=UTF-8")
    public ResponseEntity<String> editUserField(
            @PathVariable String userId,
            @PathVariable String collectionId,
            @PathVariable String displayId,
            @PathVariable String version,
            @PathVariable String field,
            @RequestBody Map<String, String> body) throws IOException {
        return editService.editField(false, userId, collectionId, displayId, version, field, body);
    }

    @Operation(summary = "Add object field value", description = "Adds a multi-valued RDF predicate on a private object.")
    @PreAuthorize(USER_AUTH)
    @PostMapping(value = "/user/{userId}/{collectionId}/{displayId}/{version}/add/{field}", produces = "text/plain;charset=UTF-8")
    public ResponseEntity<String> addUserField(
            @PathVariable String userId,
            @PathVariable String collectionId,
            @PathVariable String displayId,
            @PathVariable String version,
            @PathVariable String field,
            @RequestBody Map<String, String> body) throws IOException {
        return editService.addField(false, userId, collectionId, displayId, version, field, body);
    }

    @Operation(summary = "Remove object field value", description = "Removes one RDF predicate value from a private object.")
    @PreAuthorize(USER_AUTH)
    @PostMapping(value = "/user/{userId}/{collectionId}/{displayId}/{version}/remove/{field}", produces = "text/plain;charset=UTF-8")
    public ResponseEntity<String> removeUserField(
            @PathVariable String userId,
            @PathVariable String collectionId,
            @PathVariable String displayId,
            @PathVariable String version,
            @PathVariable String field,
            @RequestBody Map<String, String> body) throws IOException {
        return editService.removeField(false, userId, collectionId, displayId, version, field, body);
    }

    @Operation(summary = "Edit public object field", description = "Admin-only edit on a public object.")
    @PreAuthorize("hasAuthority('ADMIN')")
    @PostMapping(value = "/public/{collectionId}/{displayId}/{version}/edit/{field}", produces = "text/plain;charset=UTF-8")
    public ResponseEntity<String> editPublicField(
            @PathVariable String collectionId,
            @PathVariable String displayId,
            @PathVariable String version,
            @PathVariable String field,
            @RequestBody Map<String, String> body) throws IOException {
        return editService.editField(true, null, collectionId, displayId, version, field, body);
    }

    @Operation(summary = "Add public object field value", description = "Admin-only add on a public object.")
    @PreAuthorize("hasAuthority('ADMIN')")
    @PostMapping(value = "/public/{collectionId}/{displayId}/{version}/add/{field}", produces = "text/plain;charset=UTF-8")
    public ResponseEntity<String> addPublicField(
            @PathVariable String collectionId,
            @PathVariable String displayId,
            @PathVariable String version,
            @PathVariable String field,
            @RequestBody Map<String, String> body) throws IOException {
        return editService.addField(true, null, collectionId, displayId, version, field, body);
    }

    @Operation(summary = "Remove public object field value", description = "Admin-only remove on a public object.")
    @PreAuthorize("hasAuthority('ADMIN')")
    @PostMapping(value = "/public/{collectionId}/{displayId}/{version}/remove/{field}", produces = "text/plain;charset=UTF-8")
    public ResponseEntity<String> removePublicField(
            @PathVariable String collectionId,
            @PathVariable String displayId,
            @PathVariable String version,
            @PathVariable String field,
            @RequestBody Map<String, String> body) throws IOException {
        return editService.removeField(true, null, collectionId, displayId, version, field, body);
    }

    @Operation(summary = "Add object to collection", description = "Adds a private object as a member of a collection owned by the authenticated user.")
    @ApiResponse(responseCode = "200", description = "Member added to collection successfully")
    @ApiResponse(responseCode = "400", description = "Missing/invalid URI or self-membership")
    @ApiResponse(responseCode = "403", description = "Not authorized to add to the target collection")
    @PreAuthorize(USER_AUTH)
    @PostMapping(value = "/user/{userId}/{collectionId}/{displayId}/{version}/addToCollection", produces = "text/plain;charset=UTF-8")
    public ResponseEntity<String> addUserObjectToCollection(
            @PathVariable String userId,
            @PathVariable String collectionId,
            @PathVariable String displayId,
            @PathVariable String version,
            @RequestParam(value = "collections", required = false) String collections) throws IOException {
        return editService.addToCollection(false, userId, collectionId, displayId, version, collections);
    }

    @Operation(summary = "Add public object to collection", description = "Adds a public object as a member of a collection owned by the authenticated user.")
    @ApiResponse(responseCode = "200", description = "Member added to collection successfully")
    @ApiResponse(responseCode = "400", description = "Missing/invalid URI or self-membership")
    @ApiResponse(responseCode = "403", description = "Not authorized to add to the target collection")
    @PreAuthorize(USER_AUTH)
    @PostMapping(value = "/public/{collectionId}/{displayId}/{version}/addToCollection", produces = "text/plain;charset=UTF-8")
    public ResponseEntity<String> addPublicObjectToCollection(
            @PathVariable String collectionId,
            @PathVariable String displayId,
            @PathVariable String version,
            @RequestParam(value = "collections", required = false) String collections) throws IOException {
        return editService.addToCollection(true, null, collectionId, displayId, version, collections);
    }

    @Operation(summary = "Add to collection (flat)", description = "Adds the member specified by uri to the collection specified by collections.")
    @ApiResponse(responseCode = "200", description = "Member added to collection successfully")
    @ApiResponse(responseCode = "400", description = "Missing/invalid URI or self-membership")
    @ApiResponse(responseCode = "403", description = "Not authorized to add to the target collection")
    @PreAuthorize(USER_AUTH)
    @PostMapping(value = "/addToCollection", produces = "text/plain;charset=UTF-8")
    public ResponseEntity<String> addToCollection(
            @Parameter(description = "Key/value pairs including uri and collections") @RequestParam Map<String, String> allParams)
            throws IOException {
        return editService.addToCollection(allParams.get("uri"), allParams.get("collections"));
    }

    @Operation(summary = "Remove member from private collection", description = "Removes a single sbol:member link from a private collection owned by the authenticated user.")
    @ApiResponse(responseCode = "200", description = "Membership removed successfully")
    @ApiResponse(responseCode = "400", description = "Missing or invalid member URI")
    @ApiResponse(responseCode = "403", description = "Not authorized to modify this collection")
    @PreAuthorize(USER_AUTH)
    @PostMapping(value = "/user/{userId}/{collectionId}/{displayId}/{version}/removeMembership",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = "text/plain;charset=UTF-8")
    public ResponseEntity<String> removeUserMembershipJson(
            @PathVariable String userId,
            @PathVariable String collectionId,
            @PathVariable String displayId,
            @PathVariable String version,
            @RequestParam Map<String, String> allParams,
            @RequestBody(required = false) Map<String, String> body) throws IOException {
        return editService.removeMembership(false, userId, collectionId, displayId, version,
                paramOrBody(allParams, body, "member"));
    }

    @PreAuthorize(USER_AUTH)
    @PostMapping(value = "/user/{userId}/{collectionId}/{displayId}/{version}/removeMembership",
            consumes = "!" + MediaType.APPLICATION_JSON_VALUE,
            produces = "text/plain;charset=UTF-8")
    public ResponseEntity<String> removeUserMembership(
            @PathVariable String userId,
            @PathVariable String collectionId,
            @PathVariable String displayId,
            @PathVariable String version,
            @RequestParam Map<String, String> allParams) throws IOException {
        return editService.removeMembership(false, userId, collectionId, displayId, version,
                allParams.get("member"));
    }

    @Operation(summary = "Remove member from public collection", description = "Removes a single sbol:member link from a public collection (requires removePublicEnabled and ownership).")
    @ApiResponse(responseCode = "200", description = "Membership removed successfully")
    @ApiResponse(responseCode = "400", description = "Missing or invalid member URI")
    @ApiResponse(responseCode = "403", description = "Forbidden")
    @PreAuthorize(USER_AUTH)
    @PostMapping(value = "/public/{collectionId}/{displayId}/{version}/removeMembership",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = "text/plain;charset=UTF-8")
    public ResponseEntity<String> removePublicMembershipJson(
            @PathVariable String collectionId,
            @PathVariable String displayId,
            @PathVariable String version,
            @RequestParam Map<String, String> allParams,
            @RequestBody(required = false) Map<String, String> body) throws IOException {
        return editService.removeMembership(true, null, collectionId, displayId, version,
                paramOrBody(allParams, body, "member"));
    }

    @PreAuthorize(USER_AUTH)
    @PostMapping(value = "/public/{collectionId}/{displayId}/{version}/removeMembership",
            consumes = "!" + MediaType.APPLICATION_JSON_VALUE,
            produces = "text/plain;charset=UTF-8")
    public ResponseEntity<String> removePublicMembership(
            @PathVariable String collectionId,
            @PathVariable String displayId,
            @PathVariable String version,
            @RequestParam Map<String, String> allParams) throws IOException {
        return editService.removeMembership(true, null, collectionId, displayId, version,
                allParams.get("member"));
    }

    @Operation(summary = "Remove membership (flat)", description = "Removes a member specified by member from the collection specified by uri.")
    @ApiResponse(responseCode = "200", description = "Membership removed successfully")
    @ApiResponse(responseCode = "400", description = "Missing or invalid URI")
    @ApiResponse(responseCode = "403", description = "Forbidden")
    @PreAuthorize(USER_AUTH)
    @PostMapping(value = "/removeMembership",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = "text/plain;charset=UTF-8")
    public ResponseEntity<String> removeMembershipJson(
            @RequestParam Map<String, String> allParams,
            @RequestBody(required = false) Map<String, String> body) throws IOException {
        return editService.removeMembership(
                paramOrBody(allParams, body, "uri"),
                paramOrBody(allParams, body, "member"));
    }

    @PreAuthorize(USER_AUTH)
    @PostMapping(value = "/removeMembership",
            consumes = "!" + MediaType.APPLICATION_JSON_VALUE,
            produces = "text/plain;charset=UTF-8")
    public ResponseEntity<String> removeMembership(
            @RequestParam Map<String, String> allParams) throws IOException {
        return editService.removeMembership(allParams.get("uri"), allParams.get("member"));
    }

    private static String paramOrBody(Map<String, String> params, Map<String, String> body, String key) {
        if (params != null && params.get(key) != null && !params.get(key).isBlank()) {
            return params.get(key);
        }
        if (body != null && body.get(key) != null && !body.get(key).isBlank()) {
            return body.get(key);
        }
        return null;
    }
}

