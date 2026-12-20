package com.aryanmouli.graphqlapi.service;

import com.aryanmouli.graphqlapi.graphql.Inputs.CreateProjectInput;
import com.aryanmouli.graphqlapi.graphql.Inputs.UpdateProjectInput;
import com.aryanmouli.graphqlapi.model.AppUser;
import com.aryanmouli.graphqlapi.model.Project;
import com.aryanmouli.graphqlapi.model.ProjectStatus;
import com.aryanmouli.graphqlapi.repository.AppUserRepository;
import com.aryanmouli.graphqlapi.repository.ProjectRepository;
import com.aryanmouli.graphqlapi.repository.TaskRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class ProjectService {

    private final ProjectRepository projects;
    private final TaskRepository tasks;
    private final AppUserRepository users;

    public ProjectService(ProjectRepository projects, TaskRepository tasks, AppUserRepository users) {
        this.projects = projects;
        this.tasks = tasks;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public Page<Project> list(ProjectStatus status, String search, int page, int size) {
        Specification<Project> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (search != null && !search.isBlank()) {
                String like = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), like),
                        cb.like(cb.lower(root.get("description")), like)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return projects.findAll(spec, Pagination.of(page, size));
    }

    @Transactional(readOnly = true)
    public Project get(Long id) {
        return projects.findById(id).orElseThrow(() -> new ResourceNotFoundException("Project", id));
    }

    public Project create(CreateProjectInput input) {
        AppUser owner = resolveOwner(input.ownerId());
        return projects.save(new Project(input.name().trim(), trimToNull(input.description()),
                input.status(), owner));
    }

    public Project update(Long id, UpdateProjectInput input) {
        Project project = get(id);
        if (input.name() != null) {
            if (input.name().isBlank()) {
                throw new BusinessRuleException("name must not be blank");
            }
            project.setName(input.name().trim());
        }
        if (input.description() != null) {
            project.setDescription(trimToNull(input.description()));
        }
        if (input.status() != null) {
            project.setStatus(input.status());
        }
        if (input.ownerId() != null) {
            project.setOwner(resolveOwner(input.ownerId()));
        }
        return projects.save(project);
    }

    /** Deletes the project together with its tasks, in one transaction. */
    public boolean delete(Long id) {
        if (!projects.existsById(id)) {
            throw new ResourceNotFoundException("Project", id);
        }
        tasks.deleteByProjectId(id);
        projects.deleteById(id);
        return true;
    }

    private AppUser resolveOwner(Long ownerId) {
        if (ownerId == null) {
            return null;
        }
        return users.findById(ownerId).orElseThrow(() -> new ResourceNotFoundException("User", ownerId));
    }

    static String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
