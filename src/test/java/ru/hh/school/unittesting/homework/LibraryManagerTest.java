package ru.hh.school.unittesting.homework;


import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class LibraryManagerTest {

  @Mock
  private NotificationService notificationService;
  @Mock
  private UserService userService;

  private LibraryManager libraryManager;

  @BeforeEach
  void setUp() {
    libraryManager = new LibraryManager(notificationService, userService);
    libraryManager.addBook("book1", 0);
    libraryManager.addBook("book2", 2);
    /*
    Вот тут я не совсем уверен, что вообще стоит использовать BeforeEach,
    так как изменить bookInventory мы можем только через метод, который в этом
    же файле и тестируем. Но с другой стороны не красиво в каждом тесте писать
    один и тот же addBook
     */
  }

  @Test
  void testGetAvailableCopies() {
    assertEquals(2, libraryManager.getAvailableCopies("book2"));
  }

  @Test
  void testAddBook() {
    libraryManager.addBook("book1", 2);
    assertEquals(libraryManager.getAvailableCopies("book1"), 2);
  }

  @Test
  void borrowBookMustReturnFalseIfNoCopiesAvailable() {
    when(userService.isUserActive("user1")).thenReturn(true);
    assertFalse(libraryManager.borrowBook("book1", "user1"));
  }

  @Test
  void borrowBookMustReturnFalseAndNotifyUserIfUserIsNotActive() {
    when(userService.isUserActive("user1")).thenReturn(false);
    assertFalse(libraryManager.borrowBook("book1", "user1"));
    verify(notificationService, times(1)).notifyUser("user1", "Your account is not active.");
  }

  @Test
  void borrowBookMustReturnTrueIfCopiesAvailableAndUserIsActive() {
    when(userService.isUserActive("user1")).thenReturn(true);
    assertTrue(libraryManager.borrowBook("book2", "user1"));
    verify(notificationService, times(1)).notifyUser("user1", "You have borrowed the book: book2");
  }

  @ParameterizedTest
  @CsvSource({
      "book1, user1",
      "book2, user2"
  })
  void returnBookMustReturnFalseIfBookIsNotBorrowedOrBorrowedNotByThisUser(String bookId, String userId) {
    when(userService.isUserActive("user1")).thenReturn(true);
    libraryManager.borrowBook("book2", "user1");
    assertFalse(libraryManager.returnBook(bookId, userId));
  }

  @Test
  void returnBookMustReturnTrueIfBookIsBorrowedByThisUser() {
    when(userService.isUserActive("user1")).thenReturn(true);
    libraryManager.borrowBook("book2", "user1");
    assertTrue(libraryManager.returnBook("book2", "user1"));
  }

  @Test
  void calculateDynamicLateFeeShouldThrowExceptionIfOverdueDaysAreNegative() {
    var exception = assertThrows(
        IllegalArgumentException.class,
        () -> libraryManager.calculateDynamicLateFee(-1, false, false)
    );
    assertEquals("Overdue days cannot be negative.", exception.getMessage());
  }

  @ParameterizedTest
  @CsvSource({
      "2, false, false, 1",
      "2, true, false, 1.5",
      "2, false, true, 0.8",
      "2, true, true, 1.2"
  })
  void testCalculateDynamicLateFee(int overdueDays,
                                   boolean isBestseller,
                                   boolean isPremiumMember,
                                   double expectedFee) {
    double fee = libraryManager.calculateDynamicLateFee(overdueDays, isBestseller, isPremiumMember);
    assertEquals(expectedFee, fee);
  }
}

