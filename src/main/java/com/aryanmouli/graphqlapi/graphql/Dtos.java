package com.aryanmouli.graphqlapi.graphql;

import com.aryanmouli.graphqlapi.model.AppUser;
import com.aryanmouli.graphqlapi.model.Priority;
import com.aryanmouli.graphqlapi.model.Project;
import com.aryanmouli.graphqlapi.model.ProjectStatus;
import com.aryanmouli.graphqlapi.model.Task;
import com.aryanmouli.graphqlapi.model.TaskStatus;
import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Wire shapes returned to GraphQL. Timestamps are ISO-8601 strings so the
 * schema needs no custom scalars. The *Id components are internal: they are
 * not in the schema, they exist so batch loaders know which row to fetch
 * without touching lazy JPA associations.
 */
public final class Dtos {

    private Dtos() {
    }

    public record UserDto(Long id, String name, String email) {
        public static UserDto from(AppUser user) {
            return new UserDto(user.getId(), user.getName(), user.getEmail());
        }
    }

    public record ProjectDto(Long id, String name, String description, ProjectStatus status,
                             Long ownerId, String createdAt) {
        public static ProjectDto from(Project project) {
            Long ownerId = project.getOwner() == null ? null : project.getOwner().getId();
            return new ProjectDto(project.getId(), project.getName(), project.getDescription(),
                    project.getStatus(), ownerId, String.valueOf(project.getCreatedAt()));
        }
    }

    public record TaskDto(Long id, String title, String description, TaskStatus status, Priority priority,
                          String dueDate, Long projectId, Long assigneeId,
                          String createdAt, String updatedAt, String completedAt) {
        public static TaskDto from(Task task) {
            return new TaskDto(
                    task.getId(), task.getTitle(), task.getDescription(), task.getStatus(), task.getPriority(),
                    task.getDueDate() == null ? null : task.getDueDate().toString(),
                    task.getProject().getId(),
                    task.getAssignee() == null ? null : task.getAssignee().getId(),
                    String.valueOf(task.getCreatedAt()),
                    String.valueOf(task.getUpdatedAt()),
                    task.getCompletedAt() == null ? null : task.getCompletedAt().toString());
        }
    }

    public record ProjectPageDto(List<ProjectDto> items, long totalCount, int page, int size, int totalPages) {
        public static ProjectPageDto from(Page<Project> page) {
            return new ProjectPageDto(page.getContent().stream().map(ProjectDto::from).toList(),
                    page.getTotalElements(), page.getNumber(), page.getSize(), page.getTotalPages());
        }
    }

    public record TaskPageDto(List<TaskDto> items, long totalCount, int page, int size, int totalPages) {
        public static TaskPageDto from(Page<Task> page) {
            return new TaskPageDto(page.getContent().stream().map(TaskDto::from).toList(),
                    page.getTotalElements(), page.getNumber(), page.getSize(), page.getTotalPages());
        }
    }

    public record StatsDto(long totalProjects, long totalTasks, long openTasks,
                           long doneTasks, long overdueTasks, long totalUsers) {
    }
}
