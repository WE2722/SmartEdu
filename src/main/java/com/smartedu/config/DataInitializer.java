package com.smartedu.config;

import com.smartedu.auth.Role;
import com.smartedu.auth.User;
import com.smartedu.auth.UserRepository;
import com.smartedu.course.Course;
import com.smartedu.course.CourseRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Set;

/**
 * Initializes default data for the application.
 */
@Configuration
public class DataInitializer {
    
    private static final Logger logger = LoggerFactory.getLogger(DataInitializer.class);
    
    @Bean
    CommandLineRunner initData(UserRepository userRepository, 
                               CourseRepository courseRepository,
                               PasswordEncoder passwordEncoder) {
        return args -> {
            // Create admin user if not exists
            if (userRepository.findByEmail("admin@smartedu.com").isEmpty()) {
                User admin = new User();
                admin.setEmail("admin@smartedu.com");
                admin.setPassword(passwordEncoder.encode("admin123"));
                admin.setFirstName("Admin");
                admin.setLastName("User");
                admin.setRoles(Set.of(Role.ROLE_ADMIN));
                admin.setEnabled(true);
                admin.setAccountNonLocked(true);
                userRepository.save(admin);
                logger.info("Created admin user: admin@smartedu.com / admin123");
            }
            
            // Create student user if not exists
            if (userRepository.findByEmail("student@smartedu.com").isEmpty()) {
                User student = new User();
                student.setEmail("student@smartedu.com");
                student.setPassword(passwordEncoder.encode("student123"));
                student.setFirstName("Student");
                student.setLastName("User");
                student.setRoles(Set.of(Role.ROLE_STUDENT));
                student.setEnabled(true);
                student.setAccountNonLocked(true);
                userRepository.save(student);
                logger.info("Created student user: student@smartedu.com / student123");
            }
            
            // Create sample course if none exist
            if (courseRepository.count() == 0) {
                Course course = new Course();
                course.setCode("CS101");
                course.setTitle("Introduction to Computer Science");
                course.setDescription("A comprehensive introduction to computer science fundamentals including algorithms, data structures, and programming concepts.");
                course.setInstructorName("Dr. Smith");
                course.setCredits(3);
                course.setDurationHours(45);
                course.setActive(true);
                course.setContent("""
                    # Introduction to Computer Science
                    
                    ## Chapter 1: What is Computer Science?
                    Computer science is the study of computation, information, and automation. 
                    It spans theoretical disciplines such as algorithms, theory of computation, 
                    and information theory, to applied disciplines including the design and 
                    implementation of hardware and software.
                    
                    ## Chapter 2: Algorithms
                    An algorithm is a finite sequence of well-defined instructions, typically 
                    used to solve a class of specific problems or to perform a computation.
                    
                    ### Types of Algorithms:
                    - Sorting algorithms (Bubble Sort, Quick Sort, Merge Sort)
                    - Search algorithms (Linear Search, Binary Search)
                    - Graph algorithms (BFS, DFS, Dijkstra's)
                    
                    ## Chapter 3: Data Structures
                    A data structure is a data organization, management, and storage format 
                    that enables efficient access and modification.
                    
                    ### Common Data Structures:
                    - Arrays and Lists
                    - Stacks and Queues
                    - Trees and Graphs
                    - Hash Tables
                    
                    ## Chapter 4: Programming Concepts
                    Programming is the process of creating a set of instructions that tell 
                    a computer how to perform a task.
                    
                    ### Key Concepts:
                    - Variables and Data Types
                    - Control Structures (if, loops)
                    - Functions and Methods
                    - Object-Oriented Programming
                    """);
                courseRepository.save(course);
                logger.info("Created sample course: CS101 - Introduction to Computer Science");
            }
            
            logger.info("Data initialization completed");
        };
    }
}
