"use client";

import { useEffect, useState } from "react";
import Sidebar from "@/components/Sidebar";
import StatCard from "@/components/StatCard";
import { api } from "@/lib/api";
import { Activity, CalendarDays, DollarSign, Users } from "lucide-react";

type Tab = "reports" | "reception" | "sessions" | "catalog" | "notices";

interface ReportSummary {
  todaySessions: Array<{
    id: string;
    doctorName: string;
    startTime: string;
    sessionType: string;
    roomName: string | null;
    status: string;
    bookedCount: number;
    maxPatients: number;
    nowServingNumber: number;
    delayMinutes: number;
  }>;
  totalAppointments: number;
  physicalAppointments: number;
  onlineAppointments: number;
  noShowCount: number;
  noShowRatePercent: number;
  totalRevenueLkr: number;
  topDoctors: Array<{
    doctorId: string;
    doctorName: string;
    appointmentCount: number;
    revenueLkr: number;
    averageRating: number;
  }>;
}

interface ReceptionItem {
  appointmentId: string;
  appointmentNumber: number;
  bookingReference: string;
  patientName: string;
  patientPhone: string;
  doctorName: string;
  sessionDate: string;
  startTime: string;
  sessionType: string;
  feeLkr: number;
  appointmentStatus: string;
  paymentStatus: string;
  paymentMethod: string | null;
}

interface SpecialisationItem {
  id: string;
  name: string;
  description: string | null;
  active: boolean;
}

interface RoomItem {
  id: string;
  roomName: string;
  locationNote: string | null;
  active: boolean;
}

interface DoctorItem {
  id: string;
  fullName: string;
  slmcRegistrationNo: string;
  specialisationId: string;
  specialisationName: string;
  qualifications: string;
  defaultFee: number;
  active: boolean;
}

interface SessionItem {
  id: string;
  doctorId: string;
  doctorName: string;
  sessionDate: string;
  startTime: string;
  endTime: string;
  sessionType: string;
  roomName: string | null;
  maxPatients: number;
  bookedCount: number;
  delayMinutes: number;
  status: string;
}

interface NoticeItem {
  id: string;
  title: string;
  body: string;
  published: boolean;
}

interface FeedbackItem {
  id: string;
  doctorName: string;
  rating: number;
  comment: string | null;
  moderationStatus: string;
}

export default function ManagementPage() {
  const [tab, setTab] = useState<Tab>("reports");
  const [error, setError] = useState("");
  const [reports, setReports] = useState<ReportSummary | null>(null);
  const [reception, setReception] = useState<ReceptionItem[]>([]);
  const [receptionQuery, setReceptionQuery] = useState("");
  const [receptionDate, setReceptionDate] = useState("");
  const [sessions, setSessions] = useState<SessionItem[]>([]);
  const [doctors, setDoctors] = useState<DoctorItem[]>([]);
  const [rooms, setRooms] = useState<RoomItem[]>([]);
  const [specs, setSpecs] = useState<SpecialisationItem[]>([]);
  const [notices, setNotices] = useState<NoticeItem[]>([]);
  const [feedback, setFeedback] = useState<FeedbackItem[]>([]);

  // Forms
  const [specName, setSpecName] = useState("");
  const [roomName, setRoomName] = useState("");
  const [roomNote, setRoomNote] = useState("");
  const [noticeTitle, setNoticeTitle] = useState("");
  const [noticeBody, setNoticeBody] = useState("");
  const [noticePublished, setNoticePublished] = useState(true);
  const [sessionForm, setSessionForm] = useState({
    doctorId: "",
    sessionDate: "",
    startTime: "09:00",
    endTime: "12:00",
    sessionType: "PHYSICAL",
    roomId: "",
    maxPatients: 20,
    minutesPerPatient: 10,
    feeLkr: 2500,
  });
  const [walkIn, setWalkIn] = useState({
    sessionId: "",
    fullName: "",
    nic: "",
    phone: "",
  });

  async function loadAll() {
    setError("");
    try {
      const [rep, rec, sess, docs, rms, sps, nots, fbs] = await Promise.all([
        api<ReportSummary>("/api/manager/reports/summary"),
        api<ReceptionItem[]>(
          `/api/manager/reception/appointments?query=${encodeURIComponent(receptionQuery)}${
            receptionDate ? `&date=${receptionDate}` : ""
          }`
        ),
        api<SessionItem[]>("/api/manager/sessions"),
        api<DoctorItem[]>("/api/manager/doctors"),
        api<RoomItem[]>("/api/manager/rooms"),
        api<SpecialisationItem[]>("/api/manager/specialisations"),
        api<NoticeItem[]>("/api/manager/notices"),
        api<FeedbackItem[]>("/api/manager/feedback"),
      ]);
      setReports(rep);
      setReception(rec);
      setSessions(sess);
      setDoctors(docs);
      setRooms(rms);
      setSpecs(sps);
      setNotices(nots);
      setFeedback(fbs);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to load manager data.");
    }
  }

  useEffect(() => {
    loadAll();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  async function run(fn: () => Promise<unknown>) {
    setError("");
    try {
      await fn();
      await loadAll();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Operation failed.");
    }
  }

  return (
    <div className="min-h-screen flex bg-slate-50">
      <Sidebar />
      <main className="flex-1 min-w-0">
        <header className="h-[76px] bg-white border-b border-slate-100 px-8 flex items-center justify-between">
          <span className="font-semibold text-slate-800">Manager Workspace</span>
          <div className="flex flex-wrap gap-2">
            {(["reports", "reception", "sessions", "catalog", "notices"] as Tab[]).map((t) => (
              <button
                key={t}
                type="button"
                onClick={() => setTab(t)}
                className={`px-3 py-1.5 rounded-xl text-xs font-semibold capitalize ${
                  tab === t
                    ? "bg-blue-600 text-white"
                    : "bg-slate-100 text-slate-600 hover:bg-slate-200"
                }`}
              >
                {t}
              </button>
            ))}
          </div>
        </header>

        <div className="p-6 md:p-10 max-w-6xl mx-auto space-y-6">
          {error && (
            <div className="rounded-xl bg-red-50 border border-red-200 p-3 text-sm text-red-700">
              {error}
            </div>
          )}

          {tab === "reports" && reports && (
            <div className="space-y-6">
              <div className="grid sm:grid-cols-2 lg:grid-cols-4 gap-4">
                <StatCard
                  title="Total Appointments"
                  value={String(reports.totalAppointments)}
                  detail={`${reports.physicalAppointments} Physical · ${reports.onlineAppointments} Online`}
                  icon={<CalendarDays size={18} />}
                />
                <StatCard
                  title="Revenue (Paid)"
                  value={`LKR ${Number(reports.totalRevenueLkr).toLocaleString("en-LK")}`}
                  detail="Verified payments"
                  icon={<DollarSign size={18} />}
                  tone="green"
                />
                <StatCard
                  title="No-Show Rate"
                  value={`${reports.noShowRatePercent}%`}
                  detail={`${reports.noShowCount} no-shows`}
                  icon={<Users size={18} />}
                  tone="amber"
                />
                <StatCard
                  title="Today's Sessions"
                  value={String(reports.todaySessions.length)}
                  detail="Live status"
                  icon={<Activity size={18} />}
                  tone="violet"
                />
              </div>

              <div className="panel p-6">
                <h2 className="font-bold text-slate-900 mb-4">Top Doctors & Ratings</h2>
                <div className="space-y-2 text-sm">
                  {reports.topDoctors.map((d) => (
                    <div
                      key={d.doctorId}
                      className="flex items-center justify-between border-b border-slate-100 pb-2"
                    >
                      <span className="font-semibold text-slate-800">{d.doctorName}</span>
                      <span className="text-xs text-slate-500">
                        {d.appointmentCount} appts · LKR{" "}
                        {Number(d.revenueLkr).toLocaleString("en-LK")} · ★ {d.averageRating}
                      </span>
                    </div>
                  ))}
                </div>
              </div>
            </div>
          )}

          {tab === "reception" && (
            <div className="space-y-6">
              <div className="panel p-5 flex flex-wrap gap-3 items-center">
                <input
                  value={receptionQuery}
                  onChange={(e) => setReceptionQuery(e.target.value)}
                  placeholder="Search booking ref, patient name, or phone"
                  className="flex-1 min-w-[220px] rounded-xl border border-slate-200 px-3 py-2 text-sm"
                />
                <input
                  type="date"
                  value={receptionDate}
                  onChange={(e) => setReceptionDate(e.target.value)}
                  className="rounded-xl border border-slate-200 px-3 py-2 text-sm"
                />
                <button
                  type="button"
                  onClick={loadAll}
                  className="rounded-xl bg-blue-600 text-white px-4 py-2 text-xs font-semibold"
                >
                  Search
                </button>
              </div>

              <div className="panel p-5 space-y-4">
                <h2 className="font-bold text-slate-900">Patient Bookings (Patient-wise)</h2>
                {reception.length === 0 ? (
                  <p className="text-xs text-slate-400">No appointments found.</p>
                ) : (
                  Object.entries(
                    reception.reduce<Record<string, ReceptionItem[]>>((acc, item) => {
                      const key = `${item.patientName} (${item.patientPhone})`;
                      acc[key] = acc[key] || [];
                      acc[key].push(item);
                      return acc;
                    }, {})
                  ).map(([patientLabel, items]) => (
                    <div key={patientLabel} className="border border-slate-200 rounded-2xl p-4 space-y-3">
                      <div className="flex items-center justify-between border-b border-slate-100 pb-2">
                        <span className="font-bold text-sm text-slate-900">{patientLabel}</span>
                        <span className="text-xs font-semibold text-blue-600">
                          {items.length} booking{items.length > 1 ? "s" : ""}
                        </span>
                      </div>
                      <div className="space-y-2">
                        {items.map((r) => (
                          <div
                            key={r.appointmentId}
                            className="bg-slate-50 rounded-xl p-3 flex flex-wrap items-center justify-between gap-3"
                          >
                            <div>
                              <div className="font-semibold text-xs text-slate-900">
                                #{r.appointmentNumber} · {r.doctorName} ({r.bookingReference})
                              </div>
                              <div className="text-xs text-slate-500 mt-0.5">
                                {r.sessionDate} {r.startTime.slice(0, 5)} · {r.sessionType} ·{" "}
                                {r.appointmentStatus} · {r.paymentStatus}{" "}
                                {r.paymentMethod ? `(${r.paymentMethod})` : ""}
                              </div>
                            </div>
                            <div className="flex flex-wrap gap-2">
                              {r.appointmentStatus === "BOOKED" && (
                                <button
                                  type="button"
                                  onClick={() =>
                                    run(() =>
                                      api(`/api/manager/reception/appointments/${r.appointmentId}/arrive`, {
                                        method: "POST",
                                      })
                                    )
                                  }
                                  className="rounded-lg bg-emerald-600 text-white px-3 py-1.5 text-xs font-semibold"
                                >
                                  Mark Arrived
                                </button>
                              )}
                              {r.paymentStatus === "PENDING" && r.appointmentStatus !== "CANCELLED" && (
                                <>
                                  <button
                                    type="button"
                                    onClick={() =>
                                      run(() =>
                                        api(`/api/manager/reception/appointments/${r.appointmentId}/payment`, {
                                          method: "POST",
                                          body: JSON.stringify({ paymentStatus: "PAID", paymentMethod: "CASH" }),
                                        })
                                      )
                                    }
                                    className="rounded-lg bg-blue-600 text-white px-3 py-1.5 text-xs font-semibold"
                                  >
                                    Pay Cash
                                  </button>
                                  <button
                                    type="button"
                                    onClick={() =>
                                      run(() =>
                                        api(`/api/manager/reception/appointments/${r.appointmentId}/payment`, {
                                          method: "POST",
                                          body: JSON.stringify({ paymentStatus: "PAID", paymentMethod: "CARD" }),
                                        })
                                      )
                                    }
                                    className="rounded-lg border border-blue-600 text-blue-600 px-3 py-1.5 text-xs font-semibold"
                                  >
                                    Pay Card
                                  </button>
                                </>
                              )}
                            </div>
                          </div>
                        ))}
                      </div>
                    </div>
                  ))
                )}
              </div>

              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  run(() =>
                    api("/api/manager/reception/walk-in", {
                      method: "POST",
                      body: JSON.stringify(walkIn),
                    })
                  );
                }}
                className="panel p-5 space-y-3"
              >
                <h2 className="font-bold text-slate-900">Walk-in Booking</h2>
                <div className="grid sm:grid-cols-2 lg:grid-cols-4 gap-3">
                  <select
                    value={walkIn.sessionId}
                    onChange={(e) => setWalkIn({ ...walkIn, sessionId: e.target.value })}
                    className="rounded-xl border border-slate-200 px-3 py-2 text-sm"
                    required
                  >
                    <option value="">Select Session</option>
                    {sessions
                      .filter((s) => s.status === "OPEN" || s.status === "IN_PROGRESS")
                      .map((s) => (
                        <option key={s.id} value={s.id}>
                          {s.doctorName} ({s.sessionDate} {s.startTime.slice(0, 5)})
                        </option>
                      ))}
                  </select>
                  <input
                    value={walkIn.fullName}
                    onChange={(e) => setWalkIn({ ...walkIn, fullName: e.target.value })}
                    placeholder="Patient Full Name"
                    className="rounded-xl border border-slate-200 px-3 py-2 text-sm"
                    required
                  />
                  <input
                    value={walkIn.nic}
                    onChange={(e) => setWalkIn({ ...walkIn, nic: e.target.value })}
                    placeholder="NIC"
                    className="rounded-xl border border-slate-200 px-3 py-2 text-sm"
                    required
                  />
                  <input
                    value={walkIn.phone}
                    onChange={(e) => setWalkIn({ ...walkIn, phone: e.target.value })}
                    placeholder="Phone (+9477...)"
                    className="rounded-xl border border-slate-200 px-3 py-2 text-sm"
                    required
                  />
                </div>
                <button
                  type="submit"
                  className="rounded-xl bg-blue-600 text-white px-4 py-2 text-xs font-semibold"
                >
                  Book Walk-In
                </button>
              </form>
            </div>
          )}

          {tab === "sessions" && (
            <div className="space-y-6">
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  run(() =>
                    api("/api/manager/sessions", {
                      method: "POST",
                      body: JSON.stringify({
                        ...sessionForm,
                        roomId: sessionForm.sessionType === "PHYSICAL" ? sessionForm.roomId : null,
                      }),
                    })
                  );
                }}
                className="panel p-5 space-y-3"
              >
                <h2 className="font-bold text-slate-900">Create Session</h2>
                <div className="grid sm:grid-cols-3 gap-3">
                  <select
                    value={sessionForm.doctorId}
                    onChange={(e) => setSessionForm({ ...sessionForm, doctorId: e.target.value })}
                    className="rounded-xl border border-slate-200 px-3 py-2 text-sm"
                    required
                  >
                    <option value="">Select Doctor</option>
                    {doctors.map((d) => (
                      <option key={d.id} value={d.id}>
                        {d.fullName}
                      </option>
                    ))}
                  </select>
                  <input
                    type="date"
                    value={sessionForm.sessionDate}
                    onChange={(e) => setSessionForm({ ...sessionForm, sessionDate: e.target.value })}
                    className="rounded-xl border border-slate-200 px-3 py-2 text-sm"
                    required
                  />
                  <select
                    value={sessionForm.sessionType}
                    onChange={(e) => setSessionForm({ ...sessionForm, sessionType: e.target.value })}
                    className="rounded-xl border border-slate-200 px-3 py-2 text-sm"
                  >
                    <option value="PHYSICAL">PHYSICAL</option>
                    <option value="ONLINE">ONLINE</option>
                  </select>
                  <input
                    type="time"
                    value={sessionForm.startTime}
                    onChange={(e) => setSessionForm({ ...sessionForm, startTime: e.target.value })}
                    className="rounded-xl border border-slate-200 px-3 py-2 text-sm"
                    required
                  />
                  <input
                    type="time"
                    value={sessionForm.endTime}
                    onChange={(e) => setSessionForm({ ...sessionForm, endTime: e.target.value })}
                    className="rounded-xl border border-slate-200 px-3 py-2 text-sm"
                    required
                  />
                  {sessionForm.sessionType === "PHYSICAL" && (
                    <select
                      value={sessionForm.roomId}
                      onChange={(e) => setSessionForm({ ...sessionForm, roomId: e.target.value })}
                      className="rounded-xl border border-slate-200 px-3 py-2 text-sm"
                      required
                    >
                      <option value="">Select Room</option>
                      {rooms.map((r) => (
                        <option key={r.id} value={r.id}>
                          {r.roomName}
                        </option>
                      ))}
                    </select>
                  )}
                </div>
                <button
                  type="submit"
                  className="rounded-xl bg-blue-600 text-white px-4 py-2 text-xs font-semibold"
                >
                  Create Session
                </button>
              </form>

              <div className="panel p-5 space-y-3">
                <h2 className="font-bold text-slate-900">All Sessions</h2>
                {sessions.map((s) => (
                  <div
                    key={s.id}
                    className="border border-slate-100 rounded-xl p-4 flex flex-wrap items-center justify-between gap-3"
                  >
                    <div>
                      <div className="font-semibold text-sm text-slate-900">
                        {s.doctorName} · {s.sessionDate} ({s.startTime.slice(0, 5)}–{s.endTime.slice(0, 5)})
                      </div>
                      <div className="text-xs text-slate-500">
                        {s.sessionType} {s.roomName ? `· ${s.roomName}` : ""} · {s.bookedCount}/
                        {s.maxPatients} · {s.status} · Delay {s.delayMinutes}m
                      </div>
                    </div>
                    {s.status !== "CANCELLED" && s.status !== "COMPLETED" && (
                      <div className="flex gap-2">
                        <button
                          type="button"
                          onClick={() =>
                            run(() =>
                              api(`/api/manager/sessions/${s.id}/delay`, {
                                method: "POST",
                                body: JSON.stringify({ delayMinutes: s.delayMinutes + 15 }),
                              })
                            )
                          }
                          className="rounded-lg border border-amber-300 text-amber-700 px-3 py-1.5 text-xs font-semibold"
                        >
                          +15m Delay
                        </button>
                        <button
                          type="button"
                          onClick={() =>
                            run(() => api(`/api/manager/sessions/${s.id}/cancel`, { method: "POST" }))
                          }
                          className="rounded-lg border border-red-200 text-red-600 px-3 py-1.5 text-xs font-semibold"
                        >
                          Cancel Session
                        </button>
                      </div>
                    )}
                  </div>
                ))}
              </div>
            </div>
          )}

          {tab === "catalog" && (
            <div className="grid md:grid-cols-2 gap-6">
              <div className="panel p-5 space-y-4">
                <h2 className="font-bold text-slate-900">Specialisations</h2>
                <form
                  onSubmit={(e) => {
                    e.preventDefault();
                    run(() =>
                      api("/api/manager/specialisations", {
                        method: "POST",
                        body: JSON.stringify({ name: specName }),
                      })
                    ).then(() => setSpecName(""));
                  }}
                  className="flex gap-2"
                >
                  <input
                    value={specName}
                    onChange={(e) => setSpecName(e.target.value)}
                    placeholder="New specialisation"
                    className="flex-1 rounded-xl border border-slate-200 px-3 py-2 text-sm"
                    required
                  />
                  <button className="rounded-xl bg-blue-600 text-white px-4 py-2 text-xs font-semibold">
                    Add
                  </button>
                </form>
                <ul className="space-y-1 text-sm text-slate-700">
                  {specs.map((s) => (
                    <li key={s.id} className="border-b border-slate-100 py-1.5">
                      {s.name}
                    </li>
                  ))}
                </ul>
              </div>

              <div className="panel p-5 space-y-4">
                <h2 className="font-bold text-slate-900">Rooms</h2>
                <form
                  onSubmit={(e) => {
                    e.preventDefault();
                    run(() =>
                      api("/api/manager/rooms", {
                        method: "POST",
                        body: JSON.stringify({ roomName, locationNote: roomNote }),
                      })
                    ).then(() => {
                      setRoomName("");
                      setRoomNote("");
                    });
                  }}
                  className="flex gap-2"
                >
                  <input
                    value={roomName}
                    onChange={(e) => setRoomName(e.target.value)}
                    placeholder="Room name"
                    className="flex-1 rounded-xl border border-slate-200 px-3 py-2 text-sm"
                    required
                  />
                  <input
                    value={roomNote}
                    onChange={(e) => setRoomNote(e.target.value)}
                    placeholder="Floor / note"
                    className="flex-1 rounded-xl border border-slate-200 px-3 py-2 text-sm"
                  />
                  <button className="rounded-xl bg-blue-600 text-white px-4 py-2 text-xs font-semibold">
                    Add
                  </button>
                </form>
                <ul className="space-y-1 text-sm text-slate-700">
                  {rooms.map((r) => (
                    <li key={r.id} className="border-b border-slate-100 py-1.5">
                      {r.roomName} {r.locationNote ? `(${r.locationNote})` : ""}
                    </li>
                  ))}
                </ul>
              </div>
            </div>
          )}

          {tab === "notices" && (
            <div className="grid md:grid-cols-2 gap-6">
              <div className="panel p-5 space-y-4">
                <h2 className="font-bold text-slate-900">Hospital Notices</h2>
                <form
                  onSubmit={(e) => {
                    e.preventDefault();
                    run(() =>
                      api("/api/manager/notices", {
                        method: "POST",
                        body: JSON.stringify({
                          title: noticeTitle,
                          body: noticeBody,
                          published: noticePublished,
                        }),
                      })
                    ).then(() => {
                      setNoticeTitle("");
                      setNoticeBody("");
                    });
                  }}
                  className="space-y-2"
                >
                  <input
                    value={noticeTitle}
                    onChange={(e) => setNoticeTitle(e.target.value)}
                    placeholder="Notice title"
                    className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
                    required
                  />
                  <textarea
                    value={noticeBody}
                    onChange={(e) => setNoticeBody(e.target.value)}
                    placeholder="Notice body"
                    rows={3}
                    className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
                    required
                  />
                  <label className="flex items-center gap-2 text-xs text-slate-600">
                    <input
                      type="checkbox"
                      checked={noticePublished}
                      onChange={(e) => setNoticePublished(e.target.checked)}
                    />
                    Publish immediately
                  </label>
                  <button className="rounded-xl bg-blue-600 text-white px-4 py-2 text-xs font-semibold">
                    Save Notice
                  </button>
                </form>
                <div className="space-y-2">
                  {notices.map((n) => (
                    <div key={n.id} className="border border-slate-100 rounded-xl p-3 text-xs flex justify-between">
                      <div>
                        <div className="font-bold text-slate-900">{n.title}</div>
                        <div className="text-slate-500">{n.published ? "Published" : "Draft"}</div>
                      </div>
                      <button
                        type="button"
                        onClick={() =>
                          run(() => api(`/api/manager/notices/${n.id}`, { method: "DELETE" }))
                        }
                        className="text-red-600 font-semibold"
                      >
                        Delete
                      </button>
                    </div>
                  ))}
                </div>
              </div>

              <div className="panel p-5 space-y-4">
                <h2 className="font-bold text-slate-900">Feedback Moderation</h2>
                <div className="space-y-2">
                  {feedback.map((f) => (
                    <div key={f.id} className="border border-slate-100 rounded-xl p-3 text-xs space-y-2">
                      <div className="flex justify-between">
                        <span className="font-bold text-slate-900">
                          {f.doctorName} · ★ {f.rating}
                        </span>
                        <span className="text-slate-500">{f.moderationStatus}</span>
                      </div>
                      {f.comment && <p className="text-slate-600">{f.comment}</p>}
                      <div className="flex gap-2">
                        <button
                          type="button"
                          onClick={() =>
                            run(() =>
                              api(`/api/manager/feedback/${f.id}`, {
                                method: "PATCH",
                                body: JSON.stringify({ status: "APPROVED" }),
                              })
                            )
                          }
                          className="text-emerald-700 font-semibold"
                        >
                          Approve
                        </button>
                        <button
                          type="button"
                          onClick={() =>
                            run(() =>
                              api(`/api/manager/feedback/${f.id}`, {
                                method: "PATCH",
                                body: JSON.stringify({ status: "HIDDEN" }),
                              })
                            )
                          }
                          className="text-amber-700 font-semibold"
                        >
                          Hide
                        </button>
                        <button
                          type="button"
                          onClick={() =>
                            run(() => api(`/api/manager/feedback/${f.id}`, { method: "DELETE" }))
                          }
                          className="text-red-600 font-semibold"
                        >
                          Delete
                        </button>
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            </div>
          )}
        </div>
      </main>
    </div>
  );
}
