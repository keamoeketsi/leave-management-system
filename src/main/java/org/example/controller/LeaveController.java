package org.example.controller;

import org.example.model.User;
import org.example.service.LeaveService;
import org.example.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.LocalDate;

@Controller
@RequestMapping("/leave")
public class LeaveController {

    @Autowired
    private LeaveService leaveService;

    @Autowired
    private UserService userService;

    @GetMapping("/apply")
    public String showApplyForm() {
        return "apply-leave";
    }

    @PostMapping("/apply")
    public String applyLeave(@RequestParam String leaveType,
                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
                             @RequestParam String reason,
                             RedirectAttributes redirectAttributes) {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();

        User user = userService.findByUsername(username).orElse(null);

        if (user != null) {
            leaveService.createLeaveRequest(user.getId(), leaveType, startDate, endDate, reason);
            redirectAttributes.addFlashAttribute("success", "Leave request submitted successfully!");
        }

        return "redirect:/dashboard";
    }

    @GetMapping("/history")
    public String leaveHistory(Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();

        User user = userService.findByUsername(username).orElse(null);

        if (user != null) {
            model.addAttribute("requests", leaveService.getUserRequests(user.getId()));
        }

        return "leave-history";
    }

    @PostMapping("/approve")
    public String approveRequest(@RequestParam Long requestId, RedirectAttributes redirectAttributes) {
        leaveService.updateStatus(requestId, "APPROVED", "Approved by manager");
        redirectAttributes.addFlashAttribute("success", "Leave request approved!");
        return "redirect:/dashboard";
    }

    @PostMapping("/reject")
    public String rejectRequest(@RequestParam Long requestId, RedirectAttributes redirectAttributes) {
        leaveService.updateStatus(requestId, "REJECTED", "Rejected by manager");
        redirectAttributes.addFlashAttribute("success", "Leave request rejected!");
        return "redirect:/dashboard";
    }

    @GetMapping("/reports")
    public String reports(Model model) {
        model.addAttribute("pending", leaveService.getPendingRequests().size());
        model.addAttribute("approved", leaveService.getApprovedCount());
        model.addAttribute("rejected", leaveService.getRejectedCount());
        model.addAttribute("total", leaveService.getAllRequests().size());
        return "reports";
    }
}