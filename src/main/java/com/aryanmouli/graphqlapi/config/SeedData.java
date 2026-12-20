package com.aryanmouli.graphqlapi.config;

import com.aryanmouli.graphqlapi.model.AppUser;
import com.aryanmouli.graphqlapi.model.Priority;
import com.aryanmouli.graphqlapi.model.Project;
import com.aryanmouli.graphqlapi.model.ProjectStatus;
import com.aryanmouli.graphqlapi.model.Task;
import com.aryanmouli.graphqlapi.model.TaskStatus;
import com.aryanmouli.graphqlapi.repository.AppUserRepository;
import com.aryanmouli.graphqlapi.repository.ProjectRepository;
import com.aryanmouli.graphqlapi.repository.TaskRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/**
 * Demo data so the API and the React client have something real to show on
 * first run. Idempotent: it only seeds an empty database, so restarts
 * against a persistent database never duplicate rows.
 */
@Component
public class SeedData implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedData.class);

    private final AppUserRepository users;
    private final ProjectRepository projects;
    private final TaskRepository tasks;

    public SeedData(AppUserRepository users, ProjectRepository projects, TaskRepository tasks) {
        this.users = users;
        this.projects = projects;
        this.tasks = tasks;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (users.count() > 0) {
            return;
        }
        AppUser aryan = users.save(new AppUser("Aryan Cherupalli", "aryan@example.com"));
        AppUser priya = users.save(new AppUser("Priya Nair", "priya@example.com"));
        AppUser marco = users.save(new AppUser("Marco Ruiz", "marco@example.com"));
        AppUser sara = users.save(new AppUser("Sara Kim", "sara@example.com"));

        Project website = projects.save(new Project("Portfolio Website",
                "Personal portfolio with project cards and a booking page",
                ProjectStatus.ACTIVE, aryan));
        Project mobile = projects.save(new Project("Mobile App Launch",
                "Ship the Android and iOS builds to the stores",
                ProjectStatus.ACTIVE, priya));
        Project docs = projects.save(new Project("API Documentation",
                "Guides and examples for every public endpoint",
                ProjectStatus.ON_HOLD, marco));

        LocalDate today = LocalDate.now();
        saveTask("Design the home page hero", Priority.HIGH, today.plusDays(2), website, aryan, TaskStatus.IN_PROGRESS);
        saveTask("Write project card copy", Priority.MEDIUM, today.plusDays(5), website, sara, TaskStatus.TODO);
        saveTask("Add booking calendar", Priority.MEDIUM, today.minusDays(1), website, aryan, TaskStatus.IN_REVIEW);
        saveTask("Fix mobile navigation overlap", Priority.URGENT, today.plusDays(1), website, marco, TaskStatus.TODO);
        saveTask("Prepare store screenshots", Priority.HIGH, today.plusDays(4), mobile, priya, TaskStatus.IN_PROGRESS);
        saveTask("Write privacy policy", Priority.MEDIUM, today.plusDays(7), mobile, sara, TaskStatus.TODO);
        saveTask("Beta test with five users", Priority.HIGH, today.minusDays(3), mobile, priya, TaskStatus.DONE);
        saveTask("Draft GraphQL guide", Priority.LOW, today.plusDays(10), docs, marco, TaskStatus.TODO);
        saveTask("Add example queries", Priority.MEDIUM, today.plusDays(12), docs, aryan, TaskStatus.TODO);
        saveTask("Review error message wording", Priority.LOW, null, docs, null, TaskStatus.TODO);

        log.info("Seeded demo data: {} users, {} projects, {} tasks",
                users.count(), projects.count(), tasks.count());
    }

    private void saveTask(String title, Priority priority, LocalDate dueDate,
                          Project project, AppUser assignee, TaskStatus status) {
        Task task = new Task(title, null, priority, dueDate, project, assignee);
        task.setStatus(status);
        if (status == TaskStatus.DONE) {
            task.setCompletedAt(java.time.Instant.now());
        }
        tasks.save(task);
    }
}
