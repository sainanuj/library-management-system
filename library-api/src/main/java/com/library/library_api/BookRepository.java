package com.library.library_api;

import org.springframework.stereotype.Repository;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class BookRepository {
    public boolean borrowBook(int userId, int bookId) {
        Connection conn = null;
        String checkAvailabilitySql =
                "SELECT available_copies FROM Books WHERE id = ? FOR UPDATE";
        String insertTransactionSql =
                "INSERT INTO Transactions (book_id, user_id, borrow_date, due_date, status) VALUES (?, ?, ?, ?, 'BORROWED')";

        try {
            conn = DatabaseConnection.getInstance().getConnection();
            conn.setAutoCommit(false);

            try (PreparedStatement checkStmt = conn.prepareStatement(checkAvailabilitySql)) {
                checkStmt.setInt(1, bookId);
                try (ResultSet rs = checkStmt.executeQuery()) {
                    if (rs.next()) {
                        if (rs.getInt("available_copies") <= 0) {
                            conn.rollback();
                            return false;
                        }
                    } else {
                        conn.rollback();
                        return false;
                    }
                }
            }

            try (PreparedStatement insertStmt = conn.prepareStatement(insertTransactionSql)) {
                insertStmt.setInt(1, bookId);
                insertStmt.setInt(2, userId);
                insertStmt.setDate(3, java.sql.Date.valueOf(LocalDate.now()));
                insertStmt.setDate(4, java.sql.Date.valueOf(LocalDate.now().plusDays(14)));
                insertStmt.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            if (conn != null) { try { conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); } }
            e.printStackTrace();
            return false;
        } finally {
            if (conn != null) { try { conn.setAutoCommit(true); } catch (SQLException e) { e.printStackTrace(); } }
        }
    }

    public boolean returnBook(int userId, int bookId) {
        Connection conn = null;
        // Query to find the active 'BORROWED' record for this user and book
        String updateTransactionSql = "UPDATE Transactions SET status = 'RETURNED', return_date = ? " +
                "WHERE user_id = ? AND book_id = ? AND status = 'BORROWED' " +
                "LIMIT 1";

        try {
            conn = DatabaseConnection.getInstance().getConnection();
            conn.setAutoCommit(false); // Enable manual transaction control

            try (PreparedStatement stmt = conn.prepareStatement(updateTransactionSql)) {
                stmt.setDate(1, java.sql.Date.valueOf(LocalDate.now()));
                stmt.setInt(2, userId);
                stmt.setInt(3, bookId);

                int rowsUpdated = stmt.executeUpdate();

                if (rowsUpdated == 0) {
                    // No active borrowing record found matching these details
                    conn.rollback();
                    return false;
                }
            }

            conn.commit(); // Commit the transaction
            return true;
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            }
            e.printStackTrace();
            return false;
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException e) { e.printStackTrace(); }
            }
        }
    }

    public List<Map<String, Object>> getAllBooks() {
        List<Map<String, Object>> books = new ArrayList<>();
        String sql = "SELECT id, isbn, title, available_copies FROM Books";

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Map<String, Object> book = new HashMap<>();
                book.put("id", rs.getInt("id"));
                book.put("isbn", rs.getString("isbn"));
                book.put("title", rs.getString("title"));
                book.put("availableCopies", rs.getInt("available_copies"));
                books.add(book);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return books;
    }
}