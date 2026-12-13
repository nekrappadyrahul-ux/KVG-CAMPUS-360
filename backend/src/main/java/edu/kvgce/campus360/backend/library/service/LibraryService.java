package edu.kvgce.campus360.backend.library.service;

import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.institution.entity.College;
import edu.kvgce.campus360.backend.institution.repository.CollegeRepository;
import edu.kvgce.campus360.backend.library.entity.Book;
import edu.kvgce.campus360.backend.library.entity.BookCopy;
import edu.kvgce.campus360.backend.library.entity.BookCopy.CopyStatus;
import edu.kvgce.campus360.backend.library.entity.BookIssue;
import edu.kvgce.campus360.backend.library.entity.BookIssue.IssueStatus;
import edu.kvgce.campus360.backend.library.entity.BookReturn;
import edu.kvgce.campus360.backend.library.entity.LibraryFine;
import edu.kvgce.campus360.backend.library.repository.BookCopyRepository;
import edu.kvgce.campus360.backend.library.repository.BookIssueRepository;
import edu.kvgce.campus360.backend.library.repository.BookRepository;
import edu.kvgce.campus360.backend.library.repository.BookReturnRepository;
import edu.kvgce.campus360.backend.library.repository.LibraryFineRepository;
import edu.kvgce.campus360.backend.security.entity.User;
import edu.kvgce.campus360.backend.security.repository.UserRepository;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LibraryService {

    private static final BigDecimal DAILY_FINE = new BigDecimal("5.00");

    private final BookRepository bookRepository;
    private final BookCopyRepository copyRepository;
    private final BookIssueRepository issueRepository;
    private final BookReturnRepository returnRepository;
    private final LibraryFineRepository fineRepository;
    private final CollegeRepository collegeRepository;
    private final UserRepository userRepository;
    private final ScopeSecurityService scopeSecurityService;

    public LibraryService(
            BookRepository bookRepository, BookCopyRepository copyRepository,
            BookIssueRepository issueRepository, BookReturnRepository returnRepository,
            LibraryFineRepository fineRepository, CollegeRepository collegeRepository,
            UserRepository userRepository, ScopeSecurityService scopeSecurityService) {
        this.bookRepository = bookRepository;
        this.copyRepository = copyRepository;
        this.issueRepository = issueRepository;
        this.returnRepository = returnRepository;
        this.fineRepository = fineRepository;
        this.collegeRepository = collegeRepository;
        this.userRepository = userRepository;
        this.scopeSecurityService = scopeSecurityService;
    }

    @Transactional
    public Long addBook(Long collegeId, String isbn, String title, String author, String publisher, boolean digital, String digitalUrl) {
        College c = collegeRepository.findById(collegeId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COLLEGE_NOT_FOUND", "College not found"));
        Book b = new Book();
        b.setCollege(c);
        b.setIsbn(isbn);
        b.setTitle(title.trim());
        b.setAuthor(author.trim());
        b.setPublisher(publisher);
        b.setDigital(digital);
        b.setDigitalResourceUrl(digitalUrl);
        return bookRepository.save(b).getId();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listBooks(Long collegeId, String query) {
        List<Book> books = (query != null && !query.isBlank())
                ? bookRepository.findByCollegeIdAndTitleContainingIgnoreCase(collegeId, query.trim())
                : bookRepository.findByCollegeId(collegeId);
        return books.stream()
                .map(b -> Map.<String, Object>of("id", b.getId(), "title", b.getTitle(),
                        "author", b.getAuthor(), "isbn", b.getIsbn() != null ? b.getIsbn() : ""))
                .toList();
    }

    @Transactional
    public Long addCopy(Long bookId, String accessionNumber) {
        Book b = bookRepository.findById(bookId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BOOK_NOT_FOUND", "Book not found"));
        BookCopy copy = new BookCopy();
        copy.setBook(b);
        copy.setAccessionNumber(accessionNumber.trim());
        copy.setStatus(CopyStatus.AVAILABLE);
        return copyRepository.save(copy).getId();
    }

    @Transactional
    public Long issueBook(Long bookCopyId, Long borrowerUserId, LocalDate dueDate) {
        BookCopy copy = copyRepository.findById(bookCopyId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COPY_NOT_FOUND", "Book copy not found"));
        if (copy.getStatus() != CopyStatus.AVAILABLE) {
            throw new ApiException(HttpStatus.CONFLICT, "COPY_NOT_AVAILABLE", "Book copy is " + copy.getStatus());
        }
        User borrower = userRepository.findById(borrowerUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Borrower user not found"));
        copy.setStatus(CopyStatus.ISSUED);
        copyRepository.save(copy);

        BookIssue issue = new BookIssue();
        issue.setBookCopy(copy);
        issue.setBorrower(borrower);
        issue.setIssueDate(LocalDate.now());
        issue.setDueDate(dueDate);
        issue.setStatus(IssueStatus.ISSUED);
        issue.setIssuedBy(scopeSecurityService.requireCurrentUser().getUserId());
        return issueRepository.save(issue).getId();
    }

    @Transactional
    public Map<String, Object> returnBook(Long issueId, LocalDate returnDate, String notes) {
        BookIssue issue = issueRepository.findById(issueId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ISSUE_NOT_FOUND", "Book issue not found"));
        if (issue.getStatus() == IssueStatus.RETURNED) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_RETURNED", "Book has already been returned.");
        }
        LocalDate effectiveReturn = returnDate != null ? returnDate : LocalDate.now();
        BookReturn br = new BookReturn();
        br.setBookIssue(issue);
        br.setReturnDate(effectiveReturn);
        br.setReceivedBy(scopeSecurityService.requireCurrentUser().getUserId());
        br.setConditionNotes(notes);
        returnRepository.save(br);

        issue.setStatus(IssueStatus.RETURNED);
        issueRepository.save(issue);

        BookCopy copy = issue.getBookCopy();
        copy.setStatus(CopyStatus.AVAILABLE);
        copyRepository.save(copy);

        BigDecimal fineAmount = BigDecimal.ZERO;
        if (effectiveReturn.isAfter(issue.getDueDate())) {
            long days = ChronoUnit.DAYS.between(issue.getDueDate(), effectiveReturn);
            fineAmount = DAILY_FINE.multiply(BigDecimal.valueOf(days));
            LibraryFine fine = new LibraryFine();
            fine.setBookIssue(issue);
            fine.setUser(issue.getBorrower());
            fine.setAmount(fineAmount);
            fineRepository.save(fine);
        }
        return Map.of("issueId", issue.getId(), "status", "RETURNED", "fineAmount", fineAmount);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> myIssues() {
        Long userId = scopeSecurityService.requireCurrentUser().getUserId();
        return issueRepository.findByBorrowerIdOrderByIssueDateDesc(userId).stream()
                .map(i -> Map.<String, Object>of(
                        "issueId", i.getId(), "accessionNumber", i.getBookCopy().getAccessionNumber(),
                        "title", i.getBookCopy().getBook().getTitle(),
                        "issueDate", i.getIssueDate(), "dueDate", i.getDueDate(), "status", i.getStatus().name()))
                .toList();
    }
}
