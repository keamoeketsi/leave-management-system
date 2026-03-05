package org.example.controller;

import org.example.model.User;
import org.example.service.LeaveService;
import org.example.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

    @Autowired
    private UserService userService;

    @Autowired
    private LeaveService leaveService;

    @GetMapping("/")
    public String index() {
        return "index";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();

        User user = userService.findByUsername(username).orElse(null);

        if (user == null) {
            return "redirect:/login";
        }

        model.addAttribute("user", user);
        model.addAttribute("requests", leaveService.getUserRequests(user.getId()));

        String role = user.getRole().getName();

        if ("ADMIN".equals(role)) {
            model.addAttribute("allRequests", leaveService.getAllRequests());
            model.addAttribute("pendingRequests", leaveService.getPendingRequests());
            model.addAttribute("totalUsers", userService.findAllUsers().size());
            model.addAttribute("approvedCount", leaveService.getApprovedCount());
            model.addAttribute("rejectedCount", leaveService.getRejectedCount());
            return "admin-dashboard";
        } else if ("MANAGER".equals(role)) {
            model.addAttribute("pendingRequests", leaveService.getPendingRequests());
            return "manager-dashboard";
        } else {
            return "employee-dashboard";
        }
    }
}