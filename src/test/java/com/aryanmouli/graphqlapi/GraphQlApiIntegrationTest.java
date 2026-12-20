package com.aryanmouli.graphqlapi;

import com.aryanmouli.graphqlapi.model.AppUser;
import com.aryanmouli.graphqlapi.model.Priority;
import com.aryanmouli.graphqlapi.model.Project;
import com.aryanmouli.graphqlapi.model.ProjectStatus;
import com.aryanmouli.graphqlapi.model.Task;
import com.aryanmouli.graphqlapi.model.TaskStatus;
import com.aryanmouli.graphqlapi.repository.AppUserRepository;
import com.aryanmouli.graphqlapi.repository.ProjectRepository;
import com.aryanmouli.graphqlapi.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.graphql.tester.AutoConfigureGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.test.tester.GraphQlTester;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Full-stack GraphQL tests: real schema, real resolvers, real JPA/H2.
 * Fixtures are rebuilt before every test so counts are exact.
 */
@SpringBootTest
@AutoConfigureGraphQlTester
class GraphQlApiIntegrationTest {

    @Autowired
    GraphQlTester graphQl;

    @Autowired
    AppUserRepository users;

    @Autowired
    ProjectRepository projects;

    @Autowired
    TaskRepository tasks;

    AppUser aryan;
    AppUser priya;
    Project website;
    Project mobile;
    Project archived;
    Task hero;
    Task copy;
    Task screenshots;

    @BeforeEach
    void setUp() {
        tasks.deleteAll();
        projects.deleteAll();
        users.deleteAll();

        aryan = users.save(new AppUser("Aryan Cherupalli", "aryan@example.com"));
        priya = users.save(new AppUser("Priya Nair", "priya@example.com"));

        website = projects.save(new Project("Portfolio Website", "Personal portfolio site",
                ProjectStatus.ACTIVE, aryan));
        mobile = projects.save(new Project("Mobile App Launch", "Ship to the stores",
                ProjectStatus.ON_HOLD, priya));
        archived = projects.save(new Project("Old Landing Page", "Retired",
                ProjectStatus.ARCHIVED, aryan));

        hero = saveTask("Design the home page hero", Priority.HIGH, website, aryan, TaskStatus.IN_PROGRESS);
        copy = saveTask("Write project card copy", Priority.MEDIUM, website, priya, TaskStatus.TODO);
        screenshots = saveTask("Prepare store screenshots", Priority.HIGH, mobile, priya, TaskStatus.TODO);
        saveTask("Beta test with five users", Priority.LOW, mobile, null, TaskStatus.DONE);
    }

    private Task saveTask(String title, Priority priority, Project project, AppUser assignee, TaskStatus status) {
        Task task = new Task(title, null, priority, LocalDate.now().plusDays(3), project, assignee);
        task.setStatus(status);
        return tasks.save(task);
    }

    // ---------- Queries: projects ----------

    @Test
    void projectsAreListedWithPaginationMetadata() {
        graphQl.document("{ projects(page: 0, size: 2) { totalCount totalPages page size items { name } } }")
                .execute()
                .path("projects.totalCount").entity(Integer.class).isEqualTo(3)
                .path("projects.totalPages").entity(Integer.class).isEqualTo(2)
                .path("projects.items[*].name").entityList(String.class)
                .containsExactly("Portfolio Website", "Mobile App Launch");
    }

    @Test
    void projectsCanBeFilteredByStatus() {
        graphQl.document("{ projects(status: ARCHIVED) { items { name status } } }")
                .execute()
                .path("projects.items[*].name").entityList(String.class)
                .containsExactly("Old Landing Page");
    }

    @Test
    void projectsCanBeSearchedByText() {
        graphQl.document("{ projects(search: \"mobile\") { items { name } } }")
                .execute()
                .path("projects.items[*].name").entityList(String.class)
                .containsExactly("Mobile App Launch");
    }

    @Test
    void projectByIdResolvesNestedOwnerAndTasks() {
        graphQl.document("{ project(id: " + website.getId() + ") { name owner { name } taskCount tasks { title assignee { name } } } }")
                .execute()
                .path("project.name").entity(String.class).isEqualTo("Portfolio Website")
                .path("project.owner.name").entity(String.class).isEqualTo("Aryan Cherupalli")
                .path("project.taskCount").entity(Integer.class).isEqualTo(2)
                .path("project.tasks[*].title").entityList(String.class)
                .containsExactly("Design the home page hero", "Write project card copy")
                .path("project.tasks[0].assignee.name").entity(String.class).isEqualTo("Aryan Cherupalli");
    }

    @Test
    void missingProjectReturnsNotFoundError() {
        graphQl.document("{ project(id: 999999) { name } }")
                .execute()
                .errors()
                .expect(error -> "NOT_FOUND".equals(String.valueOf(error.getErrorType())))
                .expect(error -> error.getMessage().contains("Project not found"));
    }

    @Test
    void invalidPaginationIsRejected() {
        graphQl.document("{ projects(page: 0, size: 500) { totalCount } }")
                .execute()
                .errors()
                .expect(error -> "BAD_REQUEST".equals(String.valueOf(error.getErrorType())))
                .expect(error -> error.getMessage().contains("size must be between 1 and 100"));
    }

    // ---------- Queries: tasks ----------

    @Test
    void tasksCanBeFilteredByProjectAndStatus() {
        graphQl.document("{ tasks(projectId: " + website.getId() + ", status: TODO) { items { title } } }")
                .execute()
                .path("tasks.items[*].title").entityList(String.class)
                .containsExactly("Write project card copy");
    }

    @Test
    void tasksCanBeFilteredByAssigneePriorityAndSearch() {
        graphQl.document("{ tasks(assigneeId: " + priya.getId() + ", priority: HIGH) { items { title } } }")
                .execute()
                .path("tasks.items[*].title").entityList(String.class)
                .containsExactly("Prepare store screenshots");

        graphQl.document("{ tasks(search: \"hero\") { items { title } } }")
                .execute()
                .path("tasks.items[*].title").entityList(String.class)
                .containsExactly("Design the home page hero");
    }

    @Test
    void taskByIdResolvesNestedProjectAndAssignee() {
        graphQl.document("{ task(id: " + hero.getId() + ") { title status project { name } assignee { email } } }")
                .execute()
                .path("task.title").entity(String.class).isEqualTo("Design the home page hero")
                .path("task.status").entity(String.class).isEqualTo("IN_PROGRESS")
                .path("task.project.name").entity(String.class).isEqualTo("Portfolio Website")
                .path("task.assignee.email").entity(String.class).isEqualTo("aryan@example.com");
    }

    @Test
    void unassignedTaskHasNullAssignee() {
        Long unassignedId = tasks.findAll().stream()
                .filter(t -> t.getAssignee() == null).findFirst().orElseThrow().getId();
        graphQl.document("{ task(id: " + unassignedId + ") { title assignee { name } } }")
                .execute()
                .path("task.assignee").valueIsNull();
    }

    @Test
    void batchLoadedNestedFieldsWorkAcrossManyParents() {
        // One query, many parents at two levels: projects -> tasks -> assignee.
        // This is the shape that produces N+1 queries without @BatchMapping.
        graphQl.document("{ projects(size: 10) { items { name tasks { title assignee { name } } } } }")
                .execute()
                .path("projects.items[0].tasks[*].title").entityList(String.class).hasSize(2)
                .path("projects.items[1].tasks[*].title").entityList(String.class).hasSize(2)
                .path("projects.items[2].tasks[*].title").entityList(String.class).hasSize(0)
                .path("projects.items[1].tasks[0].assignee.name").entity(String.class).isEqualTo("Priya Nair");
    }

    @Test
    void usersListResolvesTheirTasks() {
        graphQl.document("{ users { name taskCount tasks { title } } }")
                .execute()
                .path("users[*].name").entityList(String.class)
                .containsExactly("Aryan Cherupalli", "Priya Nair")
                .path("users[1].taskCount").entity(Integer.class).isEqualTo(2)
                .path("users[1].tasks[*].title").entityList(String.class)
                .containsExactly("Write project card copy", "Prepare store screenshots");
    }

    @Test
    void statsSummarizeTheBoard() {
        graphQl.document("{ stats { totalProjects totalTasks openTasks doneTasks totalUsers } }")
                .execute()
                .path("stats.totalProjects").entity(Integer.class).isEqualTo(3)
                .path("stats.totalTasks").entity(Integer.class).isEqualTo(4)
                .path("stats.openTasks").entity(Integer.class).isEqualTo(3)
                .path("stats.doneTasks").entity(Integer.class).isEqualTo(1)
                .path("stats.totalUsers").entity(Integer.class).isEqualTo(2);
    }

    // ---------- Mutations: projects and users ----------

    @Test
    void createProjectPersistsAndReturnsIt() {
        graphQl.document("""
                        mutation {
                          createProject(input: { name: "New Dashboard", description: "Charts", ownerId: %d }) {
                            id name status owner { name }
                          }
                        }
                        """.formatted(aryan.getId()))
                .execute()
                .path("createProject.name").entity(String.class).isEqualTo("New Dashboard")
                .path("createProject.status").entity(String.class).isEqualTo("ACTIVE")
                .path("createProject.owner.name").entity(String.class).isEqualTo("Aryan Cherupalli");
        assertThat(projects.count()).isEqualTo(4);
    }

    @Test
    void createProjectWithBlankNameFailsValidation() {
        graphQl.document("mutation { createProject(input: { name: \"  \" }) { id } }")
                .execute()
                .errors()
                .expect(error -> "BAD_REQUEST".equals(String.valueOf(error.getErrorType())))
                .expect(error -> error.getMessage().contains("name"));
        assertThat(projects.count()).isEqualTo(3);
    }

    @Test
    void updateProjectChangesOnlyGivenFields() {
        graphQl.document("mutation { updateProject(id: " + mobile.getId()
                        + ", input: { status: ACTIVE }) { name status description } }")
                .execute()
                .path("updateProject.status").entity(String.class).isEqualTo("ACTIVE")
                .path("updateProject.name").entity(String.class).isEqualTo("Mobile App Launch")
                .path("updateProject.description").entity(String.class).isEqualTo("Ship to the stores");
    }

    @Test
    void deleteProjectAlsoDeletesItsTasks() {
        graphQl.document("mutation { deleteProject(id: " + website.getId() + ") }")
                .execute()
                .path("deleteProject").entity(Boolean.class).isEqualTo(true);
        assertThat(projects.existsById(website.getId())).isFalse();
        assertThat(tasks.findByProjectIdInOrderByIdAsc(java.util.List.of(website.getId()))).isEmpty();
        assertThat(tasks.count()).isEqualTo(2);
    }

    @Test
    void createUserRejectsDuplicateEmail() {
        graphQl.document("mutation { createUser(input: { name: \"Copy\", email: \"ARYAN@example.com\" }) { id } }")
                .execute()
                .errors()
                .expect(error -> "BAD_REQUEST".equals(String.valueOf(error.getErrorType())))
                .expect(error -> error.getMessage().contains("already exists"));
    }

    @Test
    void createUserRejectsInvalidEmail() {
        graphQl.document("mutation { createUser(input: { name: \"Bad\", email: \"not-an-email\" }) { id } }")
                .execute()
                .errors()
                .expect(error -> "BAD_REQUEST".equals(String.valueOf(error.getErrorType())))
                .expect(error -> error.getMessage().contains("email"));
    }

    // ---------- Mutations: tasks ----------

    @Test
    void createTaskPersistsWithDefaults() {
        graphQl.document("""
                        mutation {
                          createTask(input: { title: "Ship it", projectId: %d, assigneeId: %d, dueDate: "2026-12-31" }) {
                            title status priority dueDate project { name } assignee { name }
                          }
                        }
                        """.formatted(mobile.getId(), priya.getId()))
                .execute()
                .path("createTask.status").entity(String.class).isEqualTo("TODO")
                .path("createTask.priority").entity(String.class).isEqualTo("MEDIUM")
                .path("createTask.dueDate").entity(String.class).isEqualTo("2026-12-31")
                .path("createTask.project.name").entity(String.class).isEqualTo("Mobile App Launch")
                .path("createTask.assignee.name").entity(String.class).isEqualTo("Priya Nair");
    }

    @Test
    void createTaskForMissingProjectReturnsNotFound() {
        graphQl.document("mutation { createTask(input: { title: \"Orphan\", projectId: 999999 }) { id } }")
                .execute()
                .errors()
                .expect(error -> "NOT_FOUND".equals(String.valueOf(error.getErrorType())));
    }

    @Test
    void createTaskOnArchivedProjectIsRejected() {
        graphQl.document("mutation { createTask(input: { title: \"Too late\", projectId: "
                        + archived.getId() + " }) { id } }")
                .execute()
                .errors()
                .expect(error -> "BAD_REQUEST".equals(String.valueOf(error.getErrorType())))
                .expect(error -> error.getMessage().contains("ARCHIVED"));
    }

    @Test
    void createTaskWithBadDueDateIsRejected() {
        graphQl.document("mutation { createTask(input: { title: \"Bad date\", projectId: "
                        + website.getId() + ", dueDate: \"31-12-2026\" }) { id } }")
                .execute()
                .errors()
                .expect(error -> error.getMessage().contains("dueDate must be an ISO date"));
    }

    @Test
    void updateTaskChangesTitleAndPriority() {
        graphQl.document("mutation { updateTask(id: " + copy.getId()
                        + ", input: { title: \"Write final card copy\", priority: URGENT }) { title priority status } }")
                .execute()
                .path("updateTask.title").entity(String.class).isEqualTo("Write final card copy")
                .path("updateTask.priority").entity(String.class).isEqualTo("URGENT")
                .path("updateTask.status").entity(String.class).isEqualTo("TODO");
    }

    @Test
    void deleteTaskRemovesIt() {
        graphQl.document("mutation { deleteTask(id: " + screenshots.getId() + ") }")
                .execute()
                .path("deleteTask").entity(Boolean.class).isEqualTo(true);
        assertThat(tasks.existsById(screenshots.getId())).isFalse();
    }

    @Test
    void validStatusTransitionStampsCompletion() {
        // IN_PROGRESS -> IN_REVIEW -> DONE
        graphQl.document("mutation { transitionTaskStatus(id: " + hero.getId()
                        + ", status: IN_REVIEW) { status completedAt } }")
                .execute()
                .path("transitionTaskStatus.status").entity(String.class).isEqualTo("IN_REVIEW")
                .path("transitionTaskStatus.completedAt").valueIsNull();

        graphQl.document("mutation { transitionTaskStatus(id: " + hero.getId()
                        + ", status: DONE) { status completedAt } }")
                .execute()
                .path("transitionTaskStatus.status").entity(String.class).isEqualTo("DONE")
                .path("transitionTaskStatus.completedAt").entity(String.class)
                .satisfies(value -> assertThat(value).isNotBlank());
    }

    @Test
    void skippingWorkflowStepsIsRejected() {
        graphQl.document("mutation { transitionTaskStatus(id: " + copy.getId() + ", status: DONE) { status } }")
                .execute()
                .errors()
                .expect(error -> "BAD_REQUEST".equals(String.valueOf(error.getErrorType())))
                .expect(error -> error.getMessage().contains("cannot move from TODO to DONE"));
        assertThat(tasks.findById(copy.getId()).orElseThrow().getStatus()).isEqualTo(TaskStatus.TODO);
    }

    @Test
    void assignAndUnassignTask() {
        graphQl.document("mutation { assignTask(id: " + copy.getId() + ", assigneeId: " + aryan.getId()
                        + ") { assignee { name } } }")
                .execute()
                .path("assignTask.assignee.name").entity(String.class).isEqualTo("Aryan Cherupalli");

        graphQl.document("mutation { assignTask(id: " + copy.getId() + ") { assignee { name } } }")
                .execute()
                .path("assignTask.assignee").valueIsNull();
    }

    @Test
    void assignTaskToMissingUserReturnsNotFound() {
        graphQl.document("mutation { assignTask(id: " + copy.getId() + ", assigneeId: 999999) { id } }")
                .execute()
                .errors()
                .expect(error -> "NOT_FOUND".equals(String.valueOf(error.getErrorType())));
    }

    @Test
    void unknownFieldIsAValidationErrorNotAServerError() {
        graphQl.document("{ projects { items { nonsense } } }")
                .execute()
                .errors()
                .expect(error -> error.getMessage().contains("nonsense"));
    }
}
