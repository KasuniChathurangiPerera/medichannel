"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import Sidebar from "@/components/Sidebar";
import { api } from "@/lib/api";
import { StompClient } from "@/lib/stompClient";
import { CalendarDays, MessageCircle, Star, XCircle } from "lucide-react";

interface AppointmentItem {
  appointmentId: string;
  sessionId: string;
  appointmentNumber: number;
  bookingReference: string;
  appointmentStatus: string;
  paymentStatus: string;
  bookedAt: string;
  sessionDate: string;
  startTime: string;
  estimatedTime: string;
  sessionType: string;
  roomName: string | null;
  feeLkr: number;
  nowServingNumber: number;
  patientsBeforeMe: number;
  doctorName: string;
  sessionStatus: string;
  delayMinutes: number;
  consultationId: string | null;
  consultationEnded: boolean;
  hasFeedback: boolean;
  reason: string;
}

export default function AppointmentsPage() {
  const [appointments, setAppointments] = useState<AppointmentItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [cancelTarget, setCancelTarget] = useState<AppointmentItem | null>(null);
  const [feedbackTarget, setFeedbackTarget] = useState<AppointmentItem | null>(null);
  const [rating, setRating] = useState(5);
  const [comment, setComment] = useState("");
  const [busy, setBusy] = useState(false);

  async function load() {
    setLoading(true);
    try {
      const data = await api<AppointmentItem[]>("/api/appointments/my");
      setAppointments(data);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to load appointments.");
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    load();
    const stomp = new StompClient();
    stomp.connect(() => {
      stomp.subscribe("/topic/public/sessions", () => {
        load();
      });
    });
    return () => stomp.disconnect();
  }, []);

  async function confirmCancel() {
    if (!cancelTarget) return;
    setBusy(true);
    setError("");
    try {
      await api(`/api/appointments/${cancelTarget.appointmentId}/cancel`, {
        method: "POST",
      });
      setCancelTarget(null);
      await load();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Cancellation failed.");
    } finally {
      setBusy(false);
    }
  }

  async function submitFeedback(e: React.FormEvent) {
    e.preventDefault();
    if (!feedbackTarget) return;
    setBusy(true);
    setError("");
    try {
      await api(`/api/customer/appointments/${feedbackTarget.appointmentId}/feedback`, {
        method: "POST",
        body: JSON.stringify({ rating, comment }),
      });
      setFeedbackTarget(null);
      setComment("");
      setRating(5);
      await load();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to submit feedback.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="min-h-screen flex bg-slate-50">
      <Sidebar />
      <main className="flex-1 min-w-0">
        <header className="h-[76px] bg-white border-b border-slate-100 px-8 flex items-center justify-between">
          <span className="font-semibold text-slate-800">My Appointments</span>
          <Link
            href="/doctors"
            className="rounded-xl bg-blue-600 text-white px-4 py-2 text-sm font-semibold"
          >
            Book New
          </Link>
        </header>

        <div className="p-6 md:p-10 max-w-5xl mx-auto space-y-5">
          {error && (
            <div className="rounded-xl bg-red-50 border border-red-200 p-3 text-sm text-red-700">
              {error}
            </div>
          )}

          {loading ? (
            <div className="panel p-8 text-center text-sm text-slate-500">
              Loading appointments...
            </div>
          ) : appointments.length === 0 ? (
            <div className="panel p-8 text-center">
              <CalendarDays size={32} className="mx-auto text-slate-300" />
              <p className="text-sm text-slate-500 mt-3">No appointments yet.</p>
              <Link
                href="/doctors"
                className="inline-block mt-4 text-sm font-semibold text-blue-600"
              >
                Find a doctor →
              </Link>
            </div>
          ) : (
            appointments.map((a) => (
              <div key={a.appointmentId} className="panel p-6 space-y-4">
                <div className="flex flex-wrap items-start justify-between gap-4">
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="font-bold text-lg text-slate-900">
                        {a.doctorName}
                      </span>
                      <span className="text-xs font-semibold px-2.5 py-0.5 rounded-full bg-slate-100 text-slate-700">
                        #{a.appointmentNumber}
                      </span>
                      <span className="text-xs font-mono text-slate-500">
                        {a.bookingReference}
                      </span>
                    </div>
                    <p className="text-xs text-slate-500 mt-1">
                      {a.sessionDate} · {a.startTime.slice(0, 5)} · {a.sessionType}
                      {a.roomName ? ` · ${a.roomName}` : ""} · Est.{" "}
                      {new Date(a.estimatedTime).toLocaleTimeString("en-LK", {
                        hour: "2-digit",
                        minute: "2-digit",
                      })}
                    </p>
                  </div>

                  <div className="flex flex-wrap gap-2">
                    <span className="text-xs font-semibold px-3 py-1 rounded-full bg-blue-50 text-blue-700">
                      {a.appointmentStatus}
                    </span>
                    <span className="text-xs font-semibold px-3 py-1 rounded-full bg-emerald-50 text-emerald-700">
                      Payment: {a.paymentStatus}
                    </span>
                  </div>
                </div>

                {a.sessionStatus === "IN_PROGRESS" &&
                  a.appointmentStatus !== "COMPLETED" &&
                  a.appointmentStatus !== "CANCELLED" &&
                  a.appointmentStatus !== "NO_SHOW" && (
                    <div className="rounded-xl bg-blue-50 border border-blue-100 p-3 flex flex-wrap gap-6 text-xs text-blue-900">
                      <span>
                        Now Serving: <strong>#{a.nowServingNumber}</strong>
                      </span>
                      <span>
                        Patients before you: <strong>{a.patientsBeforeMe}</strong>
                      </span>
                      {a.delayMinutes > 0 && (
                        <span>
                          Delay: <strong>{a.delayMinutes} min</strong>
                        </span>
                      )}
                    </div>
                  )}

                <div className="flex flex-wrap gap-2 pt-2">
                  {a.consultationId && (
                    <Link
                      href={`/consultations/${a.consultationId}`}
                      className="rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-semibold px-4 py-2 flex items-center gap-1.5"
                    >
                      <MessageCircle size={14} />
                      {a.consultationEnded
                        ? "View / Print Summary"
                        : "Join Consultation"}
                    </Link>
                  )}

                  {a.appointmentStatus === "COMPLETED" && !a.hasFeedback && (
                    <button
                      type="button"
                      onClick={() => setFeedbackTarget(a)}
                      className="rounded-xl border border-amber-300 bg-amber-50 text-amber-800 text-xs font-semibold px-4 py-2 flex items-center gap-1.5"
                    >
                      <Star size={14} />
                      Give Feedback
                    </button>
                  )}

                  {a.appointmentStatus === "BOOKED" && a.paymentStatus === "PENDING" && (
                    <button
                      type="button"
                      onClick={() => setCancelTarget(a)}
                      className="rounded-xl border border-red-200 text-red-600 hover:bg-red-50 text-xs font-semibold px-4 py-2 flex items-center gap-1.5"
                    >
                      <XCircle size={14} />
                      Cancel Appointment
                    </button>
                  )}
                </div>
              </div>
            ))
          )}
        </div>

        {cancelTarget && (
          <div className="fixed inset-0 bg-slate-900/40 flex items-center justify-center p-4 z-50">
            <div className="bg-white rounded-2xl p-6 max-w-md w-full space-y-4">
              <h3 className="font-bold text-lg text-slate-900">
                Cancel Appointment?
              </h3>
              <p className="text-sm text-slate-600">
                Cancel appointment #{cancelTarget.appointmentNumber} (
                {cancelTarget.bookingReference}) with {cancelTarget.doctorName}?
              </p>
              <div className="flex justify-end gap-2">
                <button
                  type="button"
                  onClick={() => setCancelTarget(null)}
                  className="px-4 py-2 rounded-xl border border-slate-200 text-sm"
                >
                  Keep
                </button>
                <button
                  type="button"
                  disabled={busy}
                  onClick={confirmCancel}
                  className="px-4 py-2 rounded-xl bg-red-600 text-white text-sm font-semibold"
                >
                  {busy ? "Cancelling..." : "Confirm Cancel"}
                </button>
              </div>
            </div>
          </div>
        )}

        {feedbackTarget && (
          <div className="fixed inset-0 bg-slate-900/40 flex items-center justify-center p-4 z-50">
            <form
              onSubmit={submitFeedback}
              className="bg-white rounded-2xl p-6 max-w-md w-full space-y-4"
            >
              <h3 className="font-bold text-lg text-slate-900">
                Rate Your Visit ({feedbackTarget.doctorName})
              </h3>
              <div>
                <label className="block text-sm font-medium text-slate-700 mb-1">
                  Rating (1–5)
                </label>
                <select
                  value={rating}
                  onChange={(e) => setRating(Number(e.target.value))}
                  className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
                >
                  {[5, 4, 3, 2, 1].map((r) => (
                    <option key={r} value={r}>
                      {r} Star{r > 1 ? "s" : ""}
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-sm font-medium text-slate-700 mb-1">
                  Comment (optional)
                </label>
                <textarea
                  value={comment}
                  onChange={(e) => setComment(e.target.value)}
                  rows={3}
                  maxLength={1000}
                  className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
                />
              </div>
              <div className="flex justify-end gap-2">
                <button
                  type="button"
                  onClick={() => setFeedbackTarget(null)}
                  className="px-4 py-2 rounded-xl border border-slate-200 text-sm"
                >
                  Close
                </button>
                <button
                  type="submit"
                  disabled={busy}
                  className="px-4 py-2 rounded-xl bg-blue-600 text-white text-sm font-semibold"
                >
                  {busy ? "Submitting..." : "Submit"}
                </button>
              </div>
            </form>
          </div>
        )}
      </main>
    </div>
  );
}
