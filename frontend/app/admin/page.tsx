"use client";

import { useEffect, useState } from "react";
import Sidebar from "@/components/Sidebar";
import StatCard from "@/components/StatCard";
import { api } from "@/lib/api";
import { Activity, ShieldCheck, Users } from "lucide-react";

interface AdminDashboard {
  totalUsers: number;
  customerCount: number;
  doctorCount: number;
  managerCount: number;
  adminCount: number;
  activeAccounts: number;
  inactiveAccounts: number;
  lockedAccounts: number;
  totalAuditEvents: number;
}

interface AdminUser {
  userId: string;
  role: string;
  email: string;
  accountStatus: string;
  mustChangePassword: boolean;
  createdAt: string;
}

interface AuditLogItem {
  id: string;
  actorUserId: string | null;
  action: string;
  targetType: string;
  targetId: string | null;
  ipAddress: string | null;
  occurredAt: string;
}

interface PageResult<T> {
  content: T[];
  totalElements: number;
}

interface SpecialisationOption {
  id: string;
  name: string;
}

export default function AdminConsolePage() {
  const [dashboard, setDashboard] = useState<AdminDashboard | null>(null);
  const [users, setUsers] = useState<AdminUser[]>([]);
  const [auditLogs, setAuditLogs] = useState<AuditLogItem[]>([]);
  const [specs, setSpecs] = useState<SpecialisationOption[]>([]);
  const [roleFilter, setRoleFilter] = useState("");
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  const [staffForm, setStaffForm] = useState({
    role: "MANAGER",
    email: "",
    temporaryPassword: "",
    fullName: "",
    slmcRegistrationNo: "",
    specialisationId: "",
    qualifications: "",
    defaultFee: "2500",
  });

  async function load() {
    setError("");
    try {
      const [dash, userPage, logsPage, specList] = await Promise.all([
        api<AdminDashboard>("/api/admin/dashboard"),
        api<PageResult<AdminUser>>(
          `/api/admin/users?size=50${roleFilter ? `&role=${roleFilter}` : ""}`
        ),
        api<PageResult<AuditLogItem>>("/api/admin/audit-logs?size=30"),
        api<SpecialisationOption[]>("/api/public/specialisations"),
      ]);
      setDashboard(dash);
      setUsers(userPage.content);
      setAuditLogs(logsPage.content);
      setSpecs(specList);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to load admin data.");
    }
  }

  useEffect(() => {
    load();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [roleFilter]);

  async function createStaff(e: React.FormEvent) {
    e.preventDefault();
    setError("");
    setMessage("");
    try {
      await api("/api/admin/staff", {
        method: "POST",
        body: JSON.stringify(
          staffForm.role === "DOCTOR"
            ? {
                role: "DOCTOR",
                email: staffForm.email,
                temporaryPassword: staffForm.temporaryPassword,
                fullName: staffForm.fullName,
                slmcRegistrationNo: staffForm.slmcRegistrationNo,
                specialisationId: staffForm.specialisationId,
                qualifications: staffForm.qualifications,
                defaultFee: Number(staffForm.defaultFee),
              }
            : {
                role: "MANAGER",
                email: staffForm.email,
                temporaryPassword: staffForm.temporaryPassword,
              }
        ),
      });
      setMessage("Staff account created (temporary password must be changed on first login).");
      setStaffForm({
        ...staffForm,
        email: "",
        temporaryPassword: "",
        fullName: "",
        slmcRegistrationNo: "",
        qualifications: "",
      });
      await load();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to create staff account.");
    }
  }

  async function toggleStatus(u: AdminUser) {
    setError("");
    try {
      const nextStatus = u.accountStatus === "ACTIVE" ? "INACTIVE" : "ACTIVE";
      await api(`/api/admin/users/${u.userId}/status`, {
        method: "PATCH",
        body: JSON.stringify({ status: nextStatus }),
      });
      await load();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to update status.");
    }
  }

  async function resetPassword(userId: string) {
    const temp = window.prompt("Enter new temporary password (8–72 characters):");
    if (!temp) return;
    setError("");
    try {
      await api(`/api/admin/users/${userId}/reset-password`, {
        method: "POST",
        body: JSON.stringify({ temporaryPassword: temp }),
      });
      setMessage("Staff password reset. User must change password on next login.");
      await load();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to reset password.");
    }
  }

  return (
    <div className="min-h-screen flex bg-slate-50">
      <Sidebar />
      <main className="flex-1 min-w-0">
        <header className="h-[76px] bg-white border-b border-slate-100 px-8 flex items-center">
          <span className="font-semibold text-slate-800">Admin Console</span>
        </header>

        <div className="p-6 md:p-10 max-w-6xl mx-auto space-y-6">
          {error && (
            <div className="rounded-xl bg-red-50 border border-red-200 p-3 text-sm text-red-700">
              {error}
            </div>
          )}
          {message && (
            <div className="rounded-xl bg-emerald-50 border border-emerald-200 p-3 text-sm text-emerald-700">
              {message}
            </div>
          )}

          {dashboard && (
            <div className="grid sm:grid-cols-3 gap-4">
              <StatCard
                title="Total Users"
                value={String(dashboard.totalUsers)}
                detail={`${dashboard.customerCount} Customers · ${dashboard.doctorCount} Doctors · ${dashboard.managerCount} Managers`}
                icon={<Users size={18} />}
              />
              <StatCard
                title="Account Health"
                value={`${dashboard.activeAccounts} Active`}
                detail={`${dashboard.inactiveAccounts} Inactive · ${dashboard.lockedAccounts} Locked`}
                icon={<ShieldCheck size={18} />}
                tone="green"
              />
              <StatCard
                title="Audit Events"
                value={String(dashboard.totalAuditEvents)}
                detail="Append-only security log"
                icon={<Activity size={18} />}
                tone="violet"
              />
            </div>
          )}

          <form onSubmit={createStaff} className="panel p-6 space-y-4">
            <h2 className="font-bold text-slate-900">Create Staff Account (DOCTOR or MANAGER)</h2>
            <div className="grid sm:grid-cols-3 gap-3">
              <select
                value={staffForm.role}
                onChange={(e) => setStaffForm({ ...staffForm, role: e.target.value })}
                className="rounded-xl border border-slate-200 px-3 py-2 text-sm"
              >
                <option value="MANAGER">MANAGER</option>
                <option value="DOCTOR">DOCTOR</option>
              </select>
              <input
                type="email"
                value={staffForm.email}
                onChange={(e) => setStaffForm({ ...staffForm, email: e.target.value })}
                placeholder="Staff email"
                className="rounded-xl border border-slate-200 px-3 py-2 text-sm"
                required
              />
              <input
                type="password"
                value={staffForm.temporaryPassword}
                onChange={(e) => setStaffForm({ ...staffForm, temporaryPassword: e.target.value })}
                placeholder="Temporary password"
                minLength={8}
                className="rounded-xl border border-slate-200 px-3 py-2 text-sm"
                required
              />
            </div>

            {staffForm.role === "DOCTOR" && (
              <div className="grid sm:grid-cols-3 gap-3">
                <input
                  value={staffForm.fullName}
                  onChange={(e) => setStaffForm({ ...staffForm, fullName: e.target.value })}
                  placeholder="Doctor Full Name"
                  className="rounded-xl border border-slate-200 px-3 py-2 text-sm"
                  required
                />
                <input
                  value={staffForm.slmcRegistrationNo}
                  onChange={(e) =>
                    setStaffForm({ ...staffForm, slmcRegistrationNo: e.target.value })
                  }
                  placeholder="SLMC Registration No"
                  className="rounded-xl border border-slate-200 px-3 py-2 text-sm"
                  required
                />
                <select
                  value={staffForm.specialisationId}
                  onChange={(e) => setStaffForm({ ...staffForm, specialisationId: e.target.value })}
                  className="rounded-xl border border-slate-200 px-3 py-2 text-sm"
                  required
                >
                  <option value="">Select Specialisation</option>
                  {specs.map((s) => (
                    <option key={s.id} value={s.id}>
                      {s.name}
                    </option>
                  ))}
                </select>
                <input
                  value={staffForm.qualifications}
                  onChange={(e) => setStaffForm({ ...staffForm, qualifications: e.target.value })}
                  placeholder="Qualifications (e.g. MBBS, MD)"
                  className="rounded-xl border border-slate-200 px-3 py-2 text-sm"
                  required
                />
                <input
                  type="number"
                  min={0}
                  value={staffForm.defaultFee}
                  onChange={(e) => setStaffForm({ ...staffForm, defaultFee: e.target.value })}
                  placeholder="Default Fee (LKR)"
                  className="rounded-xl border border-slate-200 px-3 py-2 text-sm"
                  required
                />
              </div>
            )}

            <button
              type="submit"
              className="rounded-xl bg-blue-600 text-white px-5 py-2.5 text-xs font-semibold"
            >
              Create Staff Account
            </button>
          </form>

          <div className="panel p-6 space-y-4">
            <div className="flex items-center justify-between">
              <h2 className="font-bold text-slate-900">User Accounts</h2>
              <select
                value={roleFilter}
                onChange={(e) => setRoleFilter(e.target.value)}
                className="rounded-xl border border-slate-200 px-3 py-1.5 text-xs"
              >
                <option value="">All roles</option>
                <option value="CUSTOMER">CUSTOMER</option>
                <option value="DOCTOR">DOCTOR</option>
                <option value="MANAGER">MANAGER</option>
                <option value="ADMIN">ADMIN</option>
              </select>
            </div>
            <div className="space-y-2">
              {users.map((u) => (
                <div
                  key={u.userId}
                  className="border border-slate-100 rounded-xl p-3 flex flex-wrap items-center justify-between gap-3 text-xs"
                >
                  <div>
                    <span className="font-bold text-slate-900">{u.email}</span>
                    <span className="ml-2 px-2 py-0.5 rounded-full bg-slate-100 text-slate-700 font-semibold">
                      {u.role}
                    </span>
                    <span className="ml-2 text-slate-500">{u.accountStatus}</span>
                  </div>
                  <div className="flex gap-2">
                    <button
                      type="button"
                      onClick={() => toggleStatus(u)}
                      className="rounded-lg border border-slate-200 px-3 py-1 font-semibold text-slate-700"
                    >
                      {u.accountStatus === "ACTIVE" ? "Deactivate" : "Activate"}
                    </button>
                    {(u.role === "DOCTOR" || u.role === "MANAGER") && (
                      <button
                        type="button"
                        onClick={() => resetPassword(u.userId)}
                        className="rounded-lg border border-blue-200 px-3 py-1 font-semibold text-blue-600"
                      >
                        Reset Password
                      </button>
                    )}
                  </div>
                </div>
              ))}
            </div>
          </div>

          <div className="panel p-6 space-y-3">
            <h2 className="font-bold text-slate-900">Audit Log (Immutable, Non-Medical)</h2>
            <div className="space-y-2 max-h-80 overflow-y-auto text-xs">
              {auditLogs.map((l) => (
                <div key={l.id} className="border-b border-slate-100 pb-2 flex justify-between gap-4">
                  <div>
                    <span className="font-semibold text-slate-800">{l.action}</span> ·{" "}
                    <span className="text-slate-500">{l.targetType}</span>
                    {l.ipAddress ? <span className="text-slate-400"> · {l.ipAddress}</span> : null}
                  </div>
                  <span className="text-slate-400 shrink-0">
                    {new Date(l.occurredAt).toLocaleString("en-LK")}
                  </span>
                </div>
              ))}
            </div>
          </div>
        </div>
      </main>
    </div>
  );
}
