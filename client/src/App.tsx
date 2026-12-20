import { useCallback, useEffect, useState } from 'react';
import {
  BOARD_QUERY,
  CREATE_PROJECT,
  CREATE_TASK,
  NEXT_STATUSES,
  TRANSITION_TASK,
  gql,
  type Priority,
  type Project,
  type Stats,
  type Task,
  type TaskStatus,
  type User,
} from './graphql';

interface BoardData {
  stats: Stats;
  projects: { items: Project[] };
  tasks: { items: Task[] };
  users: User[];
}

const STATUS_LABELS: Record<TaskStatus, string> = {
  TODO: 'To do',
  IN_PROGRESS: 'In progress',
  IN_REVIEW: 'In review',
  DONE: 'Done',
};

const FILTERS: Array<{ label: string; value: TaskStatus | null }> = [
  { label: 'All tasks', value: null },
  { label: 'To do', value: 'TODO' },
  { label: 'In progress', value: 'IN_PROGRESS' },
  { label: 'In review', value: 'IN_REVIEW' },
  { label: 'Done', value: 'DONE' },
];

export default function App() {
  const [board, setBoard] = useState<BoardData | null>(null);
  const [filter, setFilter] = useState<TaskStatus | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [taskTitle, setTaskTitle] = useState('');
  const [taskProjectId, setTaskProjectId] = useState('');
  const [taskAssigneeId, setTaskAssigneeId] = useState('');
  const [taskPriority, setTaskPriority] = useState<Priority>('MEDIUM');
  const [projectName, setProjectName] = useState('');

  const load = useCallback(async (status: TaskStatus | null) => {
    try {
      const data = await gql<BoardData>(BOARD_QUERY, { status });
      setBoard(data);
      setError(null);
      setTaskProjectId((current) => current || data.projects.items[0]?.id || '');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not reach the GraphQL server.');
    }
  }, []);

  useEffect(() => {
    void load(filter);
  }, [filter, load]);

  async function run(action: () => Promise<unknown>) {
    setBusy(true);
    try {
      await action();
      await load(filter);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Something went wrong.');
    } finally {
      setBusy(false);
    }
  }

  const stats = board?.stats;

  return (
    <main className="page">
      <header className="hero">
        <p className="eyebrow">Spring Boot GraphQL</p>
        <h1>Task Tracker</h1>
        <p className="subtitle">
          Projects, tasks and assignees served from one GraphQL schema, with batch-loaded
          nested fields so the board never triggers N+1 queries.
        </p>
        {stats && (
          <dl className="stats">
            <div><dt>Projects</dt><dd>{stats.totalProjects}</dd></div>
            <div><dt>Open tasks</dt><dd>{stats.openTasks}</dd></div>
            <div><dt>Done</dt><dd>{stats.doneTasks}</dd></div>
            <div><dt>Overdue</dt><dd>{stats.overdueTasks}</dd></div>
            <div><dt>People</dt><dd>{stats.totalUsers}</dd></div>
          </dl>
        )}
      </header>

      {error && (
        <div className="error" role="alert">
          <strong>Could not load the board.</strong> {error}
          <button type="button" onClick={() => void load(filter)}>Retry</button>
        </div>
      )}

      <section className="grid">
        <div className="column">
          <div className="filters" role="tablist" aria-label="Filter tasks by status">
            {FILTERS.map((f) => (
              <button
                key={f.label}
                type="button"
                role="tab"
                aria-selected={filter === f.value}
                className={filter === f.value ? 'chip active' : 'chip'}
                onClick={() => setFilter(f.value)}
              >
                {f.label}
              </button>
            ))}
          </div>

          {!board && !error && <p className="muted">Loading tasks...</p>}
          {board && board.tasks.items.length === 0 && (
            <p className="muted">No tasks match this filter yet. Add one on the right.</p>
          )}

          <ul className="tasks">
            {board?.tasks.items.map((task) => (
              <li key={task.id} className="card">
                <div className="card-head">
                  <h3>{task.title}</h3>
                  <span className={`badge priority-${task.priority.toLowerCase()}`}>{task.priority}</span>
                </div>
                <p className="muted">
                  {task.project.name} - {STATUS_LABELS[task.status]}
                  {task.assignee ? ` - ${task.assignee.name}` : ' - Unassigned'}
                  {task.dueDate ? ` - Due ${task.dueDate}` : ''}
                </p>
                <div className="actions">
                  {NEXT_STATUSES[task.status].map((next) => (
                    <button
                      key={next}
                      type="button"
                      disabled={busy}
                      onClick={() =>
                        void run(() => gql(TRANSITION_TASK, { id: task.id, status: next }))
                      }
                    >
                      Move to {STATUS_LABELS[next]}
                    </button>
                  ))}
                </div>
              </li>
            ))}
          </ul>
        </div>

        <aside className="column">
          <form
            className="panel"
            onSubmit={(e) => {
              e.preventDefault();
              if (!taskTitle.trim() || !taskProjectId) return;
              void run(async () => {
                await gql(CREATE_TASK, {
                  input: {
                    title: taskTitle.trim(),
                    projectId: taskProjectId,
                    assigneeId: taskAssigneeId || null,
                    priority: taskPriority,
                  },
                });
                setTaskTitle('');
              });
            }}
          >
            <h2>New task</h2>
            <label>
              Title
              <input value={taskTitle} onChange={(e) => setTaskTitle(e.target.value)} required maxLength={200} />
            </label>
            <label>
              Project
              <select value={taskProjectId} onChange={(e) => setTaskProjectId(e.target.value)} required>
                {board?.projects.items.map((p) => (
                  <option key={p.id} value={p.id}>{p.name}</option>
                ))}
              </select>
            </label>
            <label>
              Assignee
              <select value={taskAssigneeId} onChange={(e) => setTaskAssigneeId(e.target.value)}>
                <option value="">Unassigned</option>
                {board?.users.map((u) => (
                  <option key={u.id} value={u.id}>{u.name}</option>
                ))}
              </select>
            </label>
            <label>
              Priority
              <select value={taskPriority} onChange={(e) => setTaskPriority(e.target.value as Priority)}>
                <option value="LOW">Low</option>
                <option value="MEDIUM">Medium</option>
                <option value="HIGH">High</option>
                <option value="URGENT">Urgent</option>
              </select>
            </label>
            <button type="submit" className="primary" disabled={busy || !board}>Add task</button>
          </form>

          <form
            className="panel"
            onSubmit={(e) => {
              e.preventDefault();
              if (!projectName.trim()) return;
              void run(async () => {
                await gql(CREATE_PROJECT, { input: { name: projectName.trim() } });
                setProjectName('');
              });
            }}
          >
            <h2>New project</h2>
            <label>
              Name
              <input value={projectName} onChange={(e) => setProjectName(e.target.value)} required maxLength={160} />
            </label>
            <button type="submit" className="primary" disabled={busy || !board}>Add project</button>
          </form>

          <section className="panel">
            <h2>Projects</h2>
            <ul className="projects">
              {board?.projects.items.map((project) => (
                <li key={project.id}>
                  <div>
                    <strong>{project.name}</strong>
                    <span className="muted">
                      {project.status.replace('_', ' ')} - {project.taskCount} task{project.taskCount === 1 ? '' : 's'}
                      {project.owner ? ` - Owner ${project.owner.name}` : ''}
                    </span>
                  </div>
                </li>
              ))}
            </ul>
          </section>
        </aside>
      </section>

      <footer className="muted">
        GraphQL endpoint <code>POST /graphql</code> - try the GraphiQL IDE at <code>/graphiql</code> on the server.
      </footer>
    </main>
  );
}
