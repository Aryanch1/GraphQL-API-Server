package com.aryanmouli.graphqlapi.graphql;

import com.aryanmouli.graphqlapi.graphql.Dtos.ProjectDto;
import com.aryanmouli.graphqlapi.graphql.Dtos.ProjectPageDto;
import com.aryanmouli.graphqlapi.graphql.Inputs.CreateProjectInput;
import com.aryanmouli.graphqlapi.graphql.Inputs.UpdateProjectInput;
import com.aryanmouli.graphqlapi.model.ProjectStatus;
import com.aryanmouli.graphqlapi.service.ProjectService;
import jakarta.validation.Valid;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;
import org.springframework.validation.annotation.Validated;

@Controller
@Validated
public class ProjectController {

    private final ProjectService projects;

    public ProjectController(ProjectService projects) {
        this.projects = projects;
    }

    @QueryMapping
    public ProjectPageDto projects(@Argument ProjectStatus status,
                                   @Argument String search,
                                   @Argument int page,
                                   @Argument int size) {
        return ProjectPageDto.from(projects.list(status, search, page, size));
    }

    @QueryMapping
    public ProjectDto project(@Argument Long id) {
        return ProjectDto.from(projects.get(id));
    }

    @MutationMapping
    public ProjectDto createProject(@Argument @Valid CreateProjectInput input) {
        return ProjectDto.from(projects.create(input));
    }

    @MutationMapping
    public ProjectDto updateProject(@Argument Long id, @Argument @Valid UpdateProjectInput input) {
        return ProjectDto.from(projects.update(id, input));
    }

    @MutationMapping
    public boolean deleteProject(@Argument Long id) {
        return projects.delete(id);
    }
}
