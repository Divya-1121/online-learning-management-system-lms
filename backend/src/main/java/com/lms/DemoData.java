package com.lms;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Optional sample content for demos. Enabled only with {@code SPRING_PROFILES_ACTIVE=demo}.
 * The shared password for the sample accounts must be supplied at runtime via LMS_DEMO_PASSWORD;
 * there is no default and nothing is committed to the repository.
 */
@Configuration
@Profile("demo")
class DemoData {
    @Bean
    CommandLineRunner seedDemoData(UserRepository users, CourseRepository courses, EnrollmentRepository enrollments,
                                   AssignmentRepository assignments, ActivityRepository activities, LessonRepository lessons,
                                   PasswordEncoder encoder, @Value("${lms.demo.password}") String demoPassword) {
        return args -> {
            if (demoPassword.length() < 12) throw new IllegalStateException("LMS_DEMO_PASSWORD must contain at least 12 characters");
            String hash = encoder.encode(demoPassword);
            if (users.findByRole(Role.ADMIN).isEmpty()) createIfMissing(users, "Aarav Mehta", "admin@gu-lms.com", hash, Role.ADMIN);
            User instructor = createIfMissing(users, "Ananya Rao", "instructor@gu-lms.com", hash, Role.INSTRUCTOR);
            User student = createIfMissing(users, "Priya Sharma", "student@gu-lms.com", hash, Role.STUDENT);
            if (courses.count() > 0) return;

            Course spring = courses.save(new Course("Spring Boot Fundamentals",
                    "Build production-ready REST APIs with Spring Boot, JPA, and security.",
                    "REST APIs, JPA, validation, testing", "Development", "Intermediate", instructor.getId(), instructor.getName()));
            courses.save(new Course("Angular Masterclass",
                    "Learn modern Angular with standalone components, RxJS, and routing.",
                    "Components, services, RxJS, deployment", "Development", "Beginner", instructor.getId(), instructor.getName()));
            enrollments.save(new Enrollment(student.getId(), spring.getId(), spring.getTitle()));
            assignments.save(new Assignment(spring.getId(), "REST API Design", "Design endpoints for a course enrollment flow", 100));
            seedLessons(courses, lessons);
            activities.save(new Activity("ENROLLMENT", "New student enrolled in Spring Boot Fundamentals"));
            activities.save(new Activity("COURSE", "Course 'Angular Masterclass' was published"));
        };
    }

    private User createIfMissing(UserRepository users, String name, String email, String passwordHash, Role role) {
        return users.findByEmail(email).orElseGet(() -> users.save(new User(name, email, passwordHash, role)));
    }

    private void seedLessons(CourseRepository courses, LessonRepository lessons) {
        courses.findAll().forEach(course -> {
            String[][] content = course.getTitle().contains("Spring")
                    ? new String[][]{{"REST API foundations", "HTTP methods, resources, and response design"}, {"JPA persistence", "Entities, repositories, and relational data"}, {"Validation and security", "Validate input and protect API endpoints"}}
                    : new String[][]{{"Angular components", "Build standalone components and templates"}, {"RxJS services", "Use observables and services for application data"}, {"Routing and deployment", "Connect routes and prepare the application for deployment"}};
            for (int index = 0; index < content.length; index++) lessons.save(new Lesson(course.getId(), content[index][0], content[index][1], index + 1));
        });
    }
}
