// Log browsing: the available sources (JM + each TaskManager), their files, and file contents.
import { get, headers } from "./http";
import type { Identity } from "../types";

export async function logSources(id: Identity): Promise<{ key: string; label: string; base: string }[]> {
  const tms = await get<any>("/taskmanagers", id.user).catch(() => ({ taskmanagers: [] }));
  return [
    { key: "jm", label: "Job Manager", base: "/jobmanager" },
    ...(tms.taskmanagers ?? []).map((t: any) => ({
      key: t.id,
      label: `TaskManager · ${String(t.id).split(":")[0]}`,
      base: `/taskmanagers/${t.id}`,
    })),
  ];
}

export async function logFiles(id: Identity, base: string): Promise<{ name: string; size: number }[]> {
  const d = await get<any>(`${base}/logs`, id.user);
  return d.logs ?? [];
}

export async function logContent(id: Identity, base: string, name: string): Promise<string> {
  const res = await fetch(`${base}/logs/${name}`, { headers: headers(id.user) });
  if (res.status === 403) throw new Error("403");
  if (!res.ok) throw new Error(String(res.status));
  return res.text();
}
