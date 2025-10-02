import java.io.*;
import java.util.*;

/**
 * LibraryManagementSystem.java
 * Console-based Library Management System with CSV persistence
 * Demonstrates OOP, Exception Handling, Collections, File Handling
 */
public class LibraryManagementSystem {
    public static void main(String[] args) {
        Library library = new Library();
        // Load existing data if available
        try {
            library.loadData();
        } catch (IOException e) {
            System.out.println("⚠️ No previous data found. Starting fresh.");
            SeedData.populate(library); // add initial data
        }
        ConsoleUI ui = new ConsoleUI(library);
        ui.start();
    }
}

/**
 * =========================
 *      ENTITY CLASSES
 * =========================
 */

// Custom Exception: Book not found
class BookNotFoundException extends Exception {
    public BookNotFoundException(String message) {
        super(message);
    }
}

// Custom Exception: Student not found
class StudentNotFoundException extends Exception {
    public StudentNotFoundException(String message) {
        super(message);
    }
}

// Book entity
class Book {
    private static int counter = 1;
    private int id;
    private String title;
    private String author;
    private boolean available;

    public Book(int id, String title, String author, boolean available) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.available = available;
        if (id >= counter) counter = id + 1;
    }

    public Book(String title, String author) {
        this(counter++, title, author, true);
    }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getAuthor() { return author; }
    public boolean isAvailable() { return available; }

    public void borrow() { this.available = false; }
    public void returned() { this.available = true; }

    @Override
    public String toString() {
        return String.format("[%d] %s by %s (%s)",
                id, title, author, available ? "Available" : "Issued");
    }

    // Convert Book -> CSV line
    public String toCSV() {
        return id + "," + title + "," + author + "," + available;
    }

    // Create Book from CSV line
    public static Book fromCSV(String line) {
        String[] parts = line.split(",");
        return new Book(
                Integer.parseInt(parts[0]),
                parts[1],
                parts[2],
                Boolean.parseBoolean(parts[3])
        );
    }
}

// Student entity
class Student {
    private static int counter = 1;
    private int id;
    private String name;
    private List<Integer> borrowedBookIds; // only store book IDs

    public Student(int id, String name, List<Integer> borrowedBookIds) {
        this.id = id;
        this.name = name;
        this.borrowedBookIds = borrowedBookIds;
        if (id >= counter) counter = id + 1;
    }

    public Student(String name) {
        this(counter++, name, new ArrayList<>());
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public List<Integer> getBorrowedBookIds() { return borrowedBookIds; }

    public void borrowBook(Book book) {
        borrowedBookIds.add(book.getId());
        book.borrow();
    }

    public void returnBook(Book book) {
        borrowedBookIds.remove((Integer) book.getId());
        book.returned();
    }

    @Override
    public String toString() {
        return String.format("[%d] %s (Borrowed: %d)", id, name, borrowedBookIds.size());
    }

    // Convert Student -> CSV line
    public String toCSV() {
        StringBuilder sb = new StringBuilder();
        sb.append(id).append(",").append(name).append(",");
        if (!borrowedBookIds.isEmpty()) {
            for (int i = 0; i < borrowedBookIds.size(); i++) {
                sb.append(borrowedBookIds.get(i));
                if (i < borrowedBookIds.size() - 1) sb.append(";");
            }
        }
        return sb.toString();
    }

    // Create Student from CSV line
    public static Student fromCSV(String line) {
        String[] parts = line.split(",", 3);
        int id = Integer.parseInt(parts[0]);
        String name = parts[1];
        List<Integer> borrowed = new ArrayList<>();
        if (parts.length == 3 && !parts[2].isEmpty()) {
            for (String s : parts[2].split(";")) {
                borrowed.add(Integer.parseInt(s));
            }
        }
        return new Student(id, name, borrowed);
    }
}

/**
 * =========================
 *      LIBRARY CLASS
 * =========================
 */

class Library {
    private List<Book> books;
    private List<Student> students;
    private final String BOOKS_FILE = "books.csv";
    private final String STUDENTS_FILE = "students.csv";

    public Library() {
        books = new ArrayList<>();
        students = new ArrayList<>();
    }

    // Add a book
    public void addBook(String title, String author) {
        books.add(new Book(title, author));
    }

    // Add a student
    public void addStudent(String name) {
        students.add(new Student(name));
    }

    // Find book by ID
    public Book findBook(int id) throws BookNotFoundException {
        return books.stream()
                .filter(b -> b.getId() == id)
                .findFirst()
                .orElseThrow(() -> new BookNotFoundException("Book ID " + id + " not found."));
    }

    // Find student by ID
    public Student findStudent(int id) throws StudentNotFoundException {
        return students.stream()
                .filter(s -> s.getId() == id)
                .findFirst()
                .orElseThrow(() -> new StudentNotFoundException("Student ID " + id + " not found."));
    }

    // Borrow book
    public void borrowBook(int studentId, int bookId)
            throws BookNotFoundException, StudentNotFoundException {
        Student student = findStudent(studentId);
        Book book = findBook(bookId);

        if (!book.isAvailable()) {
            System.out.println("❌ Book already issued to someone else.");
            return;
        }
        student.borrowBook(book);
        System.out.println("✅ " + student.getName() + " borrowed: " + book.getTitle());
    }

    // Return book
    public void returnBook(int studentId, int bookId)
            throws BookNotFoundException, StudentNotFoundException {
        Student student = findStudent(studentId);
        Book book = findBook(bookId);

        if (!student.getBorrowedBookIds().contains(book.getId())) {
            System.out.println("❌ This student didn’t borrow the book.");
            return;
        }
        student.returnBook(book);
        System.out.println("✅ " + student.getName() + " returned: " + book.getTitle());
    }

    // Display all books
    public void showBooks() {
        System.out.println("\n===== BOOK LIST =====");
        if (books.isEmpty()) {
            System.out.println("No books in library.");
        } else {
            books.forEach(System.out::println);
        }
    }

    // Display all students
    public void showStudents() {
        System.out.println("\n===== STUDENT LIST =====");
        if (students.isEmpty()) {
            System.out.println("No students registered.");
        } else {
            students.forEach(System.out::println);
        }
    }

    /**
     * CSV FILE HANDLING
     */
    public void saveData() throws IOException {
        try (PrintWriter pw = new PrintWriter(new FileWriter(BOOKS_FILE))) {
            for (Book b : books) {
                pw.println(b.toCSV());
            }
        }
        try (PrintWriter pw = new PrintWriter(new FileWriter(STUDENTS_FILE))) {
            for (Student s : students) {
                pw.println(s.toCSV());
            }
        }
    }

    public void loadData() throws IOException {
        books.clear();
        students.clear();

        // Load books
        try (BufferedReader br = new BufferedReader(new FileReader(BOOKS_FILE))) {
            String line;
            while ((line = br.readLine()) != null) {
                books.add(Book.fromCSV(line));
            }
        }

        // Load students
        try (BufferedReader br = new BufferedReader(new FileReader(STUDENTS_FILE))) {
            String line;
            while ((line = br.readLine()) != null) {
                students.add(Student.fromCSV(line));
            }
        }
    }
}

/**
 * =========================
 *     CONSOLE UI CLASS
 * =========================
 */
class ConsoleUI {
    private Library library;
    private Scanner sc;

    public ConsoleUI(Library library) {
        this.library = library;
        this.sc = new Scanner(System.in);
    }

    public void start() {
        int choice = -1;
        do {
            showMenu();
            try {
                choice = Integer.parseInt(sc.nextLine());
                handleChoice(choice);
            } catch (NumberFormatException e) {
                System.out.println("❌ Invalid input, please enter a number.");
            } catch (Exception e) {
                System.out.println("❌ Error: " + e.getMessage());
            }
        } while (choice != 0);
    }

    private void showMenu() {
        System.out.println("\n===== LIBRARY MENU =====");
        System.out.println("1. Add Book");
        System.out.println("2. Add Student");
        System.out.println("3. Show Books");
        System.out.println("4. Show Students");
        System.out.println("5. Borrow Book");
        System.out.println("6. Return Book");
        System.out.println("0. Save & Exit");
        System.out.print("Enter choice: ");
    }

    private void handleChoice(int choice) throws Exception {
        switch (choice) {
            case 1 -> addBookUI();
            case 2 -> addStudentUI();
            case 3 -> library.showBooks();
            case 4 -> library.showStudents();
            case 5 -> borrowBookUI();
            case 6 -> returnBookUI();
            case 0 -> {
                System.out.println("💾 Saving data...");
                library.saveData();
                System.out.println("✅ Data saved. Goodbye!");
            }
            default -> System.out.println("❌ Invalid choice.");
        }
    }

    private void addBookUI() {
        System.out.print("Enter book title: ");
        String title = sc.nextLine();
        System.out.print("Enter author: ");
        String author = sc.nextLine();
        library.addBook(title, author);
        System.out.println("✅ Book added successfully.");
    }

    private void addStudentUI() {
        System.out.print("Enter student name: ");
        String name = sc.nextLine();
        library.addStudent(name);
        System.out.println("✅ Student added successfully.");
    }

    private void borrowBookUI() throws Exception {
        System.out.print("Enter student ID: ");
        int sid = Integer.parseInt(sc.nextLine());
        System.out.print("Enter book ID: ");
        int bid = Integer.parseInt(sc.nextLine());
        library.borrowBook(sid, bid);
    }

    private void returnBookUI() throws Exception {
        System.out.print("Enter student ID: ");
        int sid = Integer.parseInt(sc.nextLine());
        System.out.print("Enter book ID: ");
        int bid = Integer.parseInt(sc.nextLine());
        library.returnBook(sid, bid);
    }
}

/**
 * =========================
 *     SEED DATA CLASS
 * =========================
 */
class SeedData {
    public static void populate(Library library) {
        library.addBook("The Catcher in the Rye", "J.D. Salinger");
        library.addBook("To Kill a Mockingbird", "Harper Lee");
        library.addBook("1984", "George Orwell");
        library.addBook("The Great Gatsby", "F. Scott Fitzgerald");

        library.addStudent("Alice");
        library.addStudent("Bob");
        library.addStudent("Charlie");
    }
}
