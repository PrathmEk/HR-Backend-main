package com.hrbackend.auth.config;

import com.hrbackend.auth.entity.Department;
import com.hrbackend.auth.entity.Employee;
import com.hrbackend.auth.entity.EmployeeStatus;
import com.hrbackend.auth.entity.Role;
import com.hrbackend.auth.entity.User;
import com.hrbackend.auth.repository.EmployeeRepository;
import com.hrbackend.auth.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository,
                           EmployeeRepository employeeRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.employeeRepository = employeeRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) throws Exception {
        log.info("Checking database for default demo accounts...");

        // 1. Seed ADMIN
        if (!userRepository.existsByEmail("admin@nexushr.com")) {
            log.info("Seeding default ADMIN account...");
            User admin = User.builder()
                    .name("Admin User")
                    .email("admin@nexushr.com")
                    .password(passwordEncoder.encode("nexus123"))
                    .role(Role.ADMIN)
                    .mfaEnabled(false)
                    .build();
            userRepository.save(admin);

            if (!employeeRepository.existsByEmail("admin@nexushr.com")) {
                Employee adminEmp = Employee.builder()
                        .name("Admin User")
                        .email("admin@nexushr.com")
                        .role(Role.ADMIN)
                        .department(Department.HUMAN_RESOURCES)
                        .status(EmployeeStatus.ACTIVE)
                        .designation("System Administrator")
                        .phone("+15550100")
                        .build();
                employeeRepository.save(adminEmp);
            }
        }

        // 2. Seed HR MANAGER
        if (!userRepository.existsByEmail("hr@nexushr.com")) {
            log.info("Seeding default HR Manager account...");
            User manager = User.builder()
                    .name("HR Manager")
                    .email("hr@nexushr.com")
                    .password(passwordEncoder.encode("nexus123"))
                    .role(Role.MANAGER)
                    .mfaEnabled(false)
                    .build();
            userRepository.save(manager);

            if (!employeeRepository.existsByEmail("hr@nexushr.com")) {
                Employee managerEmp = Employee.builder()
                        .name("HR Manager")
                        .email("hr@nexushr.com")
                        .role(Role.MANAGER)
                        .department(Department.HUMAN_RESOURCES)
                        .status(EmployeeStatus.ACTIVE)
                        .designation("Human Resource Manager")
                        .phone("+15550101")
                        .build();
                employeeRepository.save(managerEmp);
            }
        }

        // 3. Seed EMPLOYEE (USER)
        if (!userRepository.existsByEmail("employee@nexushr.com")) {
            log.info("Seeding default Employee account...");
            User user = User.builder()
                    .name("Employee User")
                    .email("employee@nexushr.com")
                    .password(passwordEncoder.encode("nexus123"))
                    .role(Role.USER)
                    .mfaEnabled(false)
                    .build();
            userRepository.save(user);

            if (!employeeRepository.existsByEmail("employee@nexushr.com")) {
                Employee userEmp = Employee.builder()
                        .name("Employee User")
                        .email("employee@nexushr.com")
                        .role(Role.USER)
                        .department(Department.ENGINEERING)
                        .status(EmployeeStatus.ACTIVE)
                        .designation("Software Engineer")
                        .phone("+15550102")
                        .build();
                employeeRepository.save(userEmp);
            }
        }

        log.info("Database check and seeding complete!");
    }
}
