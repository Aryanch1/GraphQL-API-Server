package com.aryanmouli.graphqlapi.service;

import com.aryanmouli.graphqlapi.graphql.Inputs.CreateTaskInput;
import com.aryanmouli.graphqlapi.graphql.Inputs.UpdateTaskInput;
import com.aryanmouli.graphqlapi.model.AppUser;
import com.aryanmouli.graphqlapi.model.Priority;
import com.aryanmouli.graphqlapi.model.Project;
import com.aryanmouli.graphqlapi.model.ProjectStatus;
import com.aryanmouli.graphqlapi.model.Task;
import com.aryanmouli.graphqlapi.model.TaskStatus;
import com.aryanmouli.graphqlapi.repository.AppUserRepository;
import com.aryanmouli.graphqlapi.repository.ProjectRepository;
import com.aryanmouli.graphqlapi.repository.TaskRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class TaskService {

    private final TaskRepository tasks;
    private final ProjectRepository projects;
    private final AppUserRepository users;

    public TaskService(TaskRepository tasks, ProjectRepository projects, AppUserRepository users) {
        this.tasks = tasks;
        this.projects = projects;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public Page<Task> list(Long projectId, TaskStatus status, Long assigneeId, Priority priority,
                           String search, int page, int size) {
        Specification<Task> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (projectId != null) {
                predicates.add(cb.equal(root.get("project").get("id"), projectId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (assigneeId != null) {
                predicates.add(cb.equal(root.get("assignee").get("id"), assigneeId));
            }
            if (priority != null) {
                predicates.add(cb.equal(root.get("priority"), priority));
            }
            if (search != null && !search.isBlank()) {
                String like = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), like),
                        cb.like(cb.lower(root.get("description")), like)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return tasks.findAll(spec, Pagination.of(page, size));
    }

    @Transactional(readOnly = true)
    public Task get(Long id) {
        return tasks.findById(id).orElseThrow(() -> new ResourceNotFoundException("Task", id));
    }

    public Task create(CreateTaskInput input) {
        if (input.projectId() == null) {
            throw new BusinessRuleException("projectId is required");
        }
        Project project = projects.findById(input.projectId())
                .orElseThrow(() -> new ResourceNotFoundException("Project", input.projectId()));
        if (project.getStatus() == ProjectStatus.ARCHIVED) {
            throw new BusinessRuleException(
                    "Project " + project.getId() + " is ARCHIVED; new tasks cannot be added to it");
        }
        AppUser assignee = resolveAssignee(input.assigneeId());
        Task task = new Task(input.title().trim(), ProjectService.trimToNull(input.description()),
                input.priority(), parseDueDate(input.dueDate()), project, assignee);
        return tasks.save(task);
    }

    public Task update(Long id, UpdateTaskInput input) {
        Task task = get(id);
        if (input.title() != null) {
            if (input.title().isBlank()) {
                throw new BusinessRuleException("title must not be blank");
            }
            task.setTitle(input.title().trim());
        }
        if (input.description() != null) {
            task.setDescription(ProjectService.trimToNull(input.description()));
        }
        if (input.priority() != null) {
            task.setPriority(input.priority());
        }
        if (input.dueDate() != null) {
            task.setDueDate(parseDueDate(input.dueDate()));
        }
        if (input.assigneeId() != null) {
            task.setAssignee(resolveAssignee(input.assigneeId()));
        }
        return tasks.save(task);
    }

    public boolean delete(Long id) {
        if (!tasks.existsById(id)) {
            throw new ResourceNotFoundException("Task", id);
        }
        tasks.deleteById(id);
        return true;
    }

    /** Enforces the workflow in {@link TaskStatus}; stamps completedAt when a task reaches DONE. */
    public Task transition(Long id, TaskStatus next) {
        Task task = get(id);
        TaskStatus current = task.getStatus();
        if (current == next) {
            throw new BusinessRuleException("Task " + id + " is already " + next);
        }
        if (!current.canTransitionTo(next)) {
            throw new BusinessRuleException(
                    "Task " + id + " cannot move from " + current + " to " + next
                            + "; move it one workflow step at a time");
        }
        task.setStatus(next);
        task.setCompletedAt(next == TaskStatus.DONE ? Instant.now() : null);
        return tasks.save(task);
    }

    public Task assign(Long id, Long assigneeId) {
        Task task = get(id);
        task.setAssignee(resolveAssignee(assigneeId));
        return tasks.save(task);
    }

    private AppUser resolveAssignee(Long assigneeId) {
        if (assigneeId == null) {
            return null;
        }
        return users.findById(assigneeId).orElseThrow(() -> new ResourceNotFoundException("User", assigneeId));
    }

    static LocalDate parseDueDate(String dueDate) {
        if (dueDate == null || dueDate.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(dueDate.trim());
        } catch (DateTimeParseException ex) {
            throw new BusinessRuleException("dueDate must be an ISO date like 2026-12-31, got: " + dueDate);
        }
    }
}
