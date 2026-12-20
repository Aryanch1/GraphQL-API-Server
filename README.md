# GraphQL API Server

A project and task tracker API built with **Spring Boot GraphQL**, plus a small
**React + TypeScript** client. It shows the parts of GraphQL that matter in real
backend work: a typed schema, filtered and paginated queries, mutations with
validation and domain rules, proper GraphQL errors, and **batch-loaded nested
fields** so deep queries do not turn into N+1 SQL.

Copyright (c) 2026 Aryanmouli Cherupalli

## What it does

- **Projects** with an owner, a status (`ACTIVE`, `ON_HOLD`, `COMPLETED`,
  `ARCHIVED`) and their tasks.
- **Tasks** with status workflow (`TODO` -> `IN_PROGRESS` -> `IN_REVIEW` ->
  `DONE`, with send-back and reopen), priority, due date, project and assignee.
- **Users** who own projects and get assigned tasks.
- **Stats** for a dashboard header: project/task counts, open vs done, overdue.
- Demo data is seeded on first run (4 users, 3 projects, 10 tasks), so the API
  and the client have something real to show immediately.

## Architecture

```
client/                 React + Vite + TypeScript board UI (fetch-based GraphQL)
src/main/java/com/aryanmouli/graphqlapi/
  GraphQlApiApplication.java
  model/                JPA entities + enums (task workflow lives in TaskStatus)
  repository/           Spring Data JPA repositories (specifications for filters)
  service/              Business rules: pagination bounds, archived-project guard,
                        status transitions, duplicate-email check, stats
  graphql/              Controllers (@QueryMapping/@MutationMapping), DTO records,
                        @BatchMapping field resolvers, GraphQL error handlers
  config/               CORS for the dev client, idempotent seed data
src/main/resources/
  graphql/schema.graphqls   The schema, documented inline
  application.properties    H2 in-memory database, GraphiQL enabled
src/test/java/...       GraphQlTester integration tests + unit tests
```

Design choices worth noting:

- **No N+1 queries.** `Project.tasks`, `Project.owner`, `Task.assignee`,
  `Task.project`, `User.tasks` and the `taskCount` fields are all resolved with
  `@BatchMapping` (Spring GraphQL DataLoaders). A query for 50 projects with
  their tasks and assignees runs a constant handful of SQL statements, not one
  per row. Entities deliberately have no task collections to lazy-load.
- **Errors clients can branch on.** Missing rows return classification
  `NOT_FOUND`; validation failures and broken domain rules return
  `BAD_REQUEST` with a human-readable message. Nothing leaks as a stack trace.
- **Validation at the edge.** Mutation inputs are records with Bean Validation
  annotations, checked before the resolver body runs.
- **Pagination everywhere.** List queries take `page` (0-based) and `size`
  (1 to 100) and return `items`, `totalCount`, `totalPages`, `page`, `size`.
- **Real persistence.** Spring Data JPA over H2 in memory for zero-setup runs.
  The mappings use no H2-specific features; point the three `spring.datasource`
  lines at PostgreSQL or MySQL for a persistent deployment.

## Schema overview

```graphql
type Query {
  projects(status: ProjectStatus, search: String, page: Int = 0, size: Int = 20): ProjectPage!
  project(id: ID!): Project
  tasks(projectId: ID, status: TaskStatus, assigneeId: ID, priority: Priority,
        search: String, page: Int = 0, size: Int = 20): TaskPage!
  task(id: ID!): Task
  users: [User!]!
  user(id: ID!): User
  stats: Stats!
}

type Mutation {
  createUser(input: CreateUserInput!): User!
  createProject(input: CreateProjectInput!): Project!
  updateProject(id: ID!, input: UpdateProjectInput!): Project!
  deleteProject(id: ID!): Boolean!          # also deletes the project's tasks
  createTask(input: CreateTaskInput!): Task!
  updateTask(id: ID!, input: UpdateTaskInput!): Task!
  deleteTask(id: ID!): Boolean!
  transitionTaskStatus(id: ID!, status: TaskStatus!): Task!
  assignTask(id: ID!, assigneeId: ID): Task!  # null assigneeId unassigns
}
```

The full schema, with descriptions on every field, is in
[`src/main/resources/graphql/schema.graphqls`](src/main/resources/graphql/schema.graphqls).

## Example query

One request fetches projects, their owners, their tasks and each task's
assignee. The nested levels are batch loaded.

```graphql
{
  projects(size: 2) {
    totalCount
    items {
      id
      name
      status
      taskCount
      owner { name }
      tasks {
        title
        status
        assignee { name }
      }
    }
  }
}
```

Real response from a local run against the seed data (trimmed to one project):

```json
{
  "data": {
    "projects": {
      "totalCount": 3,
      "items": [
        {
          "id": "1",
          "name": "Portfolio Website",
          "status": "ACTIVE",
          "taskCount": 4,
          "owner": { "name": "Aryan Cherupalli" },
          "tasks": [
            { "title": "Design the home page hero", "status": "IN_PROGRESS",
              "assignee": { "name": "Aryan Cherupalli" } },
            { "title": "Write project card copy", "status": "TODO",
              "assignee": { "name": "Sara Kim" } },
            { "title": "Add booking calendar", "status": "IN_REVIEW",
              "assignee": { "name": "Aryan Cherupalli" } },
            { "title": "Fix mobile navigation overlap", "status": "TODO",
              "assignee": { "name": "Marco Ruiz" } }
          ]
        }
      ]
    }
  }
}
```

## Example mutation

```graphql
mutation {
  createTask(input: {
    title: "Write release notes"
    projectId: 1
    assigneeId: 2
    priority: HIGH
    dueDate: "2026-12-24"
  }) {
    id
    title
    status
    priority
    dueDate
    project { name }
    assignee { name }
  }
}
```

```json
{
  "data": {
    "createTask": {
      "id": "11",
      "title": "Write release notes",
      "status": "TODO",
      "priority": "HIGH",
      "dueDate": "2026-12-24",
      "project": { "name": "Portfolio Website" },
      "assignee": { "name": "Priya Nair" }
    }
  }
}
```

## Example error

Skipping workflow steps is rejected with a classified GraphQL error:

```graphql
mutation { transitionTaskStatus(id: 2, status: DONE) { status } }
```

```json
{
  "errors": [
    {
      "message": "Task 2 cannot move from TODO to DONE; move it one workflow step at a time",
      "path": ["transitionTaskStatus"],
      "extensions": { "classification": "BAD_REQUEST" }
    }
  ],
  "data": null
}
```

## How to run

Requirements: Java 17+ and Maven 3.9+ for the server; Node 18+ for the client.

### Server

```bash
mvn spring-boot:run
# GraphQL endpoint:  POST http://localhost:8080/graphql
# GraphiQL IDE:      http://localhost:8080/graphiql
```

Or build a jar:

```bash
mvn package
java -jar target/graphql-api-server-1.0.0.jar
```

Quick check from a terminal:

```bash
curl -X POST http://localhost:8080/graphql \
  -H 'Content-Type: application/json' \
  -d '{"query":"{ stats { totalProjects totalTasks openTasks doneTasks overdueTasks totalUsers } }"}'
# {"data":{"stats":{"totalProjects":3,"totalTasks":10,"openTasks":9,"doneTasks":1,"overdueTasks":1,"totalUsers":4}}}
```

### Client

```bash
cd client
npm install
npm run dev
# http://localhost:5173  (proxies /graphql to the server on :8080)
```

The client shows board stats, status filters, task cards with only the legal
workflow moves as buttons, and forms to add tasks and projects. To point it at
a different server, set `VITE_GRAPHQL_URL` before `npm run dev` or
`npm run build`.

## Tests

```bash
mvn test
```

34 tests, all passing:

- **30 GraphQlTester integration tests** against the real schema, resolvers and
  JPA/H2 database: paginated/filtered/searched lists, nested owner/tasks/
  assignee resolution, batch loading across many parents, stats, every
  mutation, and the error paths (not found, blank name, invalid email,
  duplicate email, archived project, bad due date, illegal status transition,
  unknown field).
- **3 unit tests** for the task workflow transition rules.
- **1 seed test** proving demo data loads once and re-running the seeder never
  duplicates rows.

Client check:

```bash
cd client && npm run build   # strict TypeScript + Vite production build
```

## Tech stack

- Java 17, Spring Boot 3.3.5 (Spring GraphQL 1.3, Spring Data JPA, Hibernate)
- H2 in-memory database (swap-ready for PostgreSQL/MySQL)
- Bean Validation, JUnit 5, GraphQlTester
- React 18, TypeScript (strict), Vite 5, plain `fetch` GraphQL client

## License

MIT License. Copyright (c) 2026 Aryanmouli Cherupalli. See [LICENSE](LICENSE).
