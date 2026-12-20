package com.aryanmouli.graphqlapi.graphql;

import com.aryanmouli.graphqlapi.graphql.Dtos.ProjectDto;
import com.aryanmouli.graphqlapi.graphql.Dtos.TaskDto;
import com.aryanmouli.graphqlapi.graphql.Dtos.UserDto;
import com.aryanmouli.graphqlapi.model.Task;
import com.aryanmouli.graphqlapi.repository.AppUserRepository;
import com.aryanmouli.graphqlapi.repository.ProjectRepository;
import com.aryanmouli.graphqlapi.repository.TaskRepository;
import org.springframework.graphql.data.method.annotation.BatchMapping;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Nested-field resolvers, all batch loaded.
 *
 * Without batching, a query like {@code projects { tasks { assignee } }}
 * would run one SQL query per project and one per task (the classic N+1
 * problem). Each method below receives every parent object at that level of
 * the query and answers with a single repository call, however many parents
 * there are. Spring GraphQL wires these up as DataLoaders automatically.
 */
@Controller
@Transactional(readOnly = true)
public class FieldResolvers {

    private final TaskRepository tasks;
    private final AppUserRepository users;
    private final ProjectRepository projects;

    public FieldResolvers(TaskRepository tasks, AppUserRepository users, ProjectRepository projects) {
        this.tasks = tasks;
        this.users = users;
        this.projects = projects;
    }

    @BatchMapping(typeName = "Project", field = "tasks")
    public Map<ProjectDto, List<TaskDto>> projectTasks(List<ProjectDto> parents) {
        Map<Long, List<TaskDto>> byProject = new HashMap<>();
        List<Long> ids = parents.stream().map(ProjectDto::id).toList();
        for (Task task : tasks.findByProjectIdInOrderByIdAsc(ids)) {
            byProject.computeIfAbsent(task.getProject().getId(), k -> new ArrayList<>())
                    .add(TaskDto.from(task));
        }
        Map<ProjectDto, List<TaskDto>> result = new HashMap<>();
        for (ProjectDto parent : parents) {
            result.put(parent, byProject.getOrDefault(parent.id(), List.of()));
        }
        return result;
    }

    @BatchMapping(typeName = "Project", field = "taskCount")
    public Map<ProjectDto, Integer> projectTaskCount(List<ProjectDto> parents) {
        Map<Long, Integer> counts = new HashMap<>();
        List<Long> ids = parents.stream().map(ProjectDto::id).toList();
        for (Task task : tasks.findByProjectIdInOrderByIdAsc(ids)) {
            counts.merge(task.getProject().getId(), 1, Integer::sum);
        }
        Map<ProjectDto, Integer> result = new HashMap<>();
        for (ProjectDto parent : parents) {
            result.put(parent, counts.getOrDefault(parent.id(), 0));
        }
        return result;
    }

    @BatchMapping(typeName = "Project", field = "owner")
    public Map<ProjectDto, UserDto> projectOwner(List<ProjectDto> parents) {
        Set<Long> ownerIds = parents.stream().map(ProjectDto::ownerId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, UserDto> byId = users.findAllById(ownerIds).stream()
                .collect(Collectors.toMap(u -> u.getId(), UserDto::from));
        Map<ProjectDto, UserDto> result = new HashMap<>();
        for (ProjectDto parent : parents) {
            if (parent.ownerId() != null && byId.containsKey(parent.ownerId())) {
                result.put(parent, byId.get(parent.ownerId()));
            }
        }
        return result;
    }

    @BatchMapping(typeName = "Task", field = "assignee")
    public Map<TaskDto, UserDto> taskAssignee(List<TaskDto> parents) {
        Set<Long> assigneeIds = parents.stream().map(TaskDto::assigneeId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, UserDto> byId = users.findAllById(assigneeIds).stream()
                .collect(Collectors.toMap(u -> u.getId(), UserDto::from));
        Map<TaskDto, UserDto> result = new HashMap<>();
        for (TaskDto parent : parents) {
            if (parent.assigneeId() != null && byId.containsKey(parent.assigneeId())) {
                result.put(parent, byId.get(parent.assigneeId()));
            }
        }
        return result;
    }

    @BatchMapping(typeName = "Task", field = "project")
    public Map<TaskDto, ProjectDto> taskProject(List<TaskDto> parents) {
        Set<Long> projectIds = parents.stream().map(TaskDto::projectId).collect(Collectors.toSet());
        Map<Long, ProjectDto> byId = projects.findAllById(projectIds).stream()
                .collect(Collectors.toMap(p -> p.getId(), ProjectDto::from));
        Map<TaskDto, ProjectDto> result = new HashMap<>();
        for (TaskDto parent : parents) {
            result.put(parent, byId.get(parent.projectId()));
        }
        return result;
    }

    @BatchMapping(typeName = "User", field = "tasks")
    public Map<UserDto, List<TaskDto>> userTasks(List<UserDto> parents) {
        Map<Long, List<TaskDto>> byAssignee = new HashMap<>();
        List<Long> ids = parents.stream().map(UserDto::id).toList();
        for (Task task : tasks.findByAssigneeIdInOrderByIdAsc(ids)) {
            byAssignee.computeIfAbsent(task.getAssignee().getId(), k -> new ArrayList<>())
                    .add(TaskDto.from(task));
        }
        Map<UserDto, List<TaskDto>> result = new HashMap<>();
        for (UserDto parent : parents) {
            result.put(parent, byAssignee.getOrDefault(parent.id(), List.of()));
        }
        return result;
    }

    @BatchMapping(typeName = "User", field = "taskCount")
    public Map<UserDto, Integer> userTaskCount(List<UserDto> parents) {
        Map<Long, Integer> counts = new HashMap<>();
        List<Long> ids = parents.stream().map(UserDto::id).toList();
        for (Task task : tasks.findByAssigneeIdInOrderByIdAsc(ids)) {
            counts.merge(task.getAssignee().getId(), 1, Integer::sum);
        }
        Map<UserDto, Integer> result = new HashMap<>();
        for (UserDto parent : parents) {
            result.put(parent, counts.getOrDefault(parent.id(), 0));
        }
        return result;
    }
}
