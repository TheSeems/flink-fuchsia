import type { Identity, Permission } from "./types";

export function can(id: Identity | null, perm: Permission): boolean {
  if (!id) return false;
  return id.permissions.includes(perm) || id.permissions.includes("admin");
}

/** Human-readable reason shown in a tooltip when an action is locked. */
export function denyReason(perm: Permission): string {
  const labels: Record<Permission, string> = {
    view: "view this",
    logs: "view logs",
    cancel: "cancel jobs",
    stop: "stop jobs with a savepoint",
    savepoint: "trigger savepoints",
    rescale: "rescale jobs",
    submit: "submit jobs",
    admin: "perform admin actions",
  };
  return `You don't have permission to ${labels[perm]}.`;
}
