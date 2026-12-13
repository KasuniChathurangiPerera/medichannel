"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import Sidebar from "@/components/Sidebar";
import { api } from "@/lib/api";

interface DoctorSession {
  sessionId: string;
  sessionDate: string;
  startTime: string;
  endTime: string;
  sessionType: string;
  roomName: string | null;
  maxPatients: number;
  bookedCount: number;
  delayMinutes: number;
  status: string;
  nowServingNumber: number;
}

interface PatientEntry {
  appointmentId: string;
  appointmentNumber: number;
  bookingReference: string;
  patientName: string;
  sessionType: string;
  appointmentStatus: string;
  paymentStatus: string;
  checkedInAt: string | null;
  reasonForVisit: string;
  consultationId: string | null;
  consultationEnded: boolean;
}

export default function DoctorConsolePage() {
  const router = useRouter();
  const [sessions, setSessions] = useState<DoctorSession[]>([]);
  const [selectedId, setSelectedId] = useState<string>("");
  const [patients, setPatients] = useState<PatientEntry[]>([]);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function loadSessions() {
    try {
      const list = await api<DoctorSession[]>("/api/doctor/sessions");
      setSessions(list);
      if (!selectedId && list.length > 0) {
        setSelectedId(list[0].sessionId);
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to load sessions.");
    }
  }

  async function loadPatients(sessionId: string) {
    if (!sessionId) return;
    try {
      const list = await api<PatientEntry[]>(`/api/doctor/sessions/${sessionId}/patients`);
      setPatients(list);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to load patients.");
    }
  }

  useEffect(() => {
    loadSessions();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    if (selectedId) loadPatients(selectedId);
  }, [selectedId]);

  async function runAction(fn: () => Promise<unknown>) {
    setBusy(true);
    setError("");
    try {
      await fn();
      await loadSessions();
      if (selectedId) await loadPatients(selectedId);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Action failed.");
    } finally {
      setBusy(false);
    }
  }

  async function openConsultation(appointmentId: string) {
    setBusy(true);
    setError("");
    try {
      const res = await api<{ consultationId: string }>(
        `/api/doctor/appointments/${appointmentId}/consultation`,
        { method: "POST" }
      );
      router.push(`/consultations/${res.consultationId}`);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to open consultation.");
    } finally {
      setBusy(false);
    }
  }

  const activeSession = sessions.find((s) => s.sessionId === selectedId);

  return (
    <div className="min-h-screen flex bg-slate-50">
      <Sidebar />
      <main className="flex-1 min-w-0">
        <header className="h-[76px] bg-white border-b border-slate-100 px-8 flex items-center">
          <span className="font-semibold text-slate-800">Doctor Console</span>
        </header>

        <div className="p-6 md:p-10 max-w-6xl mx-auto space-y-6">
          {error && (
            <div className="rounded-xl bg-red-50 border border-red-200 p-3 text-sm text-red-700">
              {error}
            </div>
          )}

          <div className="grid lg:grid-cols-[340px_1fr] gap-6">
            <section className="panel p-5 space-y-3">
              <h2 className="font-bold text-slate-900">My Sessions</h2>
              {sessions.length === 0 ? (
                <p className="text-xs text-slate-400">No sessions assigned.</p>
              ) : (
                sessions.map((s) => (
                  <button
                    key={s.sessionId}
                    type="button"
                    onClick={() => setSelectedId(s.sessionId)}
                    className={`w-full text-left rounded-xl p-3 border transition ${
                      selectedId === s.sessionId
                        ? "border-blue-500 bg-blue-50/50"
                        : "border-slate-100 hover:bg-slate-50"
                    }`}
                  >
                    <div className="flex justify-between text-xs font-semibold">
                      <span>{s.sessionDate}</span>
                      <span className="text-blue-600">{s.status}</span>
                    </div>
                    <div className="text-xs text-slate-500 mt-1">
                      {s.startTime.slice(0, 5)}–{s.endTime.slice(0, 5)} · {s.sessionType}
                      {s.roomName ? ` · ${s.roomName}` : ""}
                    </div>
                    <div className="text-[11px] text-slate-400 mt-1">
                      {s.bookedCount}/{s.maxPatients} booked · Serving #{s.nowServingNumber}
                    </div>
                  </button>
                ))
              )}
            </section>

            <section className="panel p-6 space-y-5">
              {activeSession ? (
                <>
                  <div className="flex flex-wrap items-center justify-between gap-3 pb-4 border-b border-slate-100">
                    <div>
                      <h2 className="font-bold text-lg text-slate-900">
                        {activeSession.sessionDate} · {activeSession.startTime.slice(0, 5)} (
                        {activeSession.sessionType})
                      </h2>
                      <p className="text-xs text-slate-500">
                        Status: <strong>{activeSession.status}</strong> · Now Serving:{" "}
                        <strong>#{activeSession.nowServingNumber}</strong>
                      </p>
                    </div>
                    <div className="flex flex-wrap gap-2">
                      {(activeSession.status === "OPEN" ||
                        activeSession.status === "SCHEDULED") && (
                        <button
                          type="button"
                          disabled={busy}
                          onClick={() =>
                            runAction(() =>
                              api(`/api/doctor/sessions/${activeSession.sessionId}/start`, {
                                method: "POST",
                              })
                            )
                          }
                          className="rounded-xl bg-emerald-600 text-white px-4 py-2 text-xs font-semibold"
                        >
                          Start Session
                        </button>
                      )}
                      {activeSession.status === "IN_PROGRESS" && (
                        <>
                          <button
                            type="button"
                            disabled={busy}
                            onClick={() =>
                              runAction(() =>
                                api(`/api/doctor/sessions/${activeSession.sessionId}/call-next`, {
                                  method: "POST",
                                })
                              )
                            }
                            className="rounded-xl bg-blue-600 text-white px-4 py-2 text-xs font-semibold"
                          >
                            Call Next Patient
                          </button>
                          <button
                            type="button"
                            disabled={busy}
                            onClick={() =>
                              runAction(() =>
                                api(`/api/doctor/sessions/${activeSession.sessionId}/end`, {
                                  method: "POST",
                                })
                              )
                            }
                            className="rounded-xl border border-slate-300 text-slate-700 px-4 py-2 text-xs font-semibold"
                          >
                            End Session
                          </button>
                        </>
                      )}
                    </div>
                  </div>

                  <div className="space-y-3">
                    {patients.length === 0 ? (
                      <p className="text-sm text-slate-400 py-6 text-center">
                        No patients booked for this session.
                      </p>
                    ) : (
                      patients.map((p) => (
                        <div
                          key={p.appointmentId}
                          className="border border-slate-100 rounded-xl p-4 space-y-2"
                        >
                          <div className="flex flex-wrap items-center justify-between gap-2">
                            <div>
                              <span className="font-bold text-slate-900">
                                #{p.appointmentNumber} {p.patientName}
                              </span>
                              <span className="ml-2 text-xs font-mono text-slate-400">
                                {p.bookingReference}
                              </span>
                            </div>
                            <div className="flex gap-2 text-xs">
                              <span className="px-2.5 py-0.5 rounded-full bg-blue-50 text-blue-700 font-semibold">
                                {p.appointmentStatus}
                              </span>
                              <span className="px-2.5 py-0.5 rounded-full bg-slate-100 text-slate-600">
                                {p.paymentStatus}
                              </span>
                            </div>
                          </div>
                          <p className="text-xs text-slate-600">
                            <strong>Reason:</strong> {p.reasonForVisit}
                          </p>
                          <div className="flex flex-wrap gap-2 pt-1">
                            {p.appointmentStatus !== "COMPLETED" &&
                              p.appointmentStatus !== "CANCELLED" &&
                              p.appointmentStatus !== "NO_SHOW" && (
                                <>
                                  <button
                                    type="button"
                                    disabled={busy}
                                    onClick={() => openConsultation(p.appointmentId)}
                                    className="rounded-lg bg-indigo-600 text-white px-3 py-1.5 text-xs font-semibold"
                                  >
                                    {p.consultationId ? "Open Consultation" : "Start Consultation"}
                                  </button>
                                  <button
                                    type="button"
                                    disabled={busy}
                                    onClick={() =>
                                      runAction(() =>
                                        api(`/api/doctor/appointments/${p.appointmentId}/complete`, {
                                          method: "POST",
                                        })
                                      )
                                    }
                                    className="rounded-lg bg-emerald-600 text-white px-3 py-1.5 text-xs font-semibold"
                                  >
                                    Mark Completed
                                  </button>
                                  <button
                                    type="button"
                                    disabled={busy}
                                    onClick={() =>
                                      runAction(() =>
                                        api(`/api/doctor/appointments/${p.appointmentId}/no-show`, {
                                          method: "POST",
                                        })
                                      )
                                    }
                                    className="rounded-lg border border-red-200 text-red-600 px-3 py-1.5 text-xs font-semibold"
                                  >
                                    No-Show
                                  </button>
                                </>
                              )}
                            {p.consultationId && p.appointmentStatus === "COMPLETED" && (
                              <button
                                type="button"
                                onClick={() => router.push(`/consultations/${p.consultationId}`)}
                                className="rounded-lg border border-slate-200 text-slate-700 px-3 py-1.5 text-xs font-semibold"
                              >
                                View Summary
                              </button>
                            )}
                          </div>
                        </div>
                      ))
                    )}
                  </div>
                </>
              ) : (
                <p className="text-sm text-slate-400">Select a session to view patients.</p>
              )}
            </section>
          </div>
        </div>
      </main>
    </div>
  );
}
