package com.aryanmouli.graphqlapi.graphql;

import com.aryanmouli.graphqlapi.model.Priority;
import com.aryanmouli.graphqlapi.model.ProjectStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Mutation inputs. Bean Validation annotations run before the resolver body
 * (controllers are @Validated and arguments are @Valid), and violations are
 * turned into BAD_REQUEST GraphQL errors by GraphQlErrorHandlers.
 */
public final class Inputs {

    private Inputs() {
    }

    public record CreateUserInput(
            @NotBlank(message = "name must not be blank") @Size(max = 120) String name,
            @NotBlank(message = "email must not be blank") @Email(message = "email must be a valid email address")
            @Size(max = 200) String email) {
    }

    public record CreateProjectInput(
            @NotBlank(message = "name must not be blank") @Size(max = 160) String name,
            @Size(max = 2000) String description,
            ProjectStatus status,
            Long ownerId) {
    }

    public record UpdateProjectInput(
            @Size(max = 160) String name,
            @Size(max = 2000) String description,
            ProjectStatus status,
            Long ownerId) {
    }

    public record CreateTaskInput(
            @NotBlank(message = "title must not be blank") @Size(max = 200) String title,
            @Size(max = 2000) String description,
            Priority priority,
            String dueDate,
            Long projectId,
            Long assigneeId) {
    }

    public record UpdateTaskInput(
            @Size(max = 200) String title,
            @Size(max = 2000) String description,
            Priority priority,
            String dueDate,
            Long assigneeId) {
    }
}
