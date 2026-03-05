package org.example.config;

import org.example.model.Role;
import org.example.model.User;
import org.example.repository.RoleRepository;
import org.example.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    // Using constructor injection instead of field injection (fixes the warnings)
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Autowired
    public DataInitializer(UserRepository userRepository,
                           RoleRepository roleRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {  // Removed 'throws Exception' since it's not thrown
        System.out.println("=== Initializing Database with Sample Data ===");

        try {
            // Create roles if they don't exist
            if (roleRepository.count() == 0) {
                System.out.println("Creating roles...");
                roleRepository.save(new Role("ADMIN"));
                roleRepository.save(new Role("MANAGER"));
                roleRepository.save(new Role("EMPLOYEE"));
                System.out.println("Roles created successfully!");
            } else {
                System.out.println("Roles already exist, skipping...");
            }

            // Create admin user if not exists
            if (!userRepository.existsByUsername("admin")) {
                System.out.println("Creating admin user...");
                User admin = new User();
                admin.setUsername("admin");
                admin.setPassword(passwordEncoder.encode("admin123"));
                admin.setFullName("Nomvula Sithole");
                admin.setEmail("nomvula.sithole@company.com");
                admin.setRole(roleRepository.findByName("ADMIN").orElse(null));
                userRepository.save(admin);
                System.out.println("Admin user created!");
            }

            // Create manager user if not exists
            if (!userRepository.existsByUsername("manager")) {
                System.out.println("Creating manager user...");
                User manager = new User();
                manager.setUsername("manager");
                manager.setPassword(passwordEncoder.encode("manager123"));
                manager.setFullName("Thabo Dlamini");
                manager.setEmail("thabo.dlamini@company.com");
                manager.setRole(roleRepository.findByName("MANAGER").orElse(null));
                userRepository.save(manager);
                System.out.println("Manager user created!");
            }

            // Create employee user if not exists
            if (!userRepository.existsByUsername("employee")) {
                System.out.println("Creating employee user...");
                User employee = new User();
                employee.setUsername("employee");
                employee.setPassword(passwordEncoder.encode("employee123"));
                employee.setFullName("Keamogetswe Moeketsi");
                employee.setEmail("keamogetswe.moeketsi@company.com");
                employee.setRole(roleRepository.findByName("EMPLOYEE").orElse(null));
                userRepository.save(employee);
                System.out.println("Employee user created!");
            }

            System.out.println("=== Database Initialization Complete ===");
            System.out.println("You can now login with:");
            System.out.println("Admin (Nomvula Sithole): admin / admin123");
            System.out.println("Manager (Thabo Dlamini): manager / manager123");
            System.out.println("Employee (Keamogetswe Moeketsi): employee / employee123");

        } catch (Exception e) {
            System.err.println("Error initializing data: " + e.getMessage());
            e.printStackTrace();
        }
    }
}