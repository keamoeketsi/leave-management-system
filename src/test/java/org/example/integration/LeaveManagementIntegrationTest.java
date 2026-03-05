package org.example.integration;

import org.example.model.LeaveRequest;
import org.example.model.Role;
import org.example.model.User;
import org.example.repository.LeaveRequestRepository;
import org.example.repository.RoleRepository;
import org.example.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration Tests for Leave Management System
 * Tests the interaction between Controller, Service, and Database layers
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class LeaveManagementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LeaveRequestRepository leaveRequestRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User testEmployee;
    private User testManager;
    private Role employeeRole;
    private Role managerRole;

    @BeforeEach
    public void setUp() {
        // Clean test data (leave requests from previous tests)
        leaveRequestRepository.deleteAll();
        
        // Delete only test users (not the ones created by DataInitializer)
        userRepository.findByUsername("testemployee").ifPresent(userRepository::delete);
        userRepository.findByUsername("testmanager").ifPresent(userRepository::delete);

        // Get existing roles (created by DataInitializer)
        employeeRole = roleRepository.findByName("EMPLOYEE")
            .orElseGet(() -> roleRepository.save(new Role("EMPLOYEE")));
        managerRole = roleRepository.findByName("MANAGER")
            .orElseGet(() -> roleRepository.save(new Role("MANAGER")));

        // Create test employee
        testEmployee = new User();
        testEmployee.setUsername("testemployee");
        testEmployee.setPassword(passwordEncoder.encode("password123"));
        testEmployee.setFullName("Test Employee");
        testEmployee.setEmail("test.employee@company.com");
        testEmployee.setRole(employeeRole);
        testEmployee = userRepository.save(testEmployee);

        // Create test manager
        testManager = new User();
        testManager.setUsername("testmanager");
        testManager.setPassword(passwordEncoder.encode("password123"));
        testManager.setFullName("Test Manager");
        testManager.setEmail("test.manager@company.com");
        testManager.setRole(managerRole);
        testManager = userRepository.save(testManager);
    }

    @Test
    @DisplayName("Integration Test 1: Display Apply Leave Form")
    @WithMockUser(username = "testemployee", roles = {"EMPLOYEE"})
    public void testDisplayApplyLeaveForm() throws Exception {
        mockMvc.perform(get("/leave/apply"))
            .andExpect(status().isOk())
            .andExpect(view().name("apply-leave"));
    }

    @Test
    @DisplayName("Integration Test 2: Submit Leave Request - Success")
    @WithMockUser(username = "testemployee", roles = {"EMPLOYEE"})
    public void testSubmitLeaveRequest_Success() throws Exception {
        // Act - Submit leave request
        mockMvc.perform(post("/leave/apply")
                .with(csrf())
                .param("leaveType", "Annual Leave")
                .param("startDate", "2024-03-10")
                .param("endDate", "2024-03-15")
                .param("reason", "Family vacation"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/dashboard"))
            .andExpect(flash().attribute("success", "Leave request submitted successfully!"));

        // Assert - Verify database entry
        LeaveRequest savedRequest = leaveRequestRepository.findAll().get(0);
        assertNotNull(savedRequest, "Leave request should be saved in database");
        assertEquals("Annual Leave", savedRequest.getLeaveType());
        assertEquals(LocalDate.of(2024, 3, 10), savedRequest.getStartDate());
        assertEquals(LocalDate.of(2024, 3, 15), savedRequest.getEndDate());
        assertEquals("Family vacation", savedRequest.getReason());
        assertEquals("PENDING", savedRequest.getStatus());
        assertEquals(6, savedRequest.getNumberOfDays(), "Should calculate 6 days");
    }

    @Test
    @DisplayName("Integration Test 3: View Leave History")
    @WithMockUser(username = "testemployee", roles = {"EMPLOYEE"})
    public void testViewLeaveHistory() throws Exception {
        // Arrange - Create a leave request
        LeaveRequest request = new LeaveRequest();
        request.setUser(testEmployee);
        request.setLeaveType("Sick Leave");
        request.setStartDate(LocalDate.of(2024, 3, 5));
        request.setEndDate(LocalDate.of(2024, 3, 6));
        request.setReason("Not feeling well");
        request.setStatus("PENDING");
        request.setNumberOfDays(2);
        leaveRequestRepository.save(request);

        // Act & Assert
        mockMvc.perform(get("/leave/history"))
            .andExpect(status().isOk())
            .andExpect(view().name("leave-history"))
            .andExpect(model().attributeExists("requests"));
    }

    @Test
    @DisplayName("Integration Test 4: Approve Leave Request")
    @WithMockUser(username = "testmanager", roles = {"MANAGER"})
    public void testApproveLeaveRequest() throws Exception {
        // Arrange - Create a pending leave request
        LeaveRequest request = new LeaveRequest();
        request.setUser(testEmployee);
        request.setLeaveType("Annual Leave");
        request.setStartDate(LocalDate.of(2024, 3, 20));
        request.setEndDate(LocalDate.of(2024, 3, 22));
        request.setReason("Personal time");
        request.setStatus("PENDING");
        request.setNumberOfDays(3);
        request = leaveRequestRepository.save(request);

        // Act - Approve the request
        mockMvc.perform(post("/leave/approve")
                .with(csrf())
                .param("requestId", request.getId().toString()))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/dashboard"))
            .andExpect(flash().attribute("success", "Leave request approved!"));

        // Assert - Verify database update
        LeaveRequest updatedRequest = leaveRequestRepository.findById(request.getId()).orElse(null);
        assertNotNull(updatedRequest, "Request should still exist");
        assertEquals("APPROVED", updatedRequest.getStatus(), "Status should be APPROVED");
        assertEquals("Approved by manager", updatedRequest.getComments());
    }

    @Test
    @DisplayName("Integration Test 5: Reject Leave Request")
    @WithMockUser(username = "testmanager", roles = {"MANAGER"})
    public void testRejectLeaveRequest() throws Exception {
        // Arrange - Create a pending leave request
        LeaveRequest request = new LeaveRequest();
        request.setUser(testEmployee);
        request.setLeaveType("Study Leave");
        request.setStartDate(LocalDate.of(2024, 4, 1));
        request.setEndDate(LocalDate.of(2024, 4, 5));
        request.setReason("Certification exam");
        request.setStatus("PENDING");
        request.setNumberOfDays(5);
        request = leaveRequestRepository.save(request);

        // Act - Reject the request
        mockMvc.perform(post("/leave/reject")
                .with(csrf())
                .param("requestId", request.getId().toString()))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/dashboard"))
            .andExpect(flash().attribute("success", "Leave request rejected!"));

        // Assert - Verify database update
        LeaveRequest updatedRequest = leaveRequestRepository.findById(request.getId()).orElse(null);
        assertNotNull(updatedRequest, "Request should still exist");
        assertEquals("REJECTED", updatedRequest.getStatus(), "Status should be REJECTED");
        assertEquals("Rejected by manager", updatedRequest.getComments());
    }

    @Test
    @DisplayName("Integration Test 6: Database Persistence - Multiple Requests")
    @WithMockUser(username = "testemployee", roles = {"EMPLOYEE"})
    public void testDatabasePersistence_MultipleRequests() throws Exception {
        // Arrange - Submit multiple leave requests
        mockMvc.perform(post("/leave/apply")
                .with(csrf())
                .param("leaveType", "Annual Leave")
                .param("startDate", "2024-03-10")
                .param("endDate", "2024-03-12")
                .param("reason", "Vacation 1"));

        mockMvc.perform(post("/leave/apply")
                .with(csrf())
                .param("leaveType", "Sick Leave")
                .param("startDate", "2024-03-20")
                .param("endDate", "2024-03-21")
                .param("reason", "Medical appointment"));

        // Assert - Verify both are saved
        assertEquals(2, leaveRequestRepository.count(), 
            "Database should contain 2 leave requests");
    }

    @Test
    @DisplayName("Integration Test 7: View Reports Page")
    @WithMockUser(username = "testmanager", roles = {"MANAGER"})
    public void testViewReportsPage() throws Exception {
        // Arrange - Create requests with different statuses
        createLeaveRequest(testEmployee, "PENDING", LocalDate.now(), LocalDate.now().plusDays(2));
        createLeaveRequest(testEmployee, "APPROVED", LocalDate.now(), LocalDate.now().plusDays(1));
        createLeaveRequest(testEmployee, "REJECTED", LocalDate.now(), LocalDate.now());

        // Act & Assert
        mockMvc.perform(get("/leave/reports"))
            .andExpect(status().isOk())
            .andExpect(view().name("reports"))
            .andExpect(model().attributeExists("pending"))
            .andExpect(model().attributeExists("approved"))
            .andExpect(model().attributeExists("rejected"))
            .andExpect(model().attributeExists("total"));
    }

    @Test
    @DisplayName("Integration Test 8: Calculate Days - Boundary Conditions")
    @WithMockUser(username = "testemployee", roles = {"EMPLOYEE"})
    public void testCalculateDays_BoundaryConditions() throws Exception {
        // Test 1: Single day leave
        mockMvc.perform(post("/leave/apply")
                .with(csrf())
                .param("leaveType", "Emergency Leave")
                .param("startDate", "2024-03-15")
                .param("endDate", "2024-03-15")
                .param("reason", "Emergency"));

        LeaveRequest singleDay = leaveRequestRepository.findAll().get(0);
        assertEquals(1, singleDay.getNumberOfDays(), "Single day should be 1");

        // Clean for next test
        leaveRequestRepository.deleteAll();

        // Test 2: Week-long leave
        mockMvc.perform(post("/leave/apply")
                .with(csrf())
                .param("leaveType", "Annual Leave")
                .param("startDate", "2024-03-01")
                .param("endDate", "2024-03-07")
                .param("reason", "Week off"));

        LeaveRequest weekLong = leaveRequestRepository.findAll().get(0);
        assertEquals(7, weekLong.getNumberOfDays(), "Week should be 7 days");
    }

    @Test
    @DisplayName("Integration Test 9: Unauthorized Access - Employee to Manager Function")
    @WithMockUser(username = "testemployee", roles = {"EMPLOYEE"})
    public void testUnauthorizedAccess() throws Exception {
        // Create a request
        LeaveRequest request = createLeaveRequest(testEmployee, "PENDING", 
            LocalDate.now(), LocalDate.now().plusDays(1));

        // Try to approve as employee (should fail with 403)
        mockMvc.perform(post("/leave/approve")
                .with(csrf())
                .param("requestId", request.getId().toString()))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Integration Test 10: Data Integrity - User Association")
    @WithMockUser(username = "testemployee", roles = {"EMPLOYEE"})
    public void testDataIntegrity_UserAssociation() throws Exception {
        // Submit leave request
        mockMvc.perform(post("/leave/apply")
                .with(csrf())
                .param("leaveType", "Annual Leave")
                .param("startDate", "2024-03-25")
                .param("endDate", "2024-03-28")
                .param("reason", "Spring break"));

        // Verify user association
        LeaveRequest savedRequest = leaveRequestRepository.findAll().get(0);
        assertNotNull(savedRequest.getUser(), "User should be associated");
        assertEquals("testemployee", savedRequest.getUser().getUsername());
        assertEquals("Test Employee", savedRequest.getUser().getFullName());
    }

    // Helper method
    private LeaveRequest createLeaveRequest(User user, String status, 
                                           LocalDate start, LocalDate end) {
        LeaveRequest request = new LeaveRequest();
        request.setUser(user);
        request.setLeaveType("Annual Leave");
        request.setStartDate(start);
        request.setEndDate(end);
        request.setReason("Test");
        request.setStatus(status);
        request.setNumberOfDays(1);
        return leaveRequestRepository.save(request);
    }
}
