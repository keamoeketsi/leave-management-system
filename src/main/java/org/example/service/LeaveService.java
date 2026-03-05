package org.example.service;

import org.example.model.LeaveRequest;
import org.example.model.User;
import org.example.repository.LeaveRequestRepository;
import org.example.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class LeaveService {

    @Autowired
    private LeaveRequestRepository leaveRequestRepository;

    @Autowired
    private UserRepository userRepository;

    public LeaveRequest createLeaveRequest(Long userId, String leaveType,
                                           LocalDate startDate, LocalDate endDate,
                                           String reason) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));

        LeaveRequest request = new LeaveRequest();
        request.setUser(user);
        request.setLeaveType(leaveType);
        request.setStartDate(startDate);
        request.setEndDate(endDate);
        request.setReason(reason);
        request.setStatus("PENDING");

        // Calculate number of days (inclusive)
        int days = (int) ChronoUnit.DAYS.between(startDate, endDate) + 1;
        request.setNumberOfDays(days);

        return leaveRequestRepository.save(request);
    }

    public List<LeaveRequest> getUserRequests(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));
        return leaveRequestRepository.findByUser(user);
    }

    public List<LeaveRequest> getAllRequests() {
        return leaveRequestRepository.findAll();
    }

    public List<LeaveRequest> getPendingRequests() {
        return leaveRequestRepository.findByStatus("PENDING");
    }

    public long getApprovedCount() {
        return leaveRequestRepository.findByStatus("APPROVED").size();
    }

    public long getRejectedCount() {
        return leaveRequestRepository.findByStatus("REJECTED").size();
    }

    public LeaveRequest updateStatus(Long requestId, String status, String comments) {
        LeaveRequest request = leaveRequestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Leave request not found with id: " + requestId));

        request.setStatus(status);
        request.setComments(comments);

        return leaveRequestRepository.save(request);
    }
}
