// "Submit Job" runtime plugin. A mount-view UI (runs in the host realm, so it can read
// window.Fuchsia.authHeaders()) that uploads and runs a jar through Flink's gated /jars API. Auth rides
// on those headers, so submit works under token auth, not just cookie sessions.
(function () {
  const F = window.Fuchsia;
  if (!F || !F.registerPlugin) {
    console.warn("[jar-submit] window.Fuchsia missing — host too old?");
    return;
  }

  const authHeaders = () => (F.authHeaders ? F.authHeaders() : {});

  // Flink signals failures as { errors: [...] }; surface that, and tag auth failures with a hint.
  async function api(path, opts = {}) {
    const res = await fetch(path, {
      ...opts,
      headers: { Accept: "application/json", ...authHeaders(), ...(opts.headers || {}) },
    });
    const text = await res.text();
    let body = {};
    if (text) {
      try {
        body = JSON.parse(text);
      } catch {
        body = { message: text };
      }
    }
    if (!res.ok) {
      const msg =
        (Array.isArray(body.errors) && body.errors.join("; ")) ||
        body.error ||
        body.message ||
        `${res.status} ${res.statusText}`;
      const err = new Error(msg);
      err.status = res.status;
      throw err;
    }
    return body;
  }

  const jarIdOf = (filename) => String(filename || "").split("/").pop();

  function errMsg(e, what) {
    let m = `Couldn't ${what}: ${e.message}`;
    if (e.status === 401 || e.status === 403) m += " — sign in with a submit-capable account via the account menu.";
    return m;
  }

  function fmtTime(ms) {
    if (!ms) return "";
    try {
      return new Date(ms).toLocaleString();
    } catch {
      return "";
    }
  }

  function el(tag, attrs, ...kids) {
    const n = document.createElement(tag);
    if (attrs)
      for (const k in attrs) {
        if (attrs[k] == null) continue;
        if (k === "class") n.className = attrs[k];
        else if (k === "text") n.textContent = attrs[k];
        else if (k.startsWith("on") && typeof attrs[k] === "function") n.addEventListener(k.slice(2), attrs[k]);
        else n.setAttribute(k, attrs[k]);
      }
    for (const kid of kids) if (kid != null) n.append(kid.nodeType ? kid : document.createTextNode(kid));
    return n;
  }

  function svg(size, paths) {
    const s = document.createElementNS("http://www.w3.org/2000/svg", "svg");
    s.setAttribute("viewBox", "0 0 16 16");
    s.setAttribute("width", size);
    s.setAttribute("height", size);
    s.innerHTML = paths;
    return s;
  }
  const UPLOAD_PATHS =
    '<path d="M8 10.4V2.8M8 2.8 5.2 5.6M8 2.8l2.8 2.8" fill="none" stroke="currentColor" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round"/>' +
    '<path d="M2.7 9.6v2.6a1 1 0 0 0 1 1h8.6a1 1 0 0 0 1-1V9.6" fill="none" stroke="currentColor" stroke-width="1.4" stroke-linecap="round"/>';

  const HINT = "or click to browse";

  // The drop-zone doubles as the file picker: click or drag-drop to select. It wears the DAG canvas's
  // dot-grid — the jar you drop becomes a dataflow graph. Dropped files can't be written back to a
  // native input, so the File is tracked here.
  function dropZone() {
    const input = el("input", { type: "file", accept: ".jar", style: "display:none" });
    const icon = svg("26", UPLOAD_PATHS);

    const title = el("div", { class: "fjs-drop-title", text: "Drop a .jar here" });
    const hint = el("div", { class: "fjs-drop-hint", text: HINT });
    const empty = el("div", { class: "fjs-drop-body" }, title, hint);

    const fileName = el("div", { class: "fjs-drop-file num" });
    const uploadBtn = el("button", { class: "fjs-btn primary" }, "Upload");
    const clearBtn = el("button", { class: "fjs-btn ghost" }, "Clear");
    const has = el(
      "div",
      { class: "fjs-drop-body", style: "display:none" },
      fileName,
      el("div", { class: "fjs-drop-acts" }, uploadBtn, clearBtn),
    );

    const zone = el("div", { class: "fjs-drop", role: "button", tabindex: "0" }, icon, empty, has, input);

    let current = null;
    let handler = null;
    function set(file) {
      current = file || null;
      zone.classList.toggle("has", !!current);
      empty.style.display = current ? "none" : "";
      has.style.display = current ? "" : "none";
      if (current) fileName.textContent = current.name;
      if (handler) handler(current);
    }

    const browse = () => input.click();
    zone.addEventListener("click", (e) => {
      if (!e.target.closest("button")) browse();
    });
    zone.addEventListener("keydown", (e) => {
      if (e.key === "Enter" || e.key === " ") {
        e.preventDefault();
        browse();
      }
    });
    input.addEventListener("change", () => set(input.files[0] || null));
    zone.addEventListener("dragover", (e) => {
      e.preventDefault();
      zone.classList.add("drag");
    });
    zone.addEventListener("dragleave", () => zone.classList.remove("drag"));
    zone.addEventListener("drop", (e) => {
      e.preventDefault();
      zone.classList.remove("drag");
      const f = e.dataTransfer && e.dataTransfer.files && e.dataTransfer.files[0];
      if (f) {
        input.value = "";
        set(f);
      }
    });
    clearBtn.addEventListener("click", () => {
      input.value = "";
      set(null);
    });

    return {
      el: zone,
      uploadBtn,
      get file() {
        return current;
      },
      reset() {
        input.value = "";
        set(null);
      },
      onChange(fn) {
        handler = fn;
      },
    };
  }

  const STYLE = `
.fjs { flex: 1; overflow-y: auto; padding: 26px 30px 44px; color: var(--ink); font-size: 13.5px; }
.fjs-title { font-family: var(--display); font-size: 19px; font-weight: 600; letter-spacing: -0.01em; margin: 0 0 5px; color: var(--ink); }
.fjs-sub { margin: 0 0 20px; color: var(--ink-3); font-size: 13px; }
.fjs-eyebrow { font-family: var(--mono); font-size: 10.5px; font-weight: 500; letter-spacing: .07em; text-transform: uppercase; color: var(--ink-3); margin-top: 8px; }

.fjs-banner { border-radius: var(--radius-sm); padding: 11px 14px; margin-bottom: 18px; font-size: 13px; }
.fjs-banner.ok { background: var(--ok-soft); color: var(--ok); }
.fjs-banner.err { background: var(--danger-soft); color: var(--danger); }
.fjs-banner a { color: inherit; font-weight: 600; }

/* Hero: the drop-zone wears the DAG's dot-grid. */
.fjs-drop { position: relative; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 8px; min-height: 122px; padding: 22px 24px; text-align: center; cursor: pointer; border: 1.5px dashed var(--line-strong); border-radius: var(--radius); background-color: var(--surface); background-image: radial-gradient(var(--grid-dot) 1.5px, transparent 1.5px); background-size: 14px 14px; background-position: center; transition: border-color .14s ease, background-color .14s ease; }
.fjs-drop:hover, .fjs-drop:focus-visible { border-color: var(--accent); outline: none; }
.fjs-drop.drag { border-color: var(--accent); border-style: solid; background-color: var(--accent-soft); background-image: radial-gradient(var(--accent-line) 1.5px, transparent 1.5px); }
.fjs-drop.has { border-style: solid; border-color: var(--accent-line); }
.fjs-drop > svg { color: var(--ink-3); transition: color .14s ease; }
.fjs-drop:hover > svg, .fjs-drop.has > svg { color: var(--accent); }
.fjs-drop-body { display: flex; flex-direction: column; align-items: center; gap: 6px; }
.fjs-drop-title { font-family: var(--display); font-size: 15px; font-weight: 600; color: var(--ink); }
.fjs-drop-hint { font-size: 12.5px; color: var(--ink-3); }
.fjs-drop-file { font-size: 13px; color: var(--ink); word-break: break-all; }
.fjs-drop-acts { display: flex; gap: 8px; margin-top: 4px; }

.fjs-secrow { display: flex; align-items: center; justify-content: space-between; margin: 26px 2px 10px; }

/* Jars: the host Table idiom — sunken header, mono uppercase labels, hairline rows, hover tint. */
.fjs-panel { background: var(--panel); border: 1px solid var(--line); border-radius: var(--radius); box-shadow: var(--shadow-card); overflow: hidden; }
.fjs-thead { display: flex; align-items: center; gap: 14px; padding: 10px 16px; background: var(--sunken); border-bottom: 1px solid var(--line); }
.fjs-row { display: flex; align-items: center; gap: 14px; padding: 12px 16px; }
.fjs-jar + .fjs-jar { border-top: 1px solid var(--line); }
.fjs-row:hover { background: var(--sunken); }
.fjs-c-name { flex: 1; min-width: 0; }
.fjs-c-when { width: 170px; flex: none; }
.fjs-c-act { width: 168px; flex: none; display: flex; gap: 8px; justify-content: flex-end; }
.fjs-name { font-family: var(--mono); font-size: 12.5px; color: var(--ink); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.fjs-when { font-family: var(--mono); font-size: 12px; color: var(--ink-3); font-variant-numeric: tabular-nums; }
.fjs-empty { padding: 22px 16px; color: var(--ink-3); font-size: 13px; text-align: center; }

/* Run config: a sunken sub-panel, fields labelled with eyebrows. */
.fjs-form { padding: 20px; background: var(--sunken); border-top: 1px solid var(--line); display: flex; flex-direction: column; gap: 16px; }
.fjs-frow { display: flex; gap: 16px; }
.fjs-field { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 8px; padding-top: 8px; }
.fjs-field.narrow { flex: none; width: 180px; }
.fjs-input { border: 1px solid var(--line-strong); background: var(--surface); color: var(--ink); border-radius: var(--radius-sm); padding: 9px 12px; font-size: 13px; line-height: 1.4; width: 100%; box-sizing: border-box; }
.fjs-input:focus { outline: none; border-color: var(--accent); box-shadow: 0 0 0 3px var(--accent-soft); }
/* Drop the number spinner — it reads as clutter next to the other fields. */
.fjs-input[type="number"] { -moz-appearance: textfield; }
.fjs-input[type="number"]::-webkit-outer-spin-button, .fjs-input[type="number"]::-webkit-inner-spin-button { -webkit-appearance: none; margin: 0; }
.fjs-actions { display: flex; justify-content: flex-end; }

.fjs-btn { font-family: var(--body); border: 1px solid var(--line-strong); background: var(--surface); color: var(--ink-2); border-radius: var(--radius-sm); padding: 6px 13px; font-size: 12.5px; cursor: pointer; white-space: nowrap; transition: border-color .12s ease, color .12s ease, background-color .12s ease; }
.fjs-btn:hover:not(:disabled) { border-color: var(--accent-line); color: var(--accent); }
.fjs-btn:disabled { opacity: .5; cursor: default; }
.fjs-btn.primary, .fjs-btn.primary:hover:not(:disabled) { background: var(--accent); border-color: var(--accent); color: #fff; }
.fjs-btn.primary:hover:not(:disabled) { filter: brightness(1.06); }
.fjs-btn.ghost { border-color: transparent; background: transparent; color: var(--ink-3); }
.fjs-btn.ghost:hover:not(:disabled) { color: var(--accent); background: var(--sunken); }
.fjs-btn.danger:hover:not(:disabled) { border-color: var(--danger); color: var(--danger); }
`;

  function ensureStyle() {
    if (document.getElementById("fjs-style")) return;
    const s = document.createElement("style");
    s.id = "fjs-style";
    s.textContent = STYLE;
    document.head.appendChild(s);
  }

  function field(label, input) {
    return el("label", { class: "fjs-field" }, el("span", { class: "fjs-eyebrow", text: label }), input);
  }

  function mount(target) {
    ensureStyle();
    target.innerHTML = "";
    const root = el("div", { class: "fjs" });
    target.appendChild(root);

    const banner = el("div", { class: "fjs-banner", style: "display:none" });
    const say = (kind, msg) => {
      banner.className = "fjs-banner " + kind;
      banner.textContent = msg;
      banner.style.display = "block";
    };
    const clearSay = () => {
      banner.style.display = "none";
    };

    // --- upload (hero drop-zone) ---
    const picker = dropZone();
    picker.uploadBtn.addEventListener("click", async () => {
      const file = picker.file;
      if (!file) return;
      picker.uploadBtn.disabled = true;
      picker.uploadBtn.textContent = "Uploading…";
      clearSay();
      try {
        const fd = new FormData();
        // The multipart field name Flink expects; the browser sets the Content-Type + boundary.
        fd.append("jarfile", file, file.name);
        await api("/jars/upload", { method: "POST", body: fd });
        say("ok", `Uploaded ${file.name}.`);
        picker.reset();
        await refresh();
      } catch (e) {
        say("err", errMsg(e, "upload the jar"));
      } finally {
        picker.uploadBtn.disabled = false;
        picker.uploadBtn.textContent = "Upload";
      }
    });

    // --- jars ---
    const panel = el("div", { class: "fjs-panel" });
    const refreshBtn = el("button", { class: "fjs-btn ghost" }, "Refresh");
    refreshBtn.addEventListener("click", () => refresh());

    function runForm(id, jar) {
      const entry = el("input", { class: "fjs-input", placeholder: "auto (jar manifest)" });
      if (Array.isArray(jar.entry) && jar.entry.length === 1 && jar.entry[0].name) entry.value = jar.entry[0].name;
      const par = el("input", { class: "fjs-input", type: "number", min: "1", placeholder: "default" });
      const args = el("input", { class: "fjs-input", placeholder: "e.g. --input /data/in.txt" });
      const sp = el("input", { class: "fjs-input", placeholder: "s3://… or file:/… (optional)" });
      const runBtn = el("button", { class: "fjs-btn primary" }, "Run");
      runBtn.addEventListener("click", async () => {
        runBtn.disabled = true;
        runBtn.textContent = "Running…";
        clearSay();
        try {
          const b = {};
          if (entry.value.trim()) b.entryClass = entry.value.trim();
          if (args.value.trim()) b.programArgs = args.value.trim();
          if (par.value) b.parallelism = Number(par.value);
          if (sp.value.trim()) b.savepointPath = sp.value.trim();
          const r = await api(`/jars/${encodeURIComponent(id)}/run`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(b),
          });
          banner.className = "fjs-banner ok";
          banner.textContent = "";
          banner.append("Submitted — job ", el("a", { href: `#/jobs/${r.jobid}`, text: r.jobid }), ".");
          banner.style.display = "block";
        } catch (e) {
          say("err", errMsg(e, "run the jar"));
        } finally {
          runBtn.disabled = false;
          runBtn.textContent = "Run";
        }
      });
      return el(
        "div",
        { class: "fjs-form", style: "display:none" },
        el("div", { class: "fjs-frow" }, field("Entry class", entry), (() => { const f = field("Parallelism", par); f.className = "fjs-field narrow"; return f; })()),
        field("Program arguments", args),
        field("Savepoint path", sp),
        el("div", { class: "fjs-actions" }, runBtn),
      );
    }

    function jarRow(jar) {
      const id = jar.id || jarIdOf(jar.name);
      const form = runForm(id, jar);

      const runToggle = el("button", { class: "fjs-btn" }, "Run…");
      runToggle.addEventListener("click", () => {
        const open = form.style.display !== "none";
        form.style.display = open ? "none" : "block";
        runToggle.textContent = open ? "Run…" : "Cancel";
      });
      const delBtn = el("button", { class: "fjs-btn danger" }, "Delete");
      delBtn.addEventListener("click", async () => {
        clearSay();
        try {
          await api(`/jars/${encodeURIComponent(id)}`, { method: "DELETE" });
          await refresh();
        } catch (e) {
          say("err", errMsg(e, "delete the jar"));
        }
      });

      return el(
        "div",
        { class: "fjs-jar" },
        el(
          "div",
          { class: "fjs-row" },
          el("div", { class: "fjs-c-name fjs-name", text: jar.name || id, title: jar.name || id }),
          el("div", { class: "fjs-c-when fjs-when", text: fmtTime(jar.uploaded) }),
          el("div", { class: "fjs-c-act" }, runToggle, delBtn),
        ),
        form,
      );
    }

    async function refresh() {
      panel.innerHTML = "";
      panel.append(el("div", { class: "fjs-empty", text: "Loading…" }));
      try {
        const r = await api("/jars");
        const files = r.files || [];
        panel.innerHTML = "";
        if (!files.length) {
          panel.append(el("div", { class: "fjs-empty", text: "No jars yet. Drop one above to run it." }));
          return;
        }
        panel.append(
          el(
            "div",
            { class: "fjs-thead" },
            el("div", { class: "fjs-c-name fjs-eyebrow", text: "Jar" }),
            el("div", { class: "fjs-c-when fjs-eyebrow", text: "Uploaded" }),
            el("div", { class: "fjs-c-act" }),
          ),
        );
        for (const jar of files) panel.append(jarRow(jar));
      } catch (e) {
        panel.innerHTML = "";
        panel.append(el("div", { class: "fjs-empty", text: errMsg(e, "list jars") }));
      }
    }

    root.append(
      el("h2", { class: "fjs-title", text: "Submit Job" }),
      el("p", { class: "fjs-sub", text: "Upload a program jar and run it on the cluster." }),
      banner,
      picker.el,
      el("div", { class: "fjs-secrow" }, el("span", { class: "fjs-eyebrow", text: "Uploaded jars" }), refreshBtn),
      panel,
    );

    refresh();
    return () => {
      target.innerHTML = "";
    };
  }

  F.registerPlugin({
    id: "jar-submit",
    label: "Submit Job",
    icon: "upload",
    order: 20,
    // Only show it to callers who can actually submit; the gate enforces regardless.
    visible: (id) => {
      const p = (id && id.permissions) || [];
      return p.includes("admin") || p.includes("submit");
    },
    view: { mount },
  });
})();
