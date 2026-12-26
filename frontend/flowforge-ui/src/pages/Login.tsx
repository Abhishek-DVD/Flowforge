
import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { LogIn, Workflow } from "lucide-react";
import { loginUser } from "../api/authApi";

export default function Login() {
  const navigate = useNavigate();

  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    setError("");

    try {
      const response = await loginUser({ email, password });

      localStorage.setItem("token", response.accessToken);
      localStorage.setItem(
        "user",
        JSON.stringify({
          userId: response.userId,
          email: response.email,
          fullName: response.fullName,
        })
      );

      navigate("/");
    } catch (err) {
      console.error("Login failed:", err);
      setError("Invalid email or password. Please try again.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-slate-950 px-4">
      <div className="w-full max-w-md">
        <form
          onSubmit={handleLogin}
          className="bg-slate-900 border border-slate-700 rounded-2xl p-8 shadow-2xl space-y-6"
        >
          <div className="text-center space-y-3">
            <div className="mx-auto w-14 h-14 rounded-2xl bg-blue-600/20 flex items-center justify-center">
              <Workflow size={30} className="text-blue-400" />
            </div>

            <h1 className="text-3xl font-bold text-white">
              Welcome to FlowForge
            </h1>

            <p className="text-sm text-slate-400">
              Sign in to manage and automate your workflows.
            </p>
          </div>

          <div className="space-y-2">
            <label className="block text-sm font-medium text-slate-200">
              Email address
            </label>
            <input
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              required
              autoComplete="email"
              placeholder="you@example.com"
              className="w-full bg-slate-950 border border-slate-600 rounded-xl px-4 py-3 text-white placeholder:text-slate-500 caret-blue-400 outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-500/20 transition"
            />
          </div>

          <div className="space-y-2">
            <label className="block text-sm font-medium text-slate-200">
              Password
            </label>
            <input
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
              autoComplete="current-password"
              placeholder="Enter your password"
              className="w-full bg-slate-950 border border-slate-600 rounded-xl px-4 py-3 text-white placeholder:text-slate-500 caret-blue-400 outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-500/20 transition"
            />
          </div>

          {error && (
            <p className="text-sm text-red-400 bg-red-500/10 border border-red-500/20 rounded-lg p-3">
              {error}
            </p>
          )}

          <button
            type="submit"
            disabled={loading}
            className="w-full flex items-center justify-center gap-2 bg-blue-600 hover:bg-blue-500 disabled:opacity-50 disabled:cursor-not-allowed text-white font-semibold rounded-xl py-3 transition"
          >
            <LogIn size={18} />
            {loading ? "Signing in..." : "Sign In"}
          </button>

          <p className="text-center text-xs text-slate-500">
            Secure workflow automation platform
          </p>
        </form>
      </div>
    </div>
  );
}
