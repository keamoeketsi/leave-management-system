package org.example.service;

import org.example.model.LeaveRequest;
import org.example.model.Role;
import org.example.model.User;
import org.example.repository.LeaveRequestRepository;
import org.example.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit Tests for LeaveService
 * Tests core business logic including leave balance calculation,
 * leave request creation, and status management.
 */
public class LeaveServiceTest {

    @Mock
    private LeaveRequestRepository leaveRequestRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private LeaveService leaveService;

    private User testUser;
    private LeaveRequest testLeaveRequest;

    @BeforeEach
    public void setUp() {
        MockitoAnnotations.openMocks(this);

        // Create test user
        testUser = new User();
        testUser.setId(1L);
        testUser.setUsername("testuser");
        testUser.setFullName("Test User");
        testUser.setEmail("test@company.com");
        
        Role role = new Role("EMPLOYEE");
        testUser.setRole(role);

        // Create test leave request
        testLeaveRequest = new LeaveRequest();
        testLeaveRequest.setId(1L);
        testLeaveRequest.setUser(testUser);
        testLeaveRequest.setLeaveType("Annual Leave");
        testLeaveRequest.setStartDate(LocalDate.of(2024, 3, 1));
        testLeaveRequest.setEndDate(LocalDate.of(2024, 3, 5));
        testLeaveRequest.setReason("Vacation");
        testLeaveRequest.setStatus("PENDING");
        testLeaveRequest.setNumberOfDays(5);
    }

    @Test
    @DisplayName("Test 1: Create Leave Request - Valid Data")
    public void testCreateLeaveRequest_ValidData() {
        // Arrange
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(leaveRequestRepository.save(any(LeaveRequest.class)))
            .thenReturn(testLeaveRequest);

        // Act
        LeaveRequest result = leaveService.createLeaveRequest(
            1L,
            "Annual Leave",
            LocalDate.of(2024, 3, 1),
            LocalDate.of(2024, 3, 5),
            "Vacation"
        );

        // Assert
        assertNotNull(result, "Leave request should not be null");
        assertEquals("Annual Leave", result.getLeaveType(), "Leave type should match");
        assertEquals("PENDING", result.getStatus(), "Initial status should be PENDING");
        assertEquals(5, result.getNumberOfDays(), "Number of days should be 5");
        
        // Verify repository interactions
        verify(userRepository, times(1)).findById(1L);
        verify(leaveRequestRepository, times(1)).save(any(LeaveRequest.class));
    }

    @Test
    @DisplayName("Test 2: Calculate Leave Days - Single Day")
    public void testCalculateLeaveDays_SingleDay() {
        // Arrange
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(leaveRequestRepository.save(any(LeaveRequest.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        // Act - Same start and end date
        LeaveRequest result = leaveService.createLeaveRequest(
            1L,
            "Sick Leave",
            LocalDate.of(2024, 3, 15),
            LocalDate.of(2024, 3, 15),
            "Not feeling well"
        );

        // Assert
        assertEquals(1, result.getNumberOfDays(), 
            "Single day leave should calculate as 1 day");
    }

    @Test
    @DisplayName("Test 3: Calculate Leave Days - Multiple Days")
    public void testCalculateLeaveDays_MultipleDays() {
        // Arrange
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(leaveRequestRepository.save(any(LeaveRequest.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        // Act - 10 days leave (March 1-10)
        LeaveRequest result = leaveService.createLeaveRequest(
            1L,
            "Annual Leave",
            LocalDate.of(2024, 3, 1),
            LocalDate.of(2024, 3, 10),
            "Extended vacation"
        );

        // Assert
        assertEquals(10, result.getNumberOfDays(), 
            "Leave from March 1-10 should calculate as 10 days");
    }

    @Test
    @DisplayName("Test 4: Calculate Leave Days - Across Month Boundary")
    public void testCalculateLeaveDays_AcrossMonths() {
        // Arrange
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(leaveRequestRepository.save(any(LeaveRequest.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        // Act - Leave from Feb 28 to March 3 (4 days)
        LeaveRequest result = leaveService.createLeaveRequest(
            1L,
            "Annual Leave",
            LocalDate.of(2024, 2, 28),
            LocalDate.of(2024, 3, 3),
            "Cross-month leave"
        );

        // Assert
        assertEquals(5, result.getNumberOfDays(), 
            "Leave from Feb 28 to March 3 should calculate as 5 days");
    }

    @Test
    @DisplayName("Test 5: Create Leave Request - User Not Found")
    public void testCreateLeaveRequest_UserNotFound() {
        // Arrange
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        // Act & Assert
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            leaveService.createLeaveRequest(
                999L,
                "Annual Leave",
                LocalDate.of(2024, 3, 1),
                LocalDate.of(2024, 3, 5),
                "Test"
            );
        });

        assertTrue(exception.getMessage().contains("User not found"),
            "Exception message should indicate user not found");
        
        // Verify repository was called but save was not
        verify(userRepository, times(1)).findById(999L);
        verify(leaveRequestRepository, never()).save(any());
    }

    @Test
    @DisplayName("Test 6: Get User Requests")
    public void testGetUserRequests() {
        // Arrange
        List<LeaveRequest> expectedRequests = Arrays.asList(
            testLeaveRequest,
            createLeaveRequest(2L, "Sick Leave", LocalDate.now(), LocalDate.now())
        );
        
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(leaveRequestRepository.findByUser(testUser)).thenReturn(expectedRequests);

        // Act
        List<LeaveRequest> result = leaveService.getUserRequests(1L);

        // Assert
        assertNotNull(result, "Result should not be null");
        assertEquals(2, result.size(), "Should return 2 leave requests");
        verify(leaveRequestRepository, times(1)).findByUser(testUser);
    }

    @Test
    @DisplayName("Test 7: Get Pending Requests")
    public void testGetPendingRequests() {
        // Arrange
        List<LeaveRequest> pendingRequests = Arrays.asList(
            testLeaveRequest,
            createLeaveRequest(2L, "Sick Leave", LocalDate.now(), LocalDate.now())
        );
        
        when(leaveRequestRepository.findByStatus("PENDING")).thenReturn(pendingRequests);

        // Act
        List<LeaveRequest> result = leaveService.getPendingRequests();

        // Assert
        assertNotNull(result, "Result should not be null");
        assertEquals(2, result.size(), "Should return 2 pending requests");
        verify(leaveRequestRepository, times(1)).findByStatus("PENDING");
    }

    @Test
    @DisplayName("Test 8: Update Status to APPROVED")
    public void testUpdateStatus_Approved() {
        // Arrange
        when(leaveRequestRepository.findById(1L)).thenReturn(Optional.of(testLeaveRequest));
        when(leaveRequestRepository.save(any(LeaveRequest.class)))
            .thenReturn(testLeaveRequest);

        // Act
        LeaveRequest result = leaveService.updateStatus(1L, "APPROVED", "Approved by manager");

        // Assert
        assertNotNull(result, "Result should not be null");
        assertEquals("APPROVED", result.getStatus(), "Status should be APPROVED");
        assertEquals("Approved by manager", result.getComments(), "Comments should match");
        
        verify(leaveRequestRepository, times(1)).findById(1L);
        verify(leaveRequestRepository, times(1)).save(testLeaveRequest);
    }

    @Test
    @DisplayName("Test 9: Update Status to REJECTED")
    public void testUpdateStatus_Rejected() {
        // Arrange
        when(leaveRequestRepository.findById(1L)).thenReturn(Optional.of(testLeaveRequest));
        when(leaveRequestRepository.save(any(LeaveRequest.class)))
            .thenReturn(testLeaveRequest);

        // Act
        LeaveRequest result = leaveService.updateStatus(1L, "REJECTED", "Insufficient leave balance");

        // Assert
        assertNotNull(result, "Result should not be null");
        assertEquals("REJECTED", result.getStatus(), "Status should be REJECTED");
        assertEquals("Insufficient leave balance", result.getComments(), "Comments should match");
    }

    @Test
    @DisplayName("Test 10: Update Status - Request Not Found")
    public void testUpdateStatus_RequestNotFound() {
        // Arrange
        when(leaveRequestRepository.findById(999L)).thenReturn(Optional.empty());

        // Act & Assert
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            leaveService.updateStatus(999L, "APPROVED", "Test");
        });

        assertTrue(exception.getMessage().contains("Leave request not found"),
            "Exception message should indicate request not found");
        
        verify(leaveRequestRepository, times(1)).findById(999L);
        verify(leaveRequestRepository, never()).save(any());
    }

    @Test
    @DisplayName("Test 11: Get Approved Count")
    public void testGetApprovedCount() {
        // Arrange
        List<LeaveRequest> approvedRequests = Arrays.asList(
            createLeaveRequest(1L, "Annual Leave", LocalDate.now(), LocalDate.now()),
            createLeaveRequest(2L, "Sick Leave", LocalDate.now(), LocalDate.now()),
            createLeaveRequest(3L, "Study Leave", LocalDate.now(), LocalDate.now())
        );
        
        when(leaveRequestRepository.findByStatus("APPROVED")).thenReturn(approvedRequests);

        // Act
        long count = leaveService.getApprovedCount();

        // Assert
        assertEquals(3, count, "Should return count of 3 approved requests");
        verify(leaveRequestRepository, times(1)).findByStatus("APPROVED");
    }

    @Test
    @DisplayName("Test 12: Get Rejected Count")
    public void testGetRejectedCount() {
        // Arrange
        List<LeaveRequest> rejectedRequests = Arrays.asList(
            createLeaveRequest(1L, "Annual Leave", LocalDate.now(), LocalDate.now())
        );
        
        when(leaveRequestRepository.findByStatus("REJECTED")).thenReturn(rejectedRequests);

        // Act
        long count = leaveService.getRejectedCount();

        // Assert
        assertEquals(1, count, "Should return count of 1 rejected request");
        verify(leaveRequestRepository, times(1)).findByStatus("REJECTED");
    }

    // Helper method to create leave requests for testing
    private LeaveRequest createLeaveRequest(Long id, String type, LocalDate start, LocalDate end) {
        LeaveRequest request = new LeaveRequest();
        request.setId(id);
        request.setUser(testUser);
        request.setLeaveType(type);
        request.setStartDate(start);
        request.setEndDate(end);
        request.setReason("Test reason");
        request.setStatus("PENDING");
        return request;
    }
}
