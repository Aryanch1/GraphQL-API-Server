// Minimal GraphQL client over fetch. No client library needed for an API
// this size: one POST with { query, variables }, errors surfaced as thrown
// Error objects carrying the server's message.

export type TaskStatus = 'TODO' | 'IN_PROGRESS' | 'IN_REVIEW' | 'DONE';
export type Priority = 'LOW' | 'MEDIUM' | 'HIGH' | 'URGENT';
export type ProjectStatus = 'ACTIVE' | 'ON_HOLD' | 'COMPLETED' | 'ARCHIVED';

export interface User {
  id: string;
  name: string;
  email: string;
}

export interface Project {
  id: string;
  name: string;
  description: string | null;
  status: ProjectStatus;
  taskCount: number;
  owner: User | null;
}

export interface Task {
  id: string;
  title: string;
  description: string | null;
  status: TaskStatus;
  priority: Priority;
  dueDate: string | null;
  project: { id: string; name: string };
  assignee: User | null;
}

export interface Stats {
  totalProjects: number;
  totalTasks: number;
  openTasks: number;
  doneTasks: number;
  overdueTasks: number;
  totalUsers: number;
}

interface GraphQlResponse<T> {
  data?: T;
  errors?: Array<{ message: string; extensions?: { classification?: string } }>;
}

const ENDPOINT = import.meta.env.VITE_GRAPHQL_URL ?? '/graphql';

export async function gql<T>(query: string, variables?: Record<string, unknown>): Promise<T> {
  const response = await fetch(ENDPOINT, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ query, variables }),
  });
  if (!response.ok) {
    throw new Error(`GraphQL request failed with HTTP ${response.status}. Is the server running on port 8080?`);
  }
  const payload = (await response.json()) as GraphQlResponse<T>;
  if (payload.errors && payload.errors.length > 0) {
    throw new Error(payload.errors.map((e) => e.message).join('; '));
  }
  if (!payload.data) {
    throw new Error('GraphQL response contained no data.');
  }
  return payload.data;
}

export const BOARD_QUERY = /* GraphQL */ `
  query Board($status: TaskStatus) {
    stats {
      totalProjects
      totalTasks
      openTasks
      doneTasks
      overdueTasks
      totalUsers
    }
    projects(size: 50) {
      items {
        id
        name
        description
        status
        taskCount
        owner {
          id
          name
          email
        }
      }
    }
    tasks(status: $status, size: 100) {
      items {
        id
        title
        description
        status
        priority
        dueDate
        project {
          id
          name
        }
        assignee {
          id
          name
          email
        }
      }
    }
    users {
      id
      name
      email
    }
  }
`;

export const CREATE_TASK = /* GraphQL */ `
  mutation CreateTask($input: CreateTaskInput!) {
    createTask(input: $input) {
      id
      title
      status
    }
  }
`;

export const CREATE_PROJECT = /* GraphQL */ `
  mutation CreateProject($input: CreateProjectInput!) {
    createProject(input: $input) {
      id
      name
    }
  }
`;

export const TRANSITION_TASK = /* GraphQL */ `
  mutation TransitionTask($id: ID!, $status: TaskStatus!) {
    transitionTaskStatus(id: $id, status: $status) {
      id
      status
      completedAt
    }
  }
`;

/** Mirrors the server workflow so the UI only offers legal moves. */
export const NEXT_STATUSES: Record<TaskStatus, TaskStatus[]> = {
  TODO: ['IN_PROGRESS'],
  IN_PROGRESS: ['IN_REVIEW', 'TODO'],
  IN_REVIEW: ['DONE', 'IN_PROGRESS'],
  DONE: ['IN_PROGRESS'],
};
