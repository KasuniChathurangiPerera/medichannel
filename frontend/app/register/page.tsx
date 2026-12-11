
"use client";

import { useState } from "react";
import Link from "next/link";

const API_URL =
  process.env.NEXT_PUBLIC_API_URL || "http://localhost:8080";

export default function RegisterPage() {
  const [form, setForm] = useState({
    fullName: "",
    nic: "",
    dateOfBirth: "",
    gender: "MALE",
    phone: "",
    email: "",
    address: "",
    password: "",
  });

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState(false);

  function handleChange(
    e: React.ChangeEvent<
      HTMLInputElement | HTMLSelectElement | HTMLTextAreaElement
    >
  ) {
    setForm({ ...form, [e.target.name]: e.target.value });
  }

  async function handleSubmit(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault();
    setError("");
    setSuccess(false);
    setLoading(true);

    try {
      const response = await fetch(`${API_URL}/api/auth/register`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        body: JSON.stringify(form),
      });

      const data = await response.json();

      if (!response.ok) {
        throw new Error(
          data.message ||
            data.detail ||
            "Registration failed. Please check your details."
        );
      }

      setSuccess(true);

      setForm({
        fullName: "",
        nic: "",
        dateOfBirth: "",
        gender: "MALE",
        phone: "",
        email: "",
        address: "",
        password: "",
      });
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : "Unable to connect to the server."
      );
    } finally {
      setLoading(false);
    }
  }

  const inputClass =
    "w-full rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm outline-none transition focus:border-blue-500 focus:ring-2 focus:ring-blue-100";

  return (
    <main className="min-h-screen bg-slate-50 flex items-center justify-center p-5">
      <div className="w-full max-w-2xl bg-white rounded-3xl shadow-sm border border-slate-100 p-6 md:p-9">

        {/* Header */}
        <div className="text-center mb-8">
          <div className="inline-flex items-center justify-center h-14 w-14 rounded-2xl bg-blue-600 text-white text-xl font-bold mb-4">
            MC
          </div>

          <h1 className="text-2xl md:text-3xl font-bold text-slate-900">
            {success ? "Registration Complete" : "Create Patient Account"}
          </h1>

          <p className="text-sm text-slate-500 mt-2">
            {success
              ? "Welcome to MediChannel. Your healthcare journey starts here."
              : "Register with MediChannel to manage your healthcare appointments."}
          </p>
        </div>

        {/* Error Message */}
        {error && !success && (
          <div className="mb-5 rounded-xl bg-red-50 border border-red-200 p-3 text-sm text-red-700">
            {error}
          </div>
        )}

        {/* Success Screen */}
        {success ? (
          <div className="py-8 text-center">

            <div className="flex justify-center mb-6">
              <div className="h-20 w-20 rounded-full bg-emerald-100 flex items-center justify-center">
                <svg
                  className="h-10 w-10 text-emerald-600"
                  fill="none"
                  viewBox="0 0 24 24"
                  stroke="currentColor"
                  strokeWidth={2.5}
                >
                  <path
                    strokeLinecap="round"
                    strokeLinejoin="round"
                    d="M5 13l4 4L19 7"
                  />
                </svg>
              </div>
            </div>

            <h2 className="text-2xl font-bold text-emerald-700">
              Registration Successful!
            </h2>

            <p className="text-slate-600 mt-4 leading-7">
              Your MediChannel patient account has been created successfully.
            </p>

            <p className="text-sm text-slate-500 mt-2">
              You can now log in using your email address and password.
            </p>

            <Link
              href="/login"
              className="inline-flex justify-center items-center w-full mt-8 rounded-xl bg-blue-600 hover:bg-blue-700 text-white font-semibold py-3.5 transition"
            >
              Go to Login
            </Link>

            <p className="text-xs text-slate-400 mt-6">
              Thank you for choosing MediChannel.
            </p>

          </div>
        ) : (

          /* Registration Form */
          <form onSubmit={handleSubmit} className="space-y-5">

            <div>
              <label className="block text-sm font-medium text-slate-700 mb-2">
                Full Name
              </label>

              <input
                name="fullName"
                value={form.fullName}
                onChange={handleChange}
                className={inputClass}
                placeholder="Enter your full name"
                required
                maxLength={150}
              />
            </div>

            <div className="grid md:grid-cols-2 gap-5">
              <div>
                <label className="block text-sm font-medium text-slate-700 mb-2">
                  NIC Number
                </label>

                <input
                  name="nic"
                  value={form.nic}
                  onChange={handleChange}
                  className={inputClass}
                  placeholder="200012345678"
                  pattern="([0-9]{9}[VvXx]|[0-9]{12})"
                  title="Enter a valid 10-character or 12-digit NIC"
                  required
                />
              </div>

              <div>
                <label className="block text-sm font-medium text-slate-700 mb-2">
                  Date of Birth
                </label>

                <input
                  type="date"
                  name="dateOfBirth"
                  value={form.dateOfBirth}
                  onChange={handleChange}
                  className={inputClass}
                  required
                />
              </div>
            </div>

            <div className="grid md:grid-cols-2 gap-5">
              <div>
                <label className="block text-sm font-medium text-slate-700 mb-2">
                  Gender
                </label>

                <select
                  name="gender"
                  value={form.gender}
                  onChange={handleChange}
                  className={inputClass}
                  required
                >
                  <option value="MALE">Male</option>
                  <option value="FEMALE">Female</option>
                  <option value="OTHER">Other</option>
                  <option value="PREFER_NOT_TO_SAY">
                    Prefer not to say
                  </option>
                </select>
              </div>

              <div>
                <label className="block text-sm font-medium text-slate-700 mb-2">
                  Phone Number
                </label>

                <input
                  type="tel"
                  name="phone"
                  value={form.phone}
                  onChange={handleChange}
                  className={inputClass}
                  placeholder="+94771234567"
                  pattern="[+]?[0-9]{9,15}"
                  required
                />
              </div>
            </div>

            <div>
              <label className="block text-sm font-medium text-slate-700 mb-2">
                Email Address
              </label>

              <input
                type="email"
                name="email"
                value={form.email}
                onChange={handleChange}
                className={inputClass}
                placeholder="example@email.com"
                required
                maxLength={254}
              />
            </div>

            <div>
              <label className="block text-sm font-medium text-slate-700 mb-2">
                Home Address
              </label>

              <textarea
                name="address"
                value={form.address}
                onChange={handleChange}
                className={inputClass}
                placeholder="Enter your address"
                rows={3}
                required
              />
            </div>

            <div>
              <label className="block text-sm font-medium text-slate-700 mb-2">
                Password
              </label>

              <input
                type="password"
                name="password"
                value={form.password}
                onChange={handleChange}
                className={inputClass}
                placeholder="Create a password"
                minLength={8}
                maxLength={72}
                required
                autoComplete="new-password"
              />

              <p className="text-xs text-slate-400 mt-2">
                Password must contain at least 8 characters.
              </p>
            </div>

            <button
              type="submit"
              disabled={loading}
              className="w-full rounded-xl bg-blue-600 hover:bg-blue-700 disabled:bg-blue-300 text-white font-semibold py-3.5 transition"
            >
              {loading ? "Creating Account..." : "Create Account"}
            </button>

          </form>
        )}

        {/* Footer */}
        {!success && (
          <p className="text-center text-sm text-slate-500 mt-7">
            Already have an account?{" "}
            <Link
              href="/login"
              className="text-blue-600 font-semibold hover:underline"
            >
              Login
            </Link>
          </p>
        )}

        <p className="text-center text-xs text-slate-400 mt-6">
          MediChannel · Patient Registration
        </p>

      </div>
    </main>
  );
}
