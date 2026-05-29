package com.library.library_api;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.List;

@RestController
@RequestMapping("/api/books") // 1. Defines the base path: http://localhost:8080/api/books
@CrossOrigin(origins = "http://localhost:5174") // 2. Grants browser permissions
public class BookController {

    private final BookRepository bookRepository;

    public BookController(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    // 3. This must be an EMPTY mapping so it catches the base path directly!
    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getAllBooks() {
        return ResponseEntity.ok(bookRepository.getAllBooks());
    }

    @PostMapping("/borrow")
    public ResponseEntity<?> borrowBook(@RequestBody Map<String, Integer> payload) {
        Integer userId = payload.get("userId");
        Integer bookId = payload.get("bookId");

        if (userId == null || bookId == null) {
            return ResponseEntity.badRequest().body(Map.of("message",
                    "Missing parameters."));
        }

        boolean success = bookRepository.borrowBook(userId, bookId);
        if (success) {
            return ResponseEntity.ok(Map.of("message",
                    "Book successfully borrowed via transaction!"));
        } else {
            return ResponseEntity.status(400).body(Map.of("message",
                    "Checkout denied: Book unavailable or out of stock."));
        }
    }

    @PostMapping("/return")
    public ResponseEntity<?> returnBook(@RequestBody Map<String, Integer> payload) {
        Integer userId = payload.get("userId");
        Integer bookId = payload.get("bookId");

        if (userId == null || bookId == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "Missing parameters."));
        }

        boolean success = bookRepository.returnBook(userId, bookId);
        if (success) {
            return ResponseEntity.ok(Map.of("message", "Book successfully returned and inventory updated!"));
        } else {
            return ResponseEntity.status(400).body(Map.of("message", "Return denied: No active rental record found."));
        }
    }
}