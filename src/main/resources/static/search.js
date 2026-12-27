/* key-tools are extension for the KeY theorem prover.
 * Copyright (C) 2021  Alexander Weigl
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * For the complete terms of the GNU General Public License, please see this URL:
 * http://www.gnu.org/licenses/gpl-2.0.html
 *
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
(() => {
  "use strict";
  let entries = null;
  let results = [], selected = -1;

  const box = document.getElementById("search");
  const out = document.getElementById("search-results");
  if (!box || !out) return;

  const esc = (s) => s.replace(/[&<>"']/g, (c) =>
    ({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]));
  const badge = (t) => `<span class="symbol ${t.toLowerCase()}">${t}</span>`;
  const link = (e, i) =>
    `<a id="search-hit-${i}" role="option" href="${esc(e.page)}${e.anchor ? "#" + esc(e.anchor) : ""}" class="search-hit">${badge(e.type)} ${esc(e.name)}</a>`;

  function render(q) {
    if (!entries) return;
    const ql = q.toLowerCase();
    results = ql
      ? entries.filter((e) => e.name.toLowerCase().includes(ql) ||
                           e.category.toLowerCase().includes(ql)).slice(0, 20)
      : [];
    selected = -1;
    out.innerHTML = results.map(link).join("");
    box.setAttribute("aria-expanded", results.length ? "true" : "false");
    box.removeAttribute("aria-activedescendant");
  }

  function move(d) {
    if (!results.length) return;
    selected = (selected + d + results.length) % results.length;
    [...out.querySelectorAll("a")].forEach((a, i) => {
      a.classList.toggle("selected", i === selected);
      if (i === selected) {
        a.scrollIntoView({ block: "nearest" });
        box.setAttribute("aria-activedescendant", a.id);
      }
    });
  }

  fetch("search.json")
    .then((r) => (r.ok ? r.json() : Promise.reject(r.status)))
    .then((j) => { entries = j; })
    .catch(() => { box.style.display = "none"; out.style.display = "none"; });

  box.addEventListener("input", () => render(box.value));
  box.addEventListener("keydown", (ev) => {
    if (ev.key === "ArrowDown") { ev.preventDefault(); move(1); }
    else if (ev.key === "ArrowUp") { ev.preventDefault(); move(-1); }
    else if (ev.key === "Enter" && selected >= 0) { out.children[selected].click(); }
    else if (ev.key === "Escape") { box.value = ""; render(""); box.blur(); }
  });
  document.addEventListener("keydown", (ev) => {
    if (ev.key === "/" && document.activeElement !== box &&
        !["INPUT", "TEXTAREA"].includes(document.activeElement?.tagName)) {
      ev.preventDefault(); box.focus();
    }
  });

  // copy buttons on .raw definition blocks
  document.querySelectorAll("button.copy").forEach((btn) => {
    btn.addEventListener("click", () => {
      const code = btn.closest(".raw")?.querySelector("code");
      if (!code) return;
      navigator.clipboard.writeText(code.textContent).then(() => {
        btn.classList.add("copied");
        setTimeout(() => btn.classList.remove("copied"), 1200);
      });
    });
  });

  window.__tadocSearch = { render, get entries() { return entries; } };
})();
