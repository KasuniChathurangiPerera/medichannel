"use client";

import { useEffect, useState } from "react";
import Sidebar from "@/components/Sidebar";
import { ArrowLeft, Megaphone } from "lucide-react";
import Link from "next/link";
import { api } from "@/lib/api";

interface NoticeItem {
  id: string;
  title: string;
  body: string;
  publishedAt: string;
}

export default function NoticesPage() {
  const [notices, setNotices] = useState<NoticeItem[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    api<NoticeItem[]>("/api/public/notices")
      .then(setNotices)
      .catch(() => setNotices([]))
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="min-h-screen flex bg-slate-50">
      <Sidebar />
      <main className="flex-1 min-w-0">
        <header className="h-[76px] bg-white border-b border-slate-100 px-8 flex items-center">
          <Link href="/" className="text-slate-400 hover:text-blue-600">
            <ArrowLeft size={18} />
          </Link>
          <span className="ml-4 font-semibold text-slate-800">
            Hospital Notices
          </span>
        </header>
        <div className="p-6 md:p-10 max-w-4xl mx-auto space-y-4">
          {loading ? (
            <div className="panel p-8 text-center text-sm text-slate-500">
              Loading notices...
            </div>
          ) : notices.length === 0 ? (
            <div className="panel p-8 text-center text-sm text-slate-500">
              No published notices at the moment.
            </div>
          ) : (
            notices.map((n) => (
              <article key={n.id} className="panel p-6">
                <div className="flex items-start gap-3">
                  <div className="h-10 w-10 rounded-xl bg-blue-50 text-blue-600 grid place-items-center shrink-0">
                    <Megaphone size={18} />
                  </div>
                  <div>
                    <h2 className="font-bold text-lg text-slate-900">{n.title}</h2>
                    {n.publishedAt && (
                      <p className="text-xs text-slate-400 mt-1">
                        Published {new Date(n.publishedAt).toLocaleString("en-LK")}
                      </p>
                    )}
                    <p className="text-sm text-slate-600 mt-3 whitespace-pre-line leading-6">
                      {n.body}
                    </p>
                  </div>
                </div>
              </article>
            ))
          )}
        </div>
      </main>
    </div>
  );
}
