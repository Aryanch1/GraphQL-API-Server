package com.aryanmouli.graphqlapi;

import com.aryanmouli.graphqlapi.config.SeedData;
import com.aryanmouli.graphqlapi.repository.AppUserRepository;
import com.aryanmouli.graphqlapi.repository.ProjectRepository;
import com.aryanmouli.graphqlapi.repository.TaskRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class SeedDataTest {

    @Autowired
    SeedData seedData;

    @Autowired
    AppUserRepository users;

    @Autowired
    ProjectRepository projects;

    @Autowired
    TaskRepository tasks;

    @Test
    void seedDataIsPresentAndIdempotent() {
        long userCount = users.count();
        long projectCount = projects.count();
        long taskCount = tasks.count();
        assertThat(userCount).isPositive();
        assertThat(projectCount).isPositive();
        assertThat(taskCount).isPositive();

        seedData.run();
        seedData.run();

        assertThat(users.count()).isEqualTo(userCount);
        assertThat(projects.count()).isEqualTo(projectCount);
        assertThat(tasks.count()).isEqualTo(taskCount);
    }
}
