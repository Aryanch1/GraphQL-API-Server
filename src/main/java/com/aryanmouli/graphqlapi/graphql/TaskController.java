package com.aryanmouli.graphqlapi.graphql;

import com.aryanmouli.graphqlapi.graphql.Dtos.TaskDto;
import com.aryanmouli.graphqlapi.graphql.Dtos.TaskPageDto;
import com.aryanmouli.graphqlapi.graphql.Inputs.CreateTaskInput;
import com.aryanmouli.graphqlapi.graphql.Inputs.UpdateTaskInput;
import com.aryanmouli.graphqlapi.model.Priority;
import com.aryanmouli.graphqlapi.model.TaskStatus;
import com.aryanmouli.graphqlapi.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;
import org.springframework.validation.annotation.Validated;

@Controller
@Validated
public class TaskController {

    private final TaskService tasks;

    public TaskController(TaskService tasks) {
        this.tasks = tasks;
    }

    @QueryMapping
    public TaskPageDto tasks(@Argument Long projectId,
                             @Argument TaskStatus status,
                             @Argument Long assigneeId,
                             @Argument Priority priority,
                             @Argument String search,
                             @Argument int page,
                             @Argument int size) {
        return TaskPageDto.from(tasks.list(projectId, status, assigneeId, priority, search, page, size));
    }

    @QueryMapping
    public TaskDto task(@Argument Long id) {
        return TaskDto.from(tasks.get(id));
    }

    @MutationMapping
    public TaskDto createTask(@Argument @Valid CreateTaskInput input) {
        return TaskDto.from(tasks.create(input));
    }

    @MutationMapping
    public TaskDto updateTask(@Argument Long id, @Argument @Valid UpdateTaskInput input) {
        return TaskDto.from(tasks.update(id, input));
    }

    @MutationMapping
    public boolean deleteTask(@Argument Long id) {
        return tasks.delete(id);
    }

    @MutationMapping
    public TaskDto transitionTaskStatus(@Argument Long id, @Argument TaskStatus status) {
        return TaskDto.from(tasks.transition(id, status));
    }

    @MutationMapping
    public TaskDto assignTask(@Argument Long id, @Argument Long assigneeId) {
        return TaskDto.from(tasks.assign(id, assigneeId));
    }
}
