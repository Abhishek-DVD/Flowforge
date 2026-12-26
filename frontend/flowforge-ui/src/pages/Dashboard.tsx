
import { useCallback, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import {
  Workflow,
  Play,
  CheckCircle2,
  XCircle,
  ArrowUpRight,
  RefreshCw,
  Plus,
} from "lucide-react";

import { getWorkflows } from "../api/workflowApi";
import type { WorkflowResponse } from "../types/workflow";

export default function Dashboard() {
  const navigate = useNavigate();

  const [workflows, setWorkflows] = useState<WorkflowResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const fetchDashboardData = useCallback(async () => {
    setLoading(true);
    setError("");

    try {
      const data = await getWorkflows();
      setWorkflows(data);
    } catch (err) {
      console.error("Failed to load dashboard:", err);
      setError("Unable to load dashboard data.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchDashboardData();
  }, [fetchDashboardData]);

  const recentWorkflows = [...workflows]
    .sort(
      (a, b) =>
        new Date(b.updatedAt).getTime() -
        new Date(a.updatedAt).getTime()
    )
    .slice(0, 4);

  const activeCount = workflows.filter(
    (workflow) => workflow.status === "ACTIVE"
  ).length;

  const draftCount = workflows.filter(
    (workflow) => workflow.status === "DRAFT"
  ).length;

  const stats = [
    {
      title: "Total Workflows",
      value: loading ? "..." : String(workflows.length),
      subtitle: "Workflows in your workspace",
      icon: Workflow,
      color: "text-blue-400",
      bg: "bg-blue-500/10",
    },
    {
      title: "Active Workflows",
      value: loading ? "..." : String(activeCount),
      subtitle: "Currently active",
      icon: Play,
      color: "text-emerald-400",
      bg: "bg-emerald-500/10",
    },
    {
      title: "Draft Workflows",
      value: loading ? "..." : String(draftCount),
      subtitle: "Still being configured",
      icon: CheckCircle2,
      color: "text-amber-400",
      bg: "bg-amber-500/10",
    },
    {
      title: "Other Workflows",
      value: loading ? "..." : String(
        workflows.filter(
          (workflow) =>
            workflow.status !== "ACTIVE" &&
            workflow.status !== "DRAFT"
        ).length
      ),
      subtitle: "Inactive or archived",
      icon: XCircle,
      color: "text-violet-400",
      bg: "bg-violet-500/10",
    },
  ];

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

  const statusStyles: Record<string, string> = {
    ACTIVE: "bg-emerald-500/10 text-emerald-400",
    DRAFT: "bg-amber-500/10 text-amber-400",
    INACTIVE: "bg-slate-700/50 text-slate-400",
    ARCHIVED: "bg-purple-500/10 text-purple-400",
  };

  return (
    <div className="space-y-8 min-w-0">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="text-3xl font-bold text-white">
            Dashboard
          </h1>
          <p className="text-slate-400 mt-2">
            Monitor your workflows and execution activity.
          </p>
        </div>

        <div className="flex items-center gap-3">
          <button
            onClick={fetchDashboardData}
            disabled={loading}
            className="flex items-center gap-2 bg-slate-800 hover:bg-slate-700 disabled:opacity-50 px-4 py-2.5 rounded-lg text-sm"
          >
            <RefreshCw
              size={16}
              className={loading ? "animate-spin" : ""}
            />
            Refresh
          </button>

          <button
            onClick={() => navigate("/workflows")}
            className="flex items-center gap-2 bg-blue-600 hover:bg-blue-500 px-4 py-2.5 rounded-lg text-sm font-medium"
          >
            <Plus size={17} />
            Create Workflow
          </button>
        </div>
      </div>

      {/* Statistics */}
      <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-5">
        {stats.map((stat) => {
          const Icon = stat.icon;

          return (
            <div
              key={stat.title}
              className="bg-slate-900 border border-slate-800 rounded-xl p-5 min-w-0"
            >
              <div className="flex items-center justify-between gap-3">
                <p className="text-sm text-slate-400">
                  {stat.title}
                </p>

                <div className={`p-2 rounded-lg ${stat.bg}`}>
                  <Icon size={19} className={stat.color} />
                </div>
              </div>

              <h2 className="text-3xl font-bold mt-5 text-white">
                {stat.value}
              </h2>

              <p className="text-xs text-slate-500 mt-2">
                {stat.subtitle}
              </p>
            </div>
          );
        })}
      </div>

      {/* Recent Workflows */}
      <section className="bg-slate-900 border border-slate-800 rounded-xl overflow-hidden min-w-0">
        <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3 p-5 border-b border-slate-800">
          <div>
            <h2 className="text-lg font-semibold text-white">
              Recent Workflows
            </h2>
            <p className="text-sm text-slate-400 mt-1">
              Your recently updated workflows
            </p>
          </div>

          <button
            onClick={() => navigate("/workflows")}
            className="text-sm text-blue-400 hover:text-blue-300 flex items-center gap-1"
          >
            View all <ArrowUpRight size={15} />
          </button>
        </div>

        {loading ? (
          <div className="py-14 text-center">
            <RefreshCw
              size={24}
              className="animate-spin text-blue-400 mx-auto"
            />
            <p className="text-sm text-slate-400 mt-3">
              Loading workflows...
            </p>
          </div>
        ) : error ? (
          <div className="py-14 text-center px-5">
            <p className="text-sm text-red-400">{error}</p>
            <button
              onClick={fetchDashboardData}
              className="text-sm text-blue-400 hover:text-blue-300 mt-3"
            >
              Try again
            </button>
          </div>
        ) : recentWorkflows.length === 0 ? (
          <div className="py-14 text-center px-5">
            <Workflow
              size={30}
              className="text-slate-500 mx-auto"
            />
            <p className="text-white font-medium mt-3">
              No workflows yet
            </p>
            <p className="text-sm text-slate-500 mt-2">
              Create your first workflow to get started.
            </p>
            <button
              onClick={() => navigate("/workflows")}
              className="mt-4 text-sm text-blue-400 hover:text-blue-300"
            >
              Create your first workflow
            </button>
          </div>
        ) : (
          <>
            {/* Desktop table */}
            <div className="hidden lg:block overflow-x-auto">
              <table className="w-full text-left">
                <thead className="text-xs uppercase text-slate-500 bg-slate-950/40">
                  <tr>
                    <th className="px-5 py-4 font-medium">Workflow</th>
                    <th className="px-5 py-4 font-medium">Status</th>
                    <th className="px-5 py-4 font-medium">Version</th>
                    <th className="px-5 py-4 font-medium">Last Updated</th>
                    <th className="px-5 py-4"></th>
                  </tr>
                </thead>

                <tbody className="divide-y divide-slate-800">
                  {recentWorkflows.map((workflow) => (
                    <tr
                      key={workflow.id}
                      onClick={() =>
                        navigate("/editor", {
                          state: { workflowId: workflow.id },
                        })
                      }
                      className="hover:bg-slate-800/40 transition cursor-pointer"
                    >
                      <td className="px-5 py-4 max-w-sm">
                        <p className="text-sm font-medium text-white">
                          {workflow.name}
                        </p>
                        <p className="text-xs text-slate-500 mt-1 line-clamp-2">
                          {workflow.description || "No description"}
                        </p>
                      </td>

                      <td className="px-5 py-4">
                        <span
                          className={`text-xs px-2.5 py-1 rounded-full ${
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
                        <ArrowUpRight
                          size={18}
                          className="inline text-slate-500"
                        />
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            {/* Responsive cards for smaller screens */}
            <div className="lg:hidden divide-y divide-slate-800">
              {recentWorkflows.map((workflow) => (
                <button
                  key={workflow.id}
                  onClick={() =>
                    navigate("/editor", {
                      state: { workflowId: workflow.id },
                    })
                  }
                  className="w-full text-left p-5 hover:bg-slate-800/40 transition min-w-0"
                >
                  <div className="flex items-start justify-between gap-3">
                    <div className="min-w-0">
                      <p className="text-sm font-medium text-white break-words">
                        {workflow.name}
                      </p>
                      <p className="text-xs text-slate-500 mt-1 line-clamp-2">
                        {workflow.description || "No description"}
                      </p>
                    </div>

                    <ArrowUpRight
                      size={17}
                      className="text-slate-500 shrink-0"
                    />
                  </div>

                  <div className="flex flex-wrap items-center gap-3 mt-4">
                    <span
                      className={`text-xs px-2.5 py-1 rounded-full ${
                        statusStyles[workflow.status] ||
                        statusStyles.INACTIVE
                      }`}
                    >
                      {workflow.status}
                    </span>

                    <span className="text-xs text-slate-400">
                      v{workflow.versionNumber}
                    </span>

                    <span className="text-xs text-slate-500">
                      Updated {formatDate(workflow.updatedAt)}
                    </span>
                  </div>
                </button>
              ))}
            </div>
          </>
        )}
      </section>
    </div>
  );
}
