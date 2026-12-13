package edu.kvgce.campus360.backend.library.controller;

import edu.kvgce.campus360.backend.library.service.LibraryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/library")
public class LibraryController {

    private final LibraryService service;

    public LibraryController(LibraryService service) {
        this.service = service;
    }

    public record CreateBookRequest(@NotNull Long collegeId, String isbn, @NotBlank String title, @NotBlank String author, String publisher, boolean digital, String digitalUrl) {}
    public record CreateCopyRequest(@NotNull Long bookId, @NotBlank String accessionNumber) {}
    public record IssueBookRequest(@NotNull Long bookCopyId, @NotNull Long borrowerUserId, @NotNull LocalDate dueDate) {}
    public record ReturnBookRequest(LocalDate returnDate, String conditionNotes) {}

    @PostMapping("/books")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('LIBRARY_MANAGE')")
    public Map<String, Long> addBook(@Valid @RequestBody CreateBookRequest req) {
        return Map.of("id", service.addBook(req.collegeId(), req.isbn(), req.title(), req.author(), req.publisher(), req.digital(), req.digitalUrl()));
    }

    @GetMapping("/books")
    @PreAuthorize("isAuthenticated()")
    public List<Map<String, Object>> listBooks(@RequestParam Long collegeId, @RequestParam(required = false) String query) {
        return service.listBooks(collegeId, query);
    }

    @PostMapping("/copies")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('LIBRARY_MANAGE')")
    public Map<String, Long> addCopy(@Valid @RequestBody CreateCopyRequest req) {
        return Map.of("id", service.addCopy(req.bookId(), req.accessionNumber()));
    }

    @PostMapping("/issues")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.has('LIBRARY_MANAGE')")
    public Map<String, Long> issueBook(@Valid @RequestBody IssueBookRequest req) {
        return Map.of("id", service.issueBook(req.bookCopyId(), req.borrowerUserId(), req.dueDate()));
    }

    @PostMapping("/issues/{issueId}/return")
    @PreAuthorize("@perm.has('LIBRARY_MANAGE')")
    public Map<String, Object> returnBook(@PathVariable Long issueId, @RequestBody(required = false) ReturnBookRequest req) {
        return service.returnBook(issueId, req != null ? req.returnDate() : null, req != null ? req.conditionNotes() : null);
    }

    @GetMapping("/my-issues")
    @PreAuthorize("isAuthenticated()")
    public List<Map<String, Object>> myIssues() {
        return service.myIssues();
    }
}
