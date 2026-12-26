
import { useCallback, useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import {
  Search,
  Workflow,
  RefreshCw,
  Plus,
  X,
  ArrowUpRight,
  CalendarDays,
  Layers3,
  FileText,
} from "lucide-react";

import { getWorkflows, createWorkflow } from "../api/workflowApi";
import type { WorkflowResponse } from "../types/workflow";

const statusStyles: Record<string, string> = {
  ACTIVE: "bg-emerald-500/10 text-emerald-400 border-emerald-500/20",
  DRAFT: "bg-amber-500/10 text-amber-400 border-amber-500/20",
  INACTIVE: "bg-slate-500/10 text-slate-400 border-slate-500/20",
  ARCHIVED: "bg-purple-500/10 text-purple-400 border-purple-500/20",
};

export default function Workflows() {
  const navigate = useNavigate();

  const [workflows, setWorkflows] = useState<WorkflowResponse[]>([]);
  const [search, setSearch] = useState("");
  const [status, setStatus] = useState("ALL");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const [showCreateModal, setShowCreateModal] = useState(false);
  const [workflowName, setWorkflowName] = useState("");
  const [description, setDescription] = useState("");
  const [creating, setCreating] = useState(false);
  const [createError, setCreateError] = useState("");

  const fetchWorkflows = useCallback(async () => {
    setLoading(true);
    setError("");

    try {
      const data = await getWorkflows();
      setWorkflows(data);
    } catch (err) {
      console.error("Failed to fetch workflows:", err);
      setError("Unable to load workflows. Please try again.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchWorkflows();
  }, [fetchWorkflows]);

  const openEditor = (workflowId: string) => {
    navigate("/editor", { state: { workflowId } });
  };

  const handleCreateWorkflow = async (e: React.FormEvent) => {
    e.preventDefault();

    if (!workflowName.trim()) {
      setCreateError("Workflow name is required.");
      return;
    }

    setCreating(true);
    setCreateError("");

    try {
      const createdWorkflow = await createWorkflow({
        name: workflowName.trim(),
        description: description.trim(),
      });

      setWorkflowName("");
      setDescription("");
      setShowCreateModal(false);

      await fetchWorkflows();
      openEditor(createdWorkflow.id);
    } catch (err: any) {
      console.error("Create workflow failed:", err);
      setCreateError(
        err.response?.data?.message || "Unable to create workflow."
      );
    } finally {
      setCreating(false);
    }
  };

  const filteredWorkflows = useMemo(() => {
    return workflows.filter((workflow) => {
      const query = search.trim().toLowerCase();

      const matchesSearch =
        workflow.name.toLowerCase().includes(query) ||
        (workflow.description || "").toLowerCase().includes(query);

      const matchesStatus =
        status === "ALL" || workflow.status === status;

      return matchesSearch && matchesStatus;
    });
  }, [workflows, search, status]);

  const statusCounts = useMemo(() => ({
    ALL: workflows.length,
    ACTIVE: workflows.filter((w) => w.status === "ACTIVE").length,
    DRAFT: workflows.filter((w) => w.status === "DRAFT").length,
    INACTIVE: workflows.filter((w) => w.status === "INACTIVE").length,
    ARCHIVED: workflows.filter((w) => w.status === "ARCHIVED").length,
  }), [workflows]);

  const formatDate = (date: string) => {
    if (!date) return "Not available";

    const parsed = new Date(date);

    if (Number.isNaN(parsed.getTime())) return "Not available";

    return parsed.toLocaleDateString(undefined, {
      day: "numeric",
      month: "short",
      year: "numeric",
    });
  };

  return (
    <div className="space-y-7">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-5">
        <div>
          <div className="flex items-center gap-2 text-blue-400 text-sm mb-2">
            <Workflow size={16} />
            <span>Automation Workspace</span>
          </div>

          <h1 className="text-3xl font-bold text-white">
            Workflows
          </h1>

          <p className="text-slate-400 mt-2">
            Create, organize and manage your automated workflows.
          </p>
        </div>

        <div className="flex items-center gap-3">
          <button
            onClick={fetchWorkflows}
            disabled={loading}
            className="flex items-center gap-2 bg-slate-800 hover:bg-slate-700 disabled:opacity-50 px-4 py-2.5 rounded-lg text-sm transition-colors"
          >
            <RefreshCw
              size={16}
              className={loading ? "animate-spin" : ""}
            />
            Refresh
          </button>

          <button
            onClick={() => {
              setCreateError("");
              setShowCreateModal(true);
            }}
            className="flex items-center gap-2 bg-blue-600 hover:bg-blue-500 px-4 py-2.5 rounded-lg text-sm font-medium transition-colors"
          >
            <Plus size={17} />
            Create Workflow
          </button>
        </div>
      </div>

      {/* Summary cards */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-slate-900 border border-slate-800 rounded-xl p-5">
          <div className="flex items-center justify-between">
            <p className="text-sm text-slate-400">Total Workflows</p>
            <Layers3 size={19} className="text-blue-400" />
          </div>
          <p className="text-2xl font-bold text-white mt-3">
            {statusCounts.ALL}
          </p>
          <p className="text-xs text-slate-500 mt-1">All created workflows</p>
        </div>

        <div className="bg-slate-900 border border-slate-800 rounded-xl p-5">
          <div className="flex items-center justify-between">
            <p className="text-sm text-slate-400">Active</p>
            <Workflow size={19} className="text-emerald-400" />
          </div>
          <p className="text-2xl font-bold text-emerald-400 mt-3">
            {statusCounts.ACTIVE}
          </p>
          <p className="text-xs text-slate-500 mt-1">Ready to execute</p>
        </div>

        <div className="bg-slate-900 border border-slate-800 rounded-xl p-5">
          <div className="flex items-center justify-between">
            <p className="text-sm text-slate-400">Drafts</p>
            <FileText size={19} className="text-amber-400" />
          </div>
          <p className="text-2xl font-bold text-amber-400 mt-3">
            {statusCounts.DRAFT}
          </p>
          <p className="text-xs text-slate-500 mt-1">Still being configured</p>
        </div>

        <div className="bg-slate-900 border border-slate-800 rounded-xl p-5">
          <div className="flex items-center justify-between">
            <p className="text-sm text-slate-400">Inactive</p>
            <CalendarDays size={19} className="text-slate-400" />
          </div>
          <p className="text-2xl font-bold text-slate-300 mt-3">
            {statusCounts.INACTIVE}
          </p>
          <p className="text-xs text-slate-500 mt-1">Not currently active</p>
        </div>
      </div>

      {/* Search and filters */}
      <div className="flex flex-col sm:flex-row gap-4 sm:items-center sm:justify-between">
        <div className="flex items-center gap-3 bg-slate-900 border border-slate-800 rounded-lg px-4 py-2.5 sm:w-96 focus-within:border-blue-500 transition-colors">
          <Search size={17} className="text-slate-500 shrink-0" />
          <input
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search by name or description..."
            className="bg-transparent outline-none text-sm text-white w-full placeholder:text-slate-500"
          />
          {search && (
            <button
              onClick={() => setSearch("")}
              className="text-slate-500 hover:text-white"
              aria-label="Clear search"
            >
              <X size={15} />
            </button>
          )}
        </div>

        <select
          value={status}
          onChange={(e) => setStatus(e.target.value)}
          className="bg-slate-900 border border-slate-800 rounded-lg px-4 py-2.5 text-sm text-slate-300 outline-none focus:border-blue-500"
        >
          <option value="ALL">All statuses ({statusCounts.ALL})</option>
          <option value="ACTIVE">Active ({statusCounts.ACTIVE})</option>
          <option value="DRAFT">Draft ({statusCounts.DRAFT})</option>
          <option value="INACTIVE">Inactive ({statusCounts.INACTIVE})</option>
          <option value="ARCHIVED">Archived ({statusCounts.ARCHIVED})</option>
        </select>
      </div>

      {/* Workflow list */}
      <div className="bg-slate-900 border border-slate-800 rounded-xl overflow-hidden">
        <div className="p-5 border-b border-slate-800 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-2">
          <div>
            <h2 className="font-semibold text-white">All Workflows</h2>
            <p className="text-sm text-slate-400 mt-1">
              {filteredWorkflows.length} workflow(s) found
            </p>
          </div>

          {(search || status !== "ALL") && (
            <button
              onClick={() => {
                setSearch("");
                setStatus("ALL");
              }}
              className="text-sm text-blue-400 hover:text-blue-300"
            >
              Clear filters
            </button>
          )}
        </div>

        {loading ? (
          <div className="py-20 text-center">
            <RefreshCw size={25} className="animate-spin text-blue-400 mx-auto" />
            <p className="text-slate-400 text-sm mt-4">
              Loading workflows...
            </p>
          </div>
        ) : error ? (
          <div className="py-20 text-center space-y-4">
            <p className="text-red-400 text-sm">{error}</p>
            <button
              onClick={fetchWorkflows}
              className="text-blue-400 hover:text-blue-300 text-sm"
            >
              Try again
            </button>
          </div>
        ) : filteredWorkflows.length === 0 ? (
          <div className="py-20 text-center px-5">
            <div className="w-14 h-14 rounded-2xl bg-slate-800 flex items-center justify-center mx-auto">
              <Workflow size={26} className="text-slate-500" />
            </div>

            <h3 className="text-white font-medium mt-4">
              {workflows.length === 0
                ? "No workflows yet"
                : "No matching workflows"}
            </h3>

            <p className="text-sm text-slate-500 mt-2 max-w-sm mx-auto">
              {workflows.length === 0
                ? "Create your first workflow to start automating tasks."
                : "Try changing your search or status filter."}
            </p>

            {workflows.length === 0 ? (
              <button
                onClick={() => setShowCreateModal(true)}
                className="inline-flex items-center gap-2 mt-5 bg-blue-600 hover:bg-blue-500 px-4 py-2.5 rounded-lg text-sm font-medium"
              >
                <Plus size={16} />
                Create Workflow
              </button>
            ) : (
              <button
                onClick={() => {
                  setSearch("");
                  setStatus("ALL");
                }}
                className="text-blue-400 hover:text-blue-300 text-sm mt-4"
              >
                Clear filters
              </button>
            )}
          </div>
        ) : (
          <>
            {/* Desktop table */}
            <div className="hidden md:block overflow-x-auto">
              <table className="w-full text-left">
                <thead className="bg-slate-950/40 text-xs uppercase text-slate-500">
                  <tr>
                    <th className="px-5 py-4 font-medium">Workflow</th>
                    <th className="px-5 py-4 font-medium">Status</th>
                    <th className="px-5 py-4 font-medium">Version</th>
                    <th className="px-5 py-4 font-medium">Last Updated</th>
                    <th className="px-5 py-4 font-medium text-right">Action</th>
                  </tr>
                </thead>

                <tbody className="divide-y divide-slate-800">
                  {filteredWorkflows.map((workflow) => (
                    <tr
                      key={workflow.id}
                      onClick={() => openEditor(workflow.id)}
                      title="Open workflow editor"
                      className="hover:bg-slate-800/50 cursor-pointer transition-colors"
                    >
                      <td className="px-5 py-4 max-w-md">
                        <div className="flex items-center gap-3">
                          <div className="w-10 h-10 shrink-0 rounded-lg bg-blue-500/10 flex items-center justify-center">
                            <Workflow size={19} className="text-blue-400" />
                          </div>

                          <div className="min-w-0">
                            <p className="text-sm font-medium text-white truncate">
                              {workflow.name}
                            </p>
                            <p className="text-xs text-slate-500 mt-1 line-clamp-2">
                              {workflow.description || "No description provided"}
                            </p>
                          </div>
                        </div>
                      </td>

                      <td className="px-5 py-4">
                        <span
                          className={`inline-flex text-xs px-2.5 py-1 rounded-full border ${
                            statusStyles[workflow.status] ||
                            statusStyles.INACTIVE
                          }`}
                        >
                          {workflow.status}
                        </span>
                      </td>

                      <td className="px-5 py-4 text-sm text-slate-300">
                        v{workflow.versionNumber}
                      </td>

                      <td className="px-5 py-4 text-sm text-slate-400 whitespace-nowrap">
                        {formatDate(workflow.updatedAt)}
                      </td>

                      <td className="px-5 py-4 text-right">
                        <button
                          onClick={(e) => {
                            e.stopPropagation();
                            openEditor(workflow.id);
                          }}
                          className="inline-flex items-center gap-2 text-sm text-blue-400 hover:text-blue-300"
                        >
                          Open Editor
                          <ArrowUpRight size={16} />
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            {/* Mobile workflow cards */}
            <div className="md:hidden divide-y divide-slate-800">
              {filteredWorkflows.map((workflow) => (
                <div
                  key={workflow.id}
                  onClick={() => openEditor(workflow.id)}
                  className="p-5 hover:bg-slate-800/50 transition-colors cursor-pointer"
                >
                  <div className="flex items-start justify-between gap-3">
                    <div className="flex items-center gap-3 min-w-0">
                      <div className="w-10 h-10 shrink-0 rounded-lg bg-blue-500/10 flex items-center justify-center">
                        <Workflow size={19} className="text-blue-400" />
                      </div>

                      <div className="min-w-0">
                        <p className="text-sm font-medium text-white truncate">
                          {workflow.name}
                        </p>
                        <p className="text-xs text-slate-500 mt-1 line-clamp-2">
                          {workflow.description || "No description provided"}
                        </p>
                      </div>
                    </div>

                    <span
                      className={`shrink-0 text-xs px-2.5 py-1 rounded-full border ${
                        statusStyles[workflow.status] ||
                        statusStyles.INACTIVE
                      }`}
                    >
                      {workflow.status}
                    </span>
                  </div>

                  <div className="flex items-center justify-between mt-4 text-xs text-slate-500">
                    <span>Version v{workflow.versionNumber}</span>
                    <span>{formatDate(workflow.updatedAt)}</span>
                  </div>

                  <div className="flex justify-end mt-3">
                    <span className="inline-flex items-center gap-2 text-sm text-blue-400">
                      Open Editor
                      <ArrowUpRight size={16} />
                    </span>
                  </div>
                </div>
              ))}
            </div>
          </>
        )}
      </div>

      {/* Create workflow modal */}
      {showCreateModal && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4"
          onClick={() => {
            if (!creating) setShowCreateModal(false);
          }}
        >
          <form
            onSubmit={handleCreateWorkflow}
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-lg bg-slate-900 border border-slate-700 rounded-2xl p-6 space-y-5 shadow-2xl"
          >
            <div className="flex items-center justify-between">
              <div>
                <h2 className="text-xl font-semibold text-white">
                  Create Workflow
                </h2>
                <p className="text-sm text-slate-400 mt-1">
                  Give your workflow a name and description.
                </p>
              </div>

              <button
                type="button"
                disabled={creating}
                onClick={() => setShowCreateModal(false)}
                className="text-slate-400 hover:text-white disabled:opacity-50"
                aria-label="Close modal"
              >
                <X size={20} />
              </button>
            </div>

            <div className="space-y-2">
              <label className="text-sm font-medium text-slate-200">
                Workflow name *
              </label>
              <input
                value={workflowName}
                onChange={(e) => setWorkflowName(e.target.value)}
                maxLength={150}
                required
                autoFocus
                placeholder="e.g. Customer Onboarding"
                className="w-full bg-slate-950 border border-slate-700 rounded-lg px-4 py-3 text-sm text-white placeholder:text-slate-500 outline-none focus:border-blue-500"
              />
            </div>

            <div className="space-y-2">
              <label className="text-sm font-medium text-slate-200">
                Description
              </label>
              <textarea
                value={description}
                onChange={(e) => setDescription(e.target.value)}
                rows={3}
                maxLength={1000}
                placeholder="What does this workflow do?"
                className="w-full bg-slate-950 border border-slate-700 rounded-lg px-4 py-3 text-sm text-white placeholder:text-slate-500 outline-none focus:border-blue-500 resize-none"
              />
              <p className="text-xs text-slate-500 text-right">
                {description.length}/1000 characters
              </p>
            </div>

            {createError && (
              <p className="text-sm text-red-400 bg-red-500/10 border border-red-500/20 rounded-lg p-3">
                {createError}
              </p>
            )}

            <div className="flex justify-end gap-3">
              <button
                type="button"
                disabled={creating}
                onClick={() => setShowCreateModal(false)}
                className="px-4 py-2.5 rounded-lg text-sm text-slate-300 hover:bg-slate-800 disabled:opacity-50"
              >
                Cancel
              </button>

              <button
                type="submit"
                disabled={creating || !workflowName.trim()}
                className="px-5 py-2.5 rounded-lg text-sm font-medium bg-blue-600 hover:bg-blue-500 disabled:opacity-50 text-white"
              >
                {creating ? "Creating..." : "Create Workflow"}
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
