"use client";

import { useEffect, useState } from "react";
import { useParams, useRouter } from "next/navigation";
import Link from "next/link";
import Sidebar from "@/components/Sidebar";
import { ArrowLeft, CalendarDays, Clock, MapPin, Video } from "lucide-react";
import { api, getSessionAuth } from "@/lib/api";
import { StompClient } from "@/lib/stompClient";

interface SessionDetail {
  doctorId: string;
  doctorName: string;
  slmcRegistrationNo: string;
  specialisation: string;
  qualifications: string;
  bio: string | null;
  sessionId: string;
  sessionDate: string;
  startTime: string;
  endTime: string;
  sessionType: string;
  roomName: string | null;
  locationNote: string | null;
  feeLkr: number;
  maxPatients: number;
  bookedAppointments: number;
  availableAppointments: number;
  delayMinutes: number;
  sessionStatus: string;
}

interface BookingResult {
  appointmentId: string;
  appointmentNumber: number;
  bookingReference: string;
  estimatedTime: string;
  sessionType: string;
  roomName: string | null;
  feeLkr: number;
}

export default function SessionDetailPage() {
  const { id } = useParams<{ id: string }>();
  const router = useRouter();
  const [session, setSession] = useState<SessionDetail | null>(null);
  const [reason, setReason] = useState("");
  const [loading, setLoading] = useState(true);
  const [booking, setBooking] = useState(false);
  const [error, setError] = useState("");
  const [booked, setBooked] = useState<BookingResult | null>(null);
  const auth = getSessionAuth();

  useEffect(() => {
    api<SessionDetail>(`/api/public/sessions/${id}`)
      .then(setSession)
      .catch((err) => setError(err instanceof Error ? err.message : "Failed to load session."))
      .finally(() => setLoading(false));

    const stomp = new StompClient();
    stomp.connect(() => {
      stomp.subscribe(`/topic/public/sessions/${id}`, (raw) => {
        try {
          const update = JSON.parse(raw);
          setSession((prev) =>
            prev
              ? {
                  ...prev,
                  sessionStatus: update.sessionStatus,
                  bookedAppointments: update.bookedAppointments,
                  availableAppointments: update.availableAppointments,
                  delayMinutes: update.delayMinutes,
                }
              : prev
          );
        } catch {
          // ignore
        }
      });
    });

    return () => stomp.disconnect();
  }, [id]);

  async function handleBook(e: React.FormEvent) {
    e.preventDefault();
    if (!auth) {
      router.push("/login");
      return;
    }
    setError("");
    setBooking(true);
    try {
      const res = await api<BookingResult>("/api/appointments", {
        method: "POST",
        body: JSON.stringify({ sessionId: id, reason }),
      });
      setBooked(res);
      setReason("");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Booking failed.");
    } finally {
      setBooking(false);
    }
  }

  return (
    <div className="min-h-screen flex bg-slate-50">
      <Sidebar />
      <main className="flex-1 min-w-0">
        <header className="h-[76px] bg-white border-b border-slate-100 px-8 flex items-center">
          <Link href="/doctors" className="text-slate-400 hover:text-blue-600">
            <ArrowLeft size={18} />
          </Link>
          <span className="ml-4 font-semibold text-slate-800">
            Session Details & Booking
          </span>
        </header>

        <div className="p-6 md:p-10 max-w-3xl mx-auto space-y-6">
          {loading ? (
            <div className="panel p-8 text-center text-sm text-slate-500">
              Loading session...
            </div>
          ) : !session ? (
            <div className="panel p-8 text-center text-sm text-red-600">
              {error || "Session not found."}
            </div>
          ) : (
            <>
              <div className="panel p-6 md:p-8">
                <div className="flex flex-wrap items-start justify-between gap-4">
                  <div>
                    <h1 className="text-2xl font-bold text-slate-900">
                      {session.doctorName}
                    </h1>
                    <p className="text-blue-600 font-medium text-sm mt-1">
                      {session.specialisation} · SLMC {session.slmcRegistrationNo}
                    </p>
                    <p className="text-xs text-slate-500 mt-1">
                      {session.qualifications}
                    </p>
                  </div>
                  <div className="text-right">
                    <span className="inline-block rounded-full px-3 py-1 text-xs font-semibold bg-emerald-50 text-emerald-700">
                      {session.availableAppointments} / {session.maxPatients} left
                    </span>
                    <div className="text-lg font-bold text-slate-900 mt-2">
                      LKR {Number(session.feeLkr).toLocaleString("en-LK")}
                    </div>
                  </div>
                </div>

                <div className="grid sm:grid-cols-3 gap-4 mt-6 pt-5 border-t border-slate-100 text-sm text-slate-600">
                  <div className="flex items-center gap-2">
                    <CalendarDays size={16} className="text-slate-400" />
                    {session.sessionDate}
                  </div>
                  <div className="flex items-center gap-2">
                    <Clock size={16} className="text-slate-400" />
                    {session.startTime.slice(0, 5)} – {session.endTime.slice(0, 5)}
                  </div>
                  <div className="flex items-center gap-2">
                    {session.sessionType === "ONLINE" ? (
                      <Video size={16} className="text-slate-400" />
                    ) : (
                      <MapPin size={16} className="text-slate-400" />
                    )}
                    {session.sessionType === "ONLINE"
                      ? "Online consultation"
                      : `${session.roomName || "Room"} ${session.locationNote || ""}`}
                  </div>
                </div>

                {session.delayMinutes > 0 && (
                  <div className="mt-4 rounded-xl bg-amber-50 border border-amber-200 p-3 text-xs text-amber-800">
                    Session is currently delayed by {session.delayMinutes} minutes.
                  </div>
                )}
              </div>

              {booked ? (
                <div className="panel p-6 md:p-8 border-emerald-200 bg-emerald-50/40">
                  <h2 className="text-xl font-bold text-emerald-800">
                    Appointment Confirmed
                  </h2>
                  <div className="grid sm:grid-cols-2 gap-4 mt-4 text-sm">
                    <div>
                      <span className="text-slate-500">Booking Reference:</span>{" "}
                      <strong className="text-slate-900">{booked.bookingReference}</strong>
                    </div>
                    <div>
                      <span className="text-slate-500">Appointment Number:</span>{" "}
                      <strong className="text-slate-900">#{booked.appointmentNumber}</strong>
                    </div>
                    <div>
                      <span className="text-slate-500">Estimated Time:</span>{" "}
                      <strong className="text-slate-900">
                        {new Date(booked.estimatedTime).toLocaleTimeString("en-LK", {
                          hour: "2-digit",
                          minute: "2-digit",
                        })}
                      </strong>
                    </div>
                    <div>
                      <span className="text-slate-500">Location:</span>{" "}
                      <strong className="text-slate-900">
                        {booked.sessionType === "ONLINE" ? "Online" : booked.roomName || "Physical"}
                      </strong>
                    </div>
                  </div>
                  <Link
                    href="/appointments"
                    className="inline-block mt-6 rounded-xl bg-blue-600 text-white px-5 py-2.5 text-sm font-semibold"
                  >
                    View My Appointments
                  </Link>
                </div>
              ) : auth?.role === "CUSTOMER" || !auth ? (
                <form onSubmit={handleBook} className="panel p-6 md:p-8 space-y-4">
                  <h2 className="font-bold text-lg text-slate-900">
                    Book Appointment
                  </h2>
                  {error && (
                    <div className="rounded-xl bg-red-50 border border-red-200 p-3 text-sm text-red-700">
                      {error}
                    </div>
                  )}
                  <div>
                    <label className="block text-sm font-medium text-slate-700 mb-2">
                      Reason for visit
                    </label>
                    <textarea
                      value={reason}
                      onChange={(e) => setReason(e.target.value)}
                      rows={3}
                      maxLength={1000}
                      required
                      placeholder="Briefly describe your symptoms or reason for consultation"
                      className="w-full rounded-xl border border-slate-200 px-4 py-3 text-sm outline-none focus:border-blue-500"
                    />
                  </div>
                  <button
                    type="submit"
                    disabled={booking || session.availableAppointments <= 0}
                    className="rounded-xl bg-blue-600 hover:bg-blue-700 disabled:bg-slate-300 text-white font-semibold px-6 py-3 text-sm"
                  >
                    {!auth
                      ? "Login to Book"
                      : booking
                      ? "Booking..."
                      : "Confirm Booking"}
                  </button>
                </form>
              ) : null}
            </>
          )}
        </div>
      </main>
    </div>
  );
}
