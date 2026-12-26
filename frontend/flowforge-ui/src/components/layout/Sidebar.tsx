
import { useEffect, useState } from "react";
import { NavLink, useLocation } from "react-router-dom";
import {
  LayoutDashboard,
  Workflow as WorkflowIcon,
  History,
  Zap,
  PencilRuler,
  Menu,
  X,
} from "lucide-react";

const navigation = [
  { name: "Dashboard", path: "/", icon: LayoutDashboard },
  { name: "Workflows", path: "/workflows", icon: WorkflowIcon },
  { name: "Executions", path: "/executions", icon: History },
  { name: "Workflow Editor", path: "/editor", icon: PencilRuler },
];

export default function Sidebar() {
  const [isMobileOpen, setIsMobileOpen] = useState(false);
  const location = useLocation();

  // Close the mobile sidebar whenever the route changes.
  useEffect(() => {
    setIsMobileOpen(false);
  }, [location.pathname]);

  return (
    <>
      {/* Mobile menu button */}
      <button
        type="button"
        onClick={() => setIsMobileOpen(true)}
        aria-label="Open navigation menu"
        aria-expanded={isMobileOpen}
        className="md:hidden fixed top-4 left-4 z-40 p-2 rounded-lg
                   bg-slate-900 border border-slate-700 text-white
                   hover:bg-slate-800 transition"
      >
        <Menu size={22} />
      </button>

      {/* Mobile overlay */}
      {isMobileOpen && (
        <button
          type="button"
          aria-label="Close navigation menu"
          onClick={() => setIsMobileOpen(false)}
          className="md:hidden fixed inset-0 z-40 bg-black/60"
        />
      )}

      {/* Sidebar */}
      <aside
        className={`
          fixed md:sticky top-0 left-0 z-50
          w-72 md:w-64 h-screen md:min-h-screen
          shrink-0 bg-slate-950 border-r border-slate-800
          p-5 flex flex-col
          transform transition-transform duration-300 ease-in-out
          md:translate-x-0
          ${isMobileOpen ? "translate-x-0" : "-translate-x-full"}
        `}
      >
        {/* Logo and mobile close button */}
        <div className="flex items-center justify-between mb-12">
          <div className="flex items-center gap-3">
            <div className="bg-blue-600 p-2 rounded-lg">
              <Zap size={22} className="text-white" />
            </div>
            <span className="text-xl font-bold text-white">
              FlowForge
            </span>
          </div>

          <button
            type="button"
            onClick={() => setIsMobileOpen(false)}
            aria-label="Close navigation menu"
            className="md:hidden p-2 rounded-lg text-slate-400
                       hover:bg-slate-800 hover:text-white transition"
          >
            <X size={21} />
          </button>
        </div>

        <p className="text-xs uppercase text-slate-500 mb-4 tracking-wider">
          Workspace
        </p>

        <nav className="space-y-2">
          {navigation.map((item) => {
            const Icon = item.icon;

            return (
              <NavLink
                key={item.path}
                to={item.path}
                end={item.path === "/"}
                onClick={() => setIsMobileOpen(false)}
                className={({ isActive }) =>
                  `w-full flex items-center gap-3 px-4 py-3 rounded-lg
                   text-sm transition ${
                    isActive
                      ? "bg-blue-600/15 text-blue-400"
                      : "text-slate-400 hover:bg-slate-900 hover:text-white"
                  }`
                }
              >
                <Icon size={18} />
                {item.name}
              </NavLink>
            );
          })}
        </nav>

        <div className="mt-auto text-xs text-slate-600">
          FlowForge v1.0
        </div>
      </aside>
    </>
  );
}
