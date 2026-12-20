package com.aryanmouli.graphqlapi.service;

import com.aryanmouli.graphqlapi.graphql.Dtos.StatsDto;
import com.aryanmouli.graphqlapi.model.TaskStatus;
import com.aryanmouli.graphqlapi.repository.AppUserRepository;
import com.aryanmouli.graphqlapi.repository.ProjectRepository;
import com.aryanmouli.graphqlapi.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@Transactional(readOnly = true)
public class StatsService {

    private final ProjectRepository projects;
    private final TaskRepository tasks;
    private final AppUserRepository users;

    public StatsService(ProjectRepository projects, TaskRepository tasks, AppUserRepository users) {
        this.projects = projects;
        this.tasks = tasks;
        this.users = users;
    }

    public StatsDto stats() {
        return new StatsDto(
                projects.count(),
                tasks.count(),
                tasks.countByStatusNot(TaskStatus.DONE),
                tasks.countByStatus(TaskStatus.DONE),
                tasks.countOverdue(LocalDate.now(), TaskStatus.DONE),
                users.count());
    }
}
