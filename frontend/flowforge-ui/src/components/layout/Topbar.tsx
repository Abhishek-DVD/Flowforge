
import { Bell, Search, LogOut } from "lucide-react";
import { useNavigate } from "react-router-dom";

export default function Topbar() {
  const navigate = useNavigate();

  const user = JSON.parse(localStorage.getItem("user") || "{}");

  const handleLogout = () => {
    localStorage.removeItem("token");
    localStorage.removeItem("user");
    navigate("/login", { replace: true });
  };

  return (
    <header className="min-h-16 w-full border-b border-slate-800
                       flex items-center justify-between gap-3
                       px-4 sm:px-6 lg:px-8 py-3">

      {/* Search */}
      <div className="flex items-center gap-2 bg-slate-900
                      px-3 sm:px-4 py-2 rounded-lg
                      flex-1 min-w-0 max-w-80">
        <Search size={17} className="text-slate-500 shrink-0" />
        <input
          placeholder="Search workflows..."
          className="bg-transparent outline-none text-sm text-white
                     placeholder:text-slate-500 w-full min-w-0"
        />
      </div>

      {/* User actions */}
      <div className="flex items-center gap-3 sm:gap-5 shrink-0">

        <button
          type="button"
          aria-label="Notifications"
          className="text-slate-400 hover:text-white transition"
        >
          <Bell size={20} />
        </button>

        <span className="hidden sm:block text-sm text-slate-300
                         max-w-36 truncate">
          {user.fullName || "User"}
        </span>

        <div
          className="w-9 h-9 rounded-full bg-blue-600
                     flex items-center justify-center
                     text-white font-semibold shrink-0"
          title={user.fullName || "User"}
        >
          {(user.fullName || "U").charAt(0).toUpperCase()}
        </div>

        <button
          type="button"
          onClick={handleLogout}
          title="Logout"
          aria-label="Logout"
          className="flex items-center gap-2 text-slate-400
                     hover:text-red-400 transition"
        >
          <LogOut size={18} />
          <span className="hidden sm:inline text-sm">Logout</span>
        </button>
      </div>
    </header>
  );
}
