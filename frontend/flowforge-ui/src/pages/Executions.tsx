
import { useCallback, useEffect, useMemo, useState } from "react";
import {
  Search,
  CheckCircle2,
  XCircle,
  Clock,
  LoaderCircle,
  MoreHorizontal,
  RefreshCw,
  X,
  ChevronDown,
  ChevronRight,
  ListChecks,
  AlertCircle,
} from "lucide-react";

import {
  getExecutions,
  getExecution,
  getExecutionTasks,
  type ExecutionResponse,
  type ExecutionTaskResponse,
} from "../api/executionApi";

import { getWorkflows } from "../api/workflowApi";
import type { WorkflowResponse } from "../types/workflow";

const statusStyles: Record<string, string> = {
  COMPLETED: "bg-emerald-500/10 text-emerald-400",
  FAILED: "bg-rose-500/10 text-rose-400",
  RUNNING: "bg-blue-500/10 text-blue-400",
  PENDING: "bg-amber-500/10 text-amber-400",
  CANCELLED: "bg-slate-700 text-slate-300",
  SKIPPED: "bg-slate-700 text-slate-400",
};

function StatusIcon({ status }: { status: string }) {
  if (status === "COMPLETED") return <CheckCircle2 size={16} />;
  if (status === "FAILED") return <XCircle size={16} />;
  if (status === "RUNNING") {
    return <LoaderCircle size={16} className="animate-spin" />;
  }

  return <Clock size={16} />;
}

function formatDate(value: string | null) {
  if (!value) return "—";
  return new Date(value).toLocaleString();
}

function formatDuration(execution: ExecutionResponse) {
  if (!execution.startedAt) return "—";

  const start = new Date(execution.startedAt).getTime();
  const end = execution.completedAt
    ? new Date(execution.completedAt).getTime()
    : Date.now();

  const seconds = Math.max(0, (end - start) / 1000);

  return seconds < 60
    ? `${seconds.toFixed(1)}s`
    : `${(seconds / 60).toFixed(1)}m`;
}

function formatTaskDuration(task: ExecutionTaskResponse) {
  if (!task.startedAt) return "—";

  const start = new Date(task.startedAt).getTime();
  const end = task.completedAt
    ? new Date(task.completedAt).getTime()
    : Date.now();

  const seconds = Math.max(0, (end - start) / 1000);

  return seconds < 60
    ? `${seconds.toFixed(1)}s`
    : `${(seconds / 60).toFixed(1)}m`;
}

function TaskStatusBadge({ status }: { status: string }) {
  return (
    <span
      className={`inline-flex items-center gap-1.5 rounded-full px-2.5 py-1 text-xs ${
        statusStyles[status] ?? "bg-slate-700 text-slate-300"
      }`}
    >
      <StatusIcon status={status} />
      {status}
    </span>
  );
}

export default function Executions() {
  const [executions, setExecutions] = useState<ExecutionResponse[]>([]);
  const [workflows, setWorkflows] = useState<WorkflowResponse[]>([]);

  const [search, setSearch] = useState("");
  const [status, setStatus] = useState("ALL");

  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState("");

  const [selectedExecution, setSelectedExecution] =
    useState<ExecutionResponse | null>(null);

  const [tasks, setTasks] = useState<ExecutionTaskResponse[]>([]);
  const [loadingDetails, setLoadingDetails] = useState(false);
  const [loadingTasks] = useState(false);
  const [taskError, setTaskError] = useState("");

  const [expandedTasks, setExpandedTasks] = useState<Set<string>>(
    new Set(),
  );

  const loadData = useCallback(async (isRefresh = false) => {
    if (isRefresh) {
      setRefreshing(true);
    } else {
      setLoading(true);
    }

    setError("");

    try {
      const [executionData, workflowData] = await Promise.all([
        getExecutions(),
        getWorkflows(),
      ]);

      setExecutions(executionData);
      setWorkflows(workflowData);
    } catch (err) {
      console.error("Failed to load execution history:", err);
      setError("Unable to load executions. Please check the backend.");
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  // Refresh the execution list while any execution is active.
  const hasActiveExecutions = executions.some(
    (execution) =>
      execution.status === "PENDING" || execution.status === "RUNNING",
  );

  useEffect(() => {
    if (!hasActiveExecutions) return;

    const intervalId = window.setInterval(async () => {
      try {
        const updatedExecutions = await getExecutions();
        setExecutions(updatedExecutions);
      } catch (err) {
        console.error("Failed to refresh executions:", err);
      }
    }, 3000);

    return () => window.clearInterval(intervalId);
  }, [hasActiveExecutions]);

  const workflowNames = useMemo(() => {
    return new Map(workflows.map((workflow) => [workflow.id, workflow.name]));
  }, [workflows]);

  const filteredExecutions = useMemo(() => {
    return executions.filter((execution) => {
      const workflowName =
        workflowNames.get(execution.workflowId) ?? execution.workflowId;

      const matchesSearch =
        workflowName.toLowerCase().includes(search.toLowerCase()) ||
        execution.id.toLowerCase().includes(search.toLowerCase());

      const matchesStatus = status === "ALL" || execution.status === status;

      return matchesSearch && matchesStatus;
    });
  }, [executions, workflowNames, search, status]);

  const completedCount = executions.filter(
    (execution) => execution.status === "COMPLETED",
  ).length;

  const failedCount = executions.filter(
    (execution) => execution.status === "FAILED",
  ).length;

  const openExecutionDetails = async (executionId: string) => {
    setLoadingDetails(true);
    setSelectedExecution(null);
    setTasks([]);
    setTaskError("");
    setExpandedTasks(new Set());

    try {
      const [details, taskData] = await Promise.all([
        getExecution(executionId),
        getExecutionTasks(executionId),
      ]);

      setSelectedExecution(details);
      setTasks(taskData);
    } catch (err) {
      console.error("Failed to load execution details:", err);
      setTaskError("Unable to load execution details or task history.");
    } finally {
      setLoadingDetails(false);
    }
  };

  // Keep the open execution modal and task timeline updated.
  useEffect(() => {
    if (!selectedExecution) return;

    const executionId = selectedExecution.id;

    if (
      selectedExecution.status !== "PENDING" &&
      selectedExecution.status !== "RUNNING"
    ) {
      return;
    }

    let cancelled = false;

    const refreshDetails = async () => {
      try {
        const [updatedExecution, updatedTasks] = await Promise.all([
          getExecution(executionId),
          getExecutionTasks(executionId),
        ]);

        if (cancelled) return;

        setSelectedExecution(updatedExecution);
        setTasks(updatedTasks);
      } catch (err) {
        console.error("Failed to refresh execution details:", err);
      }
    };

    const intervalId = window.setInterval(refreshDetails, 3000);

    return () => {
      cancelled = true;
      window.clearInterval(intervalId);
    };
  }, [selectedExecution?.id, selectedExecution?.status]);

  const toggleTask = (taskId: string) => {
    setExpandedTasks((previous) => {
      const updated = new Set(previous);

      if (updated.has(taskId)) {
        updated.delete(taskId);
      } else {
        updated.add(taskId);
      }

      return updated;
    });
  };

  const taskCounts = useMemo(() => {
    return {
      completed: tasks.filter((task) => task.status === "COMPLETED").length,
      failed: tasks.filter((task) => task.status === "FAILED").length,
      running: tasks.filter((task) => task.status === "RUNNING").length,
      pending: tasks.filter(
        (task) =>
          task.status === "PENDING" || task.status === "SKIPPED",
      ).length,
    };
  }, [tasks]);

  return (
    <div className="space-y-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-3xl font-bold">Execution History</h1>
          <p className="text-slate-400 mt-2">
            Track and monitor your workflow execution activity.
          </p>
        </div>

        <button
          onClick={() => loadData(true)}
          disabled={loading || refreshing}
          className="flex items-center gap-2 px-4 py-2.5 rounded-lg border border-slate-700 text-sm hover:bg-slate-800 disabled:opacity-50"
        >
          <RefreshCw size={16} className={refreshing ? "animate-spin" : ""} />
          {refreshing ? "Refreshing..." : "Refresh"}
        </button>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-5">
        <div className="bg-slate-900 border border-slate-800 rounded-xl p-5">
          <p className="text-sm text-slate-400">Total Executions</p>
          <p className="text-3xl font-bold mt-3">{executions.length}</p>
        </div>

        <div className="bg-slate-900 border border-slate-800 rounded-xl p-5">
          <p className="text-sm text-slate-400">Completed</p>
          <p className="text-3xl font-bold text-emerald-400 mt-3">
            {completedCount}
          </p>
        </div>

        <div className="bg-slate-900 border border-slate-800 rounded-xl p-5">
          <p className="text-sm text-slate-400">Failed</p>
          <p className="text-3xl font-bold text-rose-400 mt-3">
            {failedCount}
          </p>
        </div>
      </div>

      {error && (
        <div className="bg-rose-500/10 border border-rose-500/30 rounded-lg p-4 text-sm text-rose-400">
          {error}
        </div>
      )}

      <section className="bg-slate-900 border border-slate-800 rounded-xl overflow-hidden">
        <div className="p-5 border-b border-slate-800 flex flex-col gap-4 md:flex-row md:items-center md:justify-between">
          <div>
            <h2 className="font-semibold">Recent Executions</h2>
            <p className="text-sm text-slate-400 mt-1">
              {filteredExecutions.length} execution(s) found
            </p>
          </div>

          <div className="flex flex-col sm:flex-row gap-3">
            <div className="flex items-center gap-3 bg-slate-950 border border-slate-800 rounded-lg px-3 py-2">
              <Search size={16} className="text-slate-500" />
              <input
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder="Search executions..."
                className="bg-transparent outline-none text-sm text-white w-full sm:w-52"
              />
            </div>

            <select
              value={status}
              onChange={(e) => setStatus(e.target.value)}
              className="bg-slate-950 border border-slate-800 rounded-lg px-3 py-2 text-sm text-slate-300 outline-none"
            >
              <option value="ALL">All statuses</option>
              <option value="COMPLETED">Completed</option>
              <option value="FAILED">Failed</option>
              <option value="RUNNING">Running</option>
              <option value="PENDING">Pending</option>
              <option value="CANCELLED">Cancelled</option>
            </select>
          </div>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-left">
            <thead className="bg-slate-950/40 text-xs uppercase text-slate-500">
              <tr>
                <th className="px-5 py-4 font-medium">Workflow</th>
                <th className="px-5 py-4 font-medium">Execution ID</th>
                <th className="px-5 py-4 font-medium">Status</th>
                <th className="px-5 py-4 font-medium">Duration</th>
                <th className="px-5 py-4 font-medium">Started</th>
                <th className="px-5 py-4"></th>
              </tr>
            </thead>

            <tbody className="divide-y divide-slate-800">
              {loading ? (
                <tr>
                  <td colSpan={6} className="text-center py-12 text-slate-400">
                    <LoaderCircle
                      size={22}
                      className="animate-spin mx-auto mb-3"
                    />
                    Loading executions...
                  </td>
                </tr>
              ) : (
                filteredExecutions.map((execution) => (
                  <tr key={execution.id} className="hover:bg-slate-800/40">
                    <td className="px-5 py-4 text-sm font-medium">
                      {workflowNames.get(execution.workflowId) ??
                        "Unknown Workflow"}
                    </td>

                    <td className="px-5 py-4 text-xs text-slate-400 font-mono">
                      {execution.id}
                    </td>

                    <td className="px-5 py-4">
                      <TaskStatusBadge status={execution.status} />
                    </td>

                    <td className="px-5 py-4 text-sm text-slate-300">
                      {formatDuration(execution)}
                    </td>

                    <td className="px-5 py-4 text-sm text-slate-400">
                      {formatDate(execution.startedAt)}
                    </td>

                    <td className="px-5 py-4 text-right">
                      <button
                        onClick={() => openExecutionDetails(execution.id)}
                        disabled={loadingDetails}
                        title="View execution details"
                        className="text-slate-500 hover:text-white disabled:opacity-50"
                      >
                        <MoreHorizontal size={19} />
                      </button>
                    </td>
                  </tr>
                ))
              )}

              {!loading && filteredExecutions.length === 0 && (
                <tr>
                  <td
                    colSpan={6}
                    className="text-center py-10 text-slate-500 text-sm"
                  >
                    No executions found.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </section>

      {loadingDetails && (
        <div className="fixed inset-0 z-50 bg-black/60 flex items-center justify-center">
          <div className="flex items-center gap-3 text-slate-300">
            <LoaderCircle className="animate-spin" size={22} />
            Loading execution details...
          </div>
        </div>
      )}

      {taskError && !selectedExecution && !loadingDetails && (
        <div className="bg-rose-500/10 border border-rose-500/30 rounded-lg p-4 text-sm text-rose-400">
          {taskError}
        </div>
      )}

      {selectedExecution && (
        <div className="fixed inset-0 z-50 bg-black/70 flex items-center justify-center p-4">
          <div className="w-full max-w-3xl max-h-[90vh] overflow-y-auto bg-slate-900 border border-slate-700 rounded-xl p-6 space-y-6">
            <div className="flex items-center justify-between">
              <div>
                <h2 className="text-xl font-semibold">Execution Details</h2>
                <p className="text-xs text-slate-500 mt-1">
                  Execution overview and individual task results
                </p>
              </div>

              <button
                onClick={() => {
                  setSelectedExecution(null);
                  setTasks([]);
                  setTaskError("");
                }}
                className="text-slate-400 hover:text-white"
              >
                <X size={20} />
              </button>
            </div>

            <div>
              <p className="text-xs text-slate-500">Execution ID</p>
              <p className="text-sm font-mono break-all mt-1">
                {selectedExecution.id}
              </p>
            </div>

            <div>
              <p className="text-xs text-slate-500">Workflow</p>
              <p className="text-sm mt-1">
                {workflowNames.get(selectedExecution.workflowId) ??
                  selectedExecution.workflowId}
              </p>
            </div>

            <div className="grid grid-cols-2 sm:grid-cols-4 gap-4">
              <div>
                <p className="text-xs text-slate-500">Status</p>
                <div className="mt-2">
                  <TaskStatusBadge status={selectedExecution.status} />
                </div>
              </div>

              <div>
                <p className="text-xs text-slate-500">Workflow Version</p>
                <p className="text-sm mt-2">
                  {selectedExecution.workflowVersion}
                </p>
              </div>

              <div>
                <p className="text-xs text-slate-500">Started At</p>
                <p className="text-sm mt-2">
                  {formatDate(selectedExecution.startedAt)}
                </p>
              </div>

              <div>
                <p className="text-xs text-slate-500">Duration</p>
                <p className="text-sm mt-2">
                  {formatDuration(selectedExecution)}
                </p>
              </div>
            </div>

            {selectedExecution.errorMessage && (
              <div className="bg-rose-500/10 border border-rose-500/30 rounded-lg p-4">
                <p className="text-xs text-rose-400 mb-1">Execution Error</p>
                <p className="text-sm text-rose-300 break-words">
                  {selectedExecution.errorMessage}
                </p>
              </div>
            )}

            <div className="border-t border-slate-800 pt-5 space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-3">
                <div className="flex items-center gap-2">
                  <ListChecks size={19} className="text-blue-400" />
                  <h3 className="font-semibold">Task Timeline</h3>
                  <span className="text-xs text-slate-500">
                    ({tasks.length} tasks)
                  </span>
                </div>

                {selectedExecution.status === "RUNNING" && (
                  <span className="text-xs text-blue-400 flex items-center gap-2">
                    <LoaderCircle size={14} className="animate-spin" />
                    Live updates
                  </span>
                )}
              </div>

              <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
                <div className="bg-slate-950 rounded-lg p-3">
                  <p className="text-xs text-slate-500">Completed</p>
                  <p className="text-xl font-semibold text-emerald-400 mt-1">
                    {taskCounts.completed}
                  </p>
                </div>

                <div className="bg-slate-950 rounded-lg p-3">
                  <p className="text-xs text-slate-500">Failed</p>
                  <p className="text-xl font-semibold text-rose-400 mt-1">
                    {taskCounts.failed}
                  </p>
                </div>

                <div className="bg-slate-950 rounded-lg p-3">
                  <p className="text-xs text-slate-500">Running</p>
                  <p className="text-xl font-semibold text-blue-400 mt-1">
                    {taskCounts.running}
                  </p>
                </div>

                <div className="bg-slate-950 rounded-lg p-3">
                  <p className="text-xs text-slate-500">Pending / Skipped</p>
                  <p className="text-xl font-semibold text-slate-300 mt-1">
                    {taskCounts.pending}
                  </p>
                </div>
              </div>

              {taskError && (
                <div className="bg-rose-500/10 border border-rose-500/30 rounded-lg p-3 text-sm text-rose-400">
                  {taskError}
                </div>
              )}

              {loadingTasks ? (
                <div className="text-center py-8 text-slate-400">
                  <LoaderCircle
                    size={22}
                    className="animate-spin mx-auto mb-2"
                  />
                  Loading tasks...
                </div>
              ) : tasks.length === 0 ? (
                <div className="text-center py-8 text-slate-500 text-sm">
                  No task records found for this execution.
                </div>
              ) : (
                <div className="space-y-3">
                  {tasks.map((task, index) => {
                    const expanded = expandedTasks.has(task.id);

                    return (
                      <div
                        key={task.id}
                        className="border border-slate-800 rounded-lg overflow-hidden"
                      >
                        <button
                          onClick={() => toggleTask(task.id)}
                          className="w-full flex items-center gap-3 p-4 text-left hover:bg-slate-800/50 transition-colors"
                        >
                          <div className="flex flex-col items-center">
                            <span className="text-xs text-slate-500">
                              #{index + 1}
                            </span>
                            <StatusIcon status={task.status} />
                          </div>

                          <div className="flex-1 min-w-0">
                            <div className="flex flex-wrap items-center gap-2">
                              <span className="font-medium text-sm">
                                {task.nodeType}
                              </span>
                              <span className="text-xs text-slate-500 font-mono">
                                {task.nodeKey}
                              </span>
                            </div>

                            <p className="text-xs text-slate-500 mt-1">
                              Attempt {task.attemptCount} ·{" "}
                              {formatTaskDuration(task)}
                            </p>
                          </div>

                          <TaskStatusBadge status={task.status} />

                          {expanded ? (
                            <ChevronDown
                              size={18}
                              className="text-slate-500 shrink-0"
                            />
                          ) : (
                            <ChevronRight
                              size={18}
                              className="text-slate-500 shrink-0"
                            />
                          )}
                        </button>

                        {expanded && (
                          <div className="border-t border-slate-800 bg-slate-950/50 p-4 space-y-4">
                            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                              <div>
                                <p className="text-xs text-slate-500">
                                  Node ID
                                </p>
                                <p className="text-xs font-mono break-all mt-1 text-slate-300">
                                  {task.nodeId}
                                </p>
                              </div>

                              <div>
                                <p className="text-xs text-slate-500">
                                  Task ID
                                </p>
                                <p className="text-xs font-mono break-all mt-1 text-slate-300">
                                  {task.id}
                                </p>
                              </div>

                              <div>
                                <p className="text-xs text-slate-500">
                                  Started At
                                </p>
                                <p className="text-xs mt-1 text-slate-300">
                                  {formatDate(task.startedAt)}
                                </p>
                              </div>

                              <div>
                                <p className="text-xs text-slate-500">
                                  Completed At
                                </p>
                                <p className="text-xs mt-1 text-slate-300">
                                  {formatDate(task.completedAt)}
                                </p>
                              </div>
                            </div>

                            {task.errorMessage && (
                              <div className="bg-rose-500/10 border border-rose-500/30 rounded-lg p-3">
                                <div className="flex items-center gap-2 text-rose-400 text-xs mb-2">
                                  <AlertCircle size={15} />
                                  Task Error
                                </div>
                                <p className="text-sm text-rose-300 break-words">
                                  {task.errorMessage}
                                </p>
                              </div>
                            )}

                            {task.outputData && (
                              <div>
                                <p className="text-xs text-slate-400 mb-2">
                                  Output Data
                                </p>
                                <pre className="text-xs text-emerald-300 bg-black/40 border border-slate-800 rounded-lg p-3 overflow-x-auto max-h-64 overflow-y-auto whitespace-pre-wrap break-words">
                                  {JSON.stringify(task.outputData, null, 2)}
                                </pre>
                              </div>
                            )}

                            {!task.outputData && !task.errorMessage && (
                              <p className="text-xs text-slate-500">
                                No output data available yet.
                              </p>
                            )}
                          </div>
                        )}
                      </div>
                    );
                  })}
                </div>
              )}
            </div>

            <button
              onClick={() => {
                setSelectedExecution(null);
                setTasks([]);
                setTaskError("");
              }}
              className="w-full bg-slate-800 hover:bg-slate-700 rounded-lg py-2.5 text-sm"
            >
              Close
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
