
"use client";

import { useEffect, useMemo, useState } from "react";
import type { FormEvent } from "react";
import Sidebar from "@/components/Sidebar";
import { StompClient } from "@/lib/stompClient";
import {
  ArrowLeft,
  Search,
  UserRound,
  CalendarDays,
  Clock,
  MapPin,
  RefreshCw,
  X,
} from "lucide-react";
import Link from "next/link";

const API_URL =
  process.env.NEXT_PUBLIC_API_URL || "http://localhost:8080";

interface DoctorSession {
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

export default function Page() {
  const [name, setName] = useState("");
  const [specialisation, setSpecialisation] = useState("");
  const [date, setDate] = useState("");
  const [sessionType, setSessionType] = useState("");

  const [doctors, setDoctors] = useState<DoctorSession[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  // Load doctor sessions from Spring Boot API
  useEffect(() => {
    const controller = new AbortController();

    async function loadDoctors() {
      setLoading(true);
      setError("");

      try {
        const response = await fetch(
          `${API_URL}/api/public/doctors`,
          {
            method: "GET",
            headers: {
              Accept: "application/json",
            },
            signal: controller.signal,
          }
        );

        if (!response.ok) {
          throw new Error(`Server returned ${response.status}`);
        }

        const data: DoctorSession[] = await response.json();

        if (!Array.isArray(data)) {
          throw new Error("Invalid response from server.");
        }

        setDoctors(data);
      } catch (err) {
        if (err instanceof Error && err.name === "AbortError") {
          return;
        }

        setError(
          "Unable to connect to the server. Please check whether the backend is running."
        );

        setDoctors([]);
      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      }
    }

    loadDoctors();

    const stomp = new StompClient();
    stomp.connect(() => {
      stomp.subscribe("/topic/public/sessions", (raw) => {
        try {
          const update = JSON.parse(raw);
          setDoctors((prev) =>
            prev.map((d) =>
              d.sessionId === update.sessionId
                ? {
                    ...d,
                    bookedAppointments: update.bookedAppointments,
                    availableAppointments: update.availableAppointments,
                    delayMinutes: update.delayMinutes,
                    sessionStatus: update.sessionStatus,
                  }
                : d
            )
          );
        } catch {
          // ignore
        }
      });
    });

    return () => {
      controller.abort();
      stomp.disconnect();
    };
  }, []);

  // Automatically get available specialisations and doctor names
  const specialisations = useMemo(() => {
    return Array.from(
      new Set(
        doctors
          .map((doctor) => doctor.specialisation)
          .filter(Boolean)
      )
    ).sort();
  }, [doctors]);

  const doctorNames = useMemo(() => {
    return Array.from(
      new Set(
        doctors
          .map((doctor) => doctor.doctorName)
          .filter(Boolean)
      )
    ).sort();
  }, [doctors]);

  // Filter doctor sessions on the frontend
  const filteredDoctors = useMemo(() => {
    return doctors.filter((doctor) => {
      const matchesName =
        doctor.doctorName
          .toLowerCase()
          .includes(name.trim().toLowerCase());

      const matchesSpecialisation =
        !specialisation ||
        doctor.specialisation === specialisation;

      const matchesDate =
        !date || doctor.sessionDate === date;

      const matchesSessionType =
        !sessionType || doctor.sessionType === sessionType;

      return (
        matchesName &&
        matchesSpecialisation &&
        matchesDate &&
        matchesSessionType
      );
    });
  }, [doctors, name, specialisation, date, sessionType]);

  function handleSearch(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
  }

  function clearFilters() {
    setName("");
    setSpecialisation("");
    setDate("");
    setSessionType("");
  }

  function formatDate(value: string) {
    const parsedDate = new Date(`${value}T00:00:00`);

    if (Number.isNaN(parsedDate.getTime())) {
      return value;
    }

    return parsedDate.toLocaleDateString("en-LK", {
      day: "2-digit",
      month: "short",
      year: "numeric",
    });
  }

  function formatTime(value: string) {
    return value.slice(0, 5);
  }

  function isBookingClosed(doctor: DoctorSession) {
    if (doctor.availableAppointments <= 0) return true;
    if (doctor.sessionStatus !== "OPEN" && doctor.sessionStatus !== "IN_PROGRESS") {
      return true;
    }
    const start = new Date(`${doctor.sessionDate}T${doctor.startTime}`);
    if (Number.isNaN(start.getTime())) return false;
    const cutoffMinutes = doctor.sessionType === "ONLINE" ? 30 : 60;
    const cutoff = new Date(start.getTime() - cutoffMinutes * 60 * 1000);
    return Date.now() >= cutoff.getTime();
  }

  return (
    <div className="min-h-screen flex bg-slate-50">
      <Sidebar />

      <main className="flex-1 min-w-0">
        {/* Header */}
        <header className="h-[76px] bg-white border-b border-slate-100 px-6 md:px-8 flex items-center">
          <Link
            href="/"
            className="text-slate-400 hover:text-blue-600"
          >
            <ArrowLeft size={18} />
          </Link>

          <span className="ml-4 font-semibold text-slate-800">
            Find a doctor
          </span>
        </header>

        <div className="p-6 md:p-10 max-w-6xl mx-auto">
          {/* Page Heading */}
          <div className="mb-7">
            <h1 className="text-3xl font-bold text-slate-900">
              Find Your Doctor
            </h1>

            <p className="text-slate-500 mt-2">
              Search doctors and find available consultation sessions.
            </p>
          </div>

          {/* Search Form */}
          <form
            onSubmit={handleSearch}
            className="bg-white rounded-2xl border border-slate-100 shadow-sm p-6 md:p-8"
          >
            <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
              {/* Doctor Name */}
              <div>
                <label className="block text-sm font-semibold text-slate-700 mb-2">
                  Doctor Name
                </label>

                <div className="relative">
                  <UserRound
                    className="absolute left-3 top-3 text-slate-400"
                    size={19}
                  />

                  <input
                    type="text"
                    list="doctor-names-list"
                    value={name}
                    onChange={(e) => setName(e.target.value)}
                    placeholder="Select or type doctor's name"
                    className="w-full border border-slate-200 rounded-xl py-3 pl-10 pr-4 outline-none focus:ring-2 focus:ring-blue-100 focus:border-blue-500"
                  />
                  <datalist id="doctor-names-list">
                    {doctorNames.map((docName) => (
                      <option key={docName} value={docName} />
                    ))}
                  </datalist>
                </div>
              </div>

              {/* Specialisation */}
              <div>
                <label className="block text-sm font-semibold text-slate-700 mb-2">
                  Specialisation
                </label>

                <select
                  value={specialisation}
                  onChange={(e) => setSpecialisation(e.target.value)}
                  className="w-full border border-slate-200 rounded-xl py-3 px-4 bg-white outline-none focus:ring-2 focus:ring-blue-100 focus:border-blue-500"
                >
                  <option value="">All specialisations</option>

                  {specialisations.map((item) => (
                    <option key={item} value={item}>
                      {item}
                    </option>
                  ))}
                </select>
              </div>

              {/* Session Date */}
              <div>
                <label className="block text-sm font-semibold text-slate-700 mb-2">
                  Session Date
                </label>

                <div className="relative">
                  <CalendarDays
                    className="absolute left-3 top-3 text-slate-400"
                    size={19}
                  />

                  <input
                    type="date"
                    value={date}
                    onChange={(e) => setDate(e.target.value)}
                    className="w-full border border-slate-200 rounded-xl py-3 pl-10 pr-4 outline-none focus:ring-2 focus:ring-blue-100 focus:border-blue-500"
                  />
                </div>
              </div>

              {/* Session Type */}
              <div>
                <label className="block text-sm font-semibold text-slate-700 mb-2">
                  Session Type
                </label>

                <select
                  value={sessionType}
                  onChange={(e) => setSessionType(e.target.value)}
                  className="w-full border border-slate-200 rounded-xl py-3 px-4 bg-white outline-none focus:ring-2 focus:ring-blue-100 focus:border-blue-500"
                >
                  <option value="">All session types</option>
                  <option value="PHYSICAL">Physical</option>
                  <option value="ONLINE">Online</option>
                </select>
              </div>
            </div>

            {/* Buttons */}
            <div className="mt-7 flex flex-wrap items-center gap-3">
              <button
                type="submit"
                disabled={loading}
                className="px-8 py-3 rounded-xl bg-blue-600 hover:bg-blue-700 text-white font-semibold flex items-center justify-center gap-2 disabled:opacity-60"
              >
                <Search size={18} />
                Search Doctors
              </button>

              <button
                type="button"
                onClick={clearFilters}
                className="px-6 py-3 rounded-xl border border-slate-200 text-slate-600 hover:bg-slate-50 font-semibold flex items-center gap-2"
              >
                <X size={17} />
                Clear Filters
              </button>
            </div>
          </form>

          {/* Search Results */}
          <section className="mt-9">
            <div className="flex flex-wrap items-center justify-between gap-3 mb-5">
              <div>
                <h2 className="text-xl font-bold text-slate-900">
                  Search Results
                </h2>

                {!loading && !error && (
                  <p className="text-sm text-slate-500 mt-1">
                    {filteredDoctors.length} session(s) found
                  </p>
                )}
              </div>

              <button
                type="button"
                onClick={() => window.location.reload()}
                disabled={loading}
                className="text-sm text-blue-600 hover:text-blue-800 flex items-center gap-2 disabled:opacity-50"
              >
                <RefreshCw size={15} />
                Refresh
              </button>
            </div>

            {/* Loading */}
            {loading && (
              <div className="bg-white border border-slate-100 rounded-2xl p-10 text-center">
                <RefreshCw
                  size={30}
                  className="mx-auto text-blue-600 animate-spin"
                />

                <p className="text-slate-500 mt-3">
                  Loading doctors...
                </p>
              </div>
            )}

            {/* Error */}
            {!loading && error && (
              <div className="bg-red-50 border border-red-200 text-red-700 p-5 rounded-xl">
                {error}

                <button
                  type="button"
                  onClick={() => window.location.reload()}
                  className="block mt-3 font-semibold underline"
                >
                  Try again
                </button>
              </div>
            )}

            {/* No Results */}
            {!loading && !error && filteredDoctors.length === 0 && (
              <div className="bg-white border border-slate-100 rounded-2xl p-8 text-center">
                <Search
                  size={32}
                  className="mx-auto text-slate-300"
                />

                <h3 className="font-semibold text-slate-800 mt-3">
                  No doctors or sessions found
                </h3>

                <p className="text-sm text-slate-500 mt-2">
                  Try different search filters or check back later.
                </p>

                <button
                  type="button"
                  onClick={clearFilters}
                  className="mt-4 text-sm font-semibold text-blue-600 hover:text-blue-800"
                >
                  Clear all filters
                </button>
              </div>
            )}

            {/* Doctor Session Cards */}
            {!loading && !error && (
              <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
                {filteredDoctors.map((doctor) => (
                  <article
                    key={doctor.sessionId}
                    className="bg-white border border-slate-100 rounded-2xl p-6 shadow-sm hover:shadow-md transition-shadow"
                  >
                    {/* Doctor Details */}
                    <div className="flex items-start gap-4">
                      <div className="h-12 w-12 rounded-xl bg-blue-50 text-blue-600 grid place-items-center shrink-0">
                        <UserRound size={24} />
                      </div>

                      <div className="min-w-0">
                        <h3 className="font-bold text-lg text-slate-900">
                          {doctor.doctorName}
                        </h3>

                        <p className="text-blue-600 text-sm font-medium">
                          {doctor.specialisation}
                        </p>

                        <p className="text-xs text-slate-500 mt-1">
                          {doctor.qualifications}
                        </p>
                      </div>
                    </div>

                    {/* Session Information */}
                    <div className="mt-5 space-y-3 text-sm text-slate-600">
                      <p className="flex gap-2 items-center">
                        <CalendarDays
                          size={17}
                          className="text-slate-400 shrink-0"
                        />
                        {formatDate(doctor.sessionDate)}
                      </p>

                      <p className="flex gap-2 items-center">
                        <Clock
                          size={17}
                          className="text-slate-400 shrink-0"
                        />
                        {formatTime(doctor.startTime)} -{" "}
                        {formatTime(doctor.endTime)}
                      </p>

                      <p className="flex gap-2 items-center">
                        <MapPin
                          size={17}
                          className="text-slate-400 shrink-0"
                        />

                        {doctor.sessionType === "ONLINE"
                          ? "Online consultation"
                          : `${doctor.roomName || "Room not specified"} ${
                              doctor.locationNote || ""
                            }`}
                      </p>
                    </div>

                    {/* Session Type and Status */}
                    <div className="mt-4 flex flex-wrap gap-2">
                      <span
                        className={`text-xs font-semibold px-3 py-1 rounded-full ${
                          doctor.sessionType === "ONLINE"
                            ? "bg-purple-50 text-purple-700"
                            : "bg-blue-50 text-blue-700"
                        }`}
                      >
                        {doctor.sessionType === "ONLINE"
                          ? "Online"
                          : "Physical"}
                      </span>

                      <span className="text-xs font-semibold px-3 py-1 rounded-full bg-emerald-50 text-emerald-700">
                        {doctor.sessionStatus}
                      </span>
                    </div>

                    {/* Fee and Availability */}
                    <div className="mt-5 pt-4 border-t border-slate-100 flex items-center justify-between gap-3">
                      <div>
                        <p className="text-xs text-slate-400">
                          Consultation Fee
                        </p>

                        <p className="font-bold text-slate-900">
                          LKR{" "}
                          {Number(doctor.feeLkr).toLocaleString("en-LK")}
                        </p>
                      </div>

                      <div className="text-right">
                        <p className="text-xs text-slate-400">
                          Available Appointments
                        </p>

                        <p className="font-bold text-emerald-600">
                          {doctor.availableAppointments} /{" "}
                          {doctor.maxPatients}
                        </p>
                      </div>
                    </div>

                    {/* Delay Information & Action */}
                    <div className="mt-3 flex items-center justify-between gap-3">
                      <p className="text-xs text-slate-400">
                        {doctor.delayMinutes > 0
                          ? `Session delayed by ${doctor.delayMinutes} minutes`
                          : "No reported session delay"}
                      </p>
                      {isBookingClosed(doctor) ? (
                        <button
                          type="button"
                          disabled
                          className="rounded-xl bg-slate-200 text-slate-500 text-xs font-semibold px-4 py-2 cursor-not-allowed"
                        >
                          {doctor.availableAppointments <= 0 ? "Session Full" : "Booking Closed"}
                        </button>
                      ) : (
                        <Link
                          href={`/sessions/${doctor.sessionId}`}
                          className="rounded-xl bg-blue-600 hover:bg-blue-700 text-white text-xs font-semibold px-4 py-2 transition"
                        >
                          View & Book →
                        </Link>
                      )}
                    </div>
                  </article>
                ))}
              </div>
            )}
          </section>
        </div>
      </main>
    </div>
  );
}
