"use strict";

const MODULES = {
  artesanos: {
    tab: "Artesanos",
    title: "Directorio de artesanos",
    subtitle: "Consulta y actualiza los perfiles de artesanos activos.",
    url: "/api/artesanos/",
    singular: "artesano",
    empty: "Todavía no hay artesanos activos.",
    fields: [
      { name: "nombre_completo", label: "Nombre completo", required: true, maxLength: 160 },
      { name: "rut_nit", label: "RUT/NIT", required: true, maxLength: 12, help: "Ejemplo: 900123456-7" },
      { name: "departamento", label: "Departamento", required: true, maxLength: 80 },
      { name: "municipio", label: "Municipio", required: true, maxLength: 80 },
      { name: "comunidad", label: "Comunidad", required: true, maxLength: 120 },
      { name: "biografia", label: "Biografía", type: "textarea", optional: true, help: "Mínimo 50 caracteres si la llenas." },
      { name: "coordenadas", label: "Coordenadas", optional: true, placeholder: "5.308, -73.815", maxLength: 60 },
    ],
    renderTitle: item => `#${item.id} · ${item.nombre_completo}`,
    renderDetails: item => [item.rut_nit, item.comunidad, item.municipio, item.departamento].join(" · "),
  },
  materias_primas: {
    tab: "Materias Primas",
    title: "Catálogo de materias primas",
    subtitle: "Gestiona insumos sostenibles y control de veda ambiental.",
    url: "/api/materias-primas/",
    singular: "materia prima",
    empty: "Todavía no hay materias primas activas.",
    fields: [
      { name: "nombre_materia", label: "Nombre de la materia", required: true, maxLength: 120 },
      { name: "tipo_origen", label: "Tipo de origen", type: "select", required: true, options: [
        { value: "vegetal", text: "Vegetal" },
        { value: "mineral", text: "Mineral" },
        { value: "animal", text: "Animal" },
      ]},
      { name: "origen_recoleccion", label: "Origen de recolección", required: true, maxLength: 160 },
      { name: "es_sostenible", label: "Es sostenible", type: "checkbox", defaultValue: true },
      { name: "en_veda_ambiental", label: "En veda ambiental", type: "checkbox", defaultValue: false },
    ],
    renderTitle: item => `#${item.id} · ${item.nombre_materia}`,
    renderDetails: item => `${item.tipo_origen} · ${item.origen_recoleccion} · ${item.es_sostenible ? "Sostenible" : "No sostenible"}`,
    renderBadge: item => item.en_veda_ambiental ? { text: "En veda", warn: true } : { text: "Disponible", warn: false },
  },
  piezas: {
    tab: "Piezas",
    title: "Piezas artesanales",
    subtitle: "Registra fichas técnicas y controla la aprobación en curaduría (bloquea insumos en veda).",
    url: "/api/piezas/",
    singular: "pieza",
    empty: "Todavía no hay piezas activas.",
    fields: [
      { name: "artesano", label: "ID del artesano", type: "number", required: true, step: "1" },
      { name: "nombre_pieza", label: "Nombre de la pieza", required: true, maxLength: 160 },
      { name: "linea_oficio", label: "Línea de oficio", required: true, maxLength: 100 },
      { name: "horas_mano_obra", label: "Horas de mano de obra", type: "number", required: true, step: "0.01" },
      { name: "costo_materiales", label: "Costo de materiales", type: "number", required: true, step: "0.01" },
      { name: "precio_final", label: "Precio final", type: "number", required: true, step: "0.01" },
      { name: "estado_curaduria", label: "Estado de curaduría", type: "select", required: true, options: [
        { value: "Borrador", text: "Borrador" },
        { value: "Curaduria", text: "En Curaduría" },
        { value: "Aprobado", text: "Aprobado" },
      ]},
      { name: "materia_prima_id", label: "ID Materia prima principal", type: "number", optional: true, step: "1", help: "Opcional al crear: vincula un insumo para validar veda ambiental." },
      { name: "proporcion_uso", label: "Proporción de uso (%)", type: "number", optional: true, step: "0.01", defaultValue: "100.00" },
    ],
    transformPayload: (data, isEdit) => {
      const payload = { ...data };
      const mpId = payload.materia_prima_id;
      const prop = payload.proporcion_uso || "100.00";
      delete payload.materia_prima_id;
      delete payload.proporcion_uso;
      if (!isEdit && mpId) {
        payload.insumos = [{ materia_prima: Number(mpId), proporcion_uso: prop }];
      }
      return payload;
    },
    renderTitle: item => `#${item.id} · ${item.nombre_pieza}`,
    renderDetails: item => `Artesano #${item.artesano} · ${item.linea_oficio} · $${item.precio_final}`,
    renderBadge: item => ({ text: item.estado_curaduria, warn: item.estado_curaduria !== "Aprobado" }),
  },
  certificados: {
    tab: "Certificados",
    title: "Certificados de origen",
    subtitle: "Genera automáticamente hash SHA-256 y token QR para piezas aprobadas.",
    url: "/api/certificados/",
    singular: "certificado",
    empty: "Todavía no hay certificados activos.",
    fields: [
      { name: "pieza", label: "ID de la pieza (Aprobada)", type: "number", required: true, step: "1" },
      { name: "denominacion_origen", label: "Denominación de origen", required: true, maxLength: 120 },
      { name: "valido", label: "Certificado válido", type: "checkbox", defaultValue: true },
    ],
    renderTitle: item => `#${item.id} · ${item.denominacion_origen}`,
    renderDetails: item => `Pieza #${item.pieza} · QR: ${item.qr_token} · SHA-256: ${item.hash_autenticidad.slice(0, 16)}...`,
    renderBadge: item => ({ text: item.valido ? "Válido" : "Revocado", warn: !item.valido }),
  },
  ordenes: {
    tab: "Órdenes",
    title: "Órdenes de compra",
    subtitle: "Valida el Fair Split (>= 70% al artesano) y genera automáticamente el aporte del 5%.",
    url: "/api/ordenes/",
    singular: "orden",
    empty: "Todavía no hay órdenes activas.",
    fields: [
      { name: "total_pagado", label: "Total pagado", type: "number", required: true, step: "0.01" },
      { name: "monto_artesano", label: "Monto artesano (>= 70%)", type: "number", required: true, step: "0.01" },
      { name: "costo_envio", label: "Costo de envío", type: "number", required: true, step: "0.01", defaultValue: "0.00" },
      { name: "estado_transaccion", label: "Estado", type: "select", required: true, options: [
        { value: "Pendiente", text: "Pendiente" },
        { value: "Pagada", text: "Pagada" },
        { value: "Despachada", text: "Despachada" },
        { value: "Anulada", text: "Anulada" },
      ]},
    ],
    renderTitle: item => `Orden #${item.id} · Total $${item.total_pagado}`,
    renderDetails: item => `Artesano: $${item.monto_artesano} · Fondo 5%: $${item.monto_fondo_comunitario} · Envío: $${item.costo_envio}`,
    renderBadge: item => ({ text: item.estado_transaccion, warn: item.estado_transaccion === "Anulada" }),
  },
  aportes: {
    tab: "Aportes",
    title: "Aportes comunitarios (5%)",
    subtitle: "Auditoría de los fondos generados automáticamente por cada orden.",
    url: "/api/aportes/",
    singular: "aporte",
    empty: "Todavía no hay aportes activos.",
    fields: [
      { name: "orden", label: "ID de la orden", type: "number", required: true, step: "1" },
      { name: "asociacion_id", label: "Código asociación", required: true, maxLength: 60, defaultValue: "ASOC-LOCAL-01" },
      { name: "porcentaje_aplicado", label: "Porcentaje (%)", type: "number", required: true, step: "0.01", defaultValue: "5.00" },
      { name: "monto_acumulado", label: "Monto acumulado", type: "number", required: true, step: "0.01" },
      { name: "destino_fondo", label: "Destino del fondo", required: true, maxLength: 120, defaultValue: "Escuela_Oficios" },
    ],
    renderTitle: item => `Aporte #${item.id} · Orden #${item.orden}`,
    renderDetails: item => `${item.asociacion_id} · $${item.monto_acumulado} (${item.porcentaje_aplicado}%) · Destino: ${item.destino_fondo}`,
  },
};

const loginPanel = document.querySelector("#login-panel");
const loginForm = document.querySelector("#login-form");
const loginFields = document.querySelector("#login-fields");
const workspaceShell = document.querySelector("#workspace-shell");
const tabsContainer = document.querySelector("#tabs");
const crudForm = document.querySelector("#crud-form");
const crudFields = document.querySelector("#crud-fields");
const dynamicFields = document.querySelector("#dynamic-fields");
const cancelEdit = document.querySelector("#cancel-edit");
const logout = document.querySelector("#logout");
const feedback = document.querySelector("#feedback");
const list = document.querySelector("#items-list");

let accessToken = "";
let currentKey = "artesanos";
let items = [];
let editingId = null;
let saving = false;

async function request(url, { method = "GET", data, token = accessToken } = {}) {
  const headers = { Accept: "application/json" };
  if (token) headers.Authorization = "Bearer " + token;
  if (data !== undefined) headers["Content-Type"] = "application/json";

  let response;
  try {
    response = await fetch(url, {
      method,
      headers,
      body: data === undefined ? undefined : JSON.stringify(data),
    });
  } catch {
    throw new Error("No se pudo conectar con la API. Comprueba que Django siga en ejecución.");
  }
  if (response.status === 204) return null;

  const isJson = response.headers.get("content-type")?.includes("application/json");
  const result = isJson ? await response.json() : null;
  if (!response.ok) {
    const details = result && Object.entries(result).map(([field, messages]) => {
      const message = Array.isArray(messages) ? messages.join(" ") : messages;
      return `${field}: ${message}`;
    }).join(" | ");
    const error = new Error(details || "La API no pudo completar la solicitud (" + response.status + ").");
    error.status = response.status;
    throw error;
  }
  return result;
}

function showFeedback(message = "", error = false) {
  feedback.textContent = message;
  feedback.classList.toggle("error", error);
  feedback.hidden = !message;
}

function renderTabs() {
  const buttons = Object.entries(MODULES).map(([key, mod]) => {
    const btn = document.createElement("button");
    btn.type = "button";
    btn.className = "tab-btn" + (key === currentKey ? " active" : "");
    btn.textContent = mod.tab;
    btn.addEventListener("click", () => switchModule(key));
    return btn;
  });
  tabsContainer.replaceChildren(...buttons);
}

function buildForm() {
  const mod = MODULES[currentKey];
  document.querySelector("#page-title").textContent = mod.title;
  document.querySelector("#page-subtitle").textContent = mod.subtitle;
  document.querySelector("#directory-title").textContent = mod.tab + " activos";
  document.querySelector("#empty").textContent = mod.empty;

  const nodes = mod.fields.map(f => {
    const label = document.createElement("label");
    if (f.type === "checkbox") {
      label.className = "checkbox-label";
      const input = document.createElement("input");
      input.type = "checkbox";
      input.name = f.name;
      input.checked = Boolean(f.defaultValue);
      label.append(input, document.createTextNode(f.label));
      return label;
    }

    label.append(document.createTextNode(f.label + " "));
    if (f.optional) {
      const span = document.createElement("span");
      span.textContent = "(opcional)";
      label.append(span);
    }

    let control;
    if (f.type === "textarea") {
      control = document.createElement("textarea");
      control.rows = 3;
    } else if (f.type === "select") {
      control = document.createElement("select");
      for (const opt of f.options) {
        const option = document.createElement("option");
        option.value = opt.value;
        option.textContent = opt.text;
        control.append(option);
      }
    } else {
      control = document.createElement("input");
      control.type = f.type || "text";
      if (f.step) control.step = f.step;
      if (f.maxLength) control.maxLength = f.maxLength;
      if (f.placeholder) control.placeholder = f.placeholder;
      if (f.defaultValue !== undefined) control.value = f.defaultValue;
    }
    control.name = f.name;
    if (f.required) control.required = true;
    label.append(control);

    if (f.help) {
      const small = document.createElement("small");
      small.textContent = f.help;
      label.append(small);
    }
    return label;
  });

  dynamicFields.replaceChildren(...nodes);
  setEditing(null);
}

function setEditing(item = null) {
  const mod = MODULES[currentKey];
  editingId = item?.id ?? null;
  crudForm.reset();

  for (const f of mod.fields) {
    const el = crudForm.elements.namedItem(f.name);
    if (!el) continue;
    if (item) {
      if (f.type === "checkbox") el.checked = Boolean(item[f.name]);
      else el.value = item[f.name] ?? "";
    } else if (f.type === "checkbox") {
      el.checked = Boolean(f.defaultValue);
    } else if (f.defaultValue !== undefined) {
      el.value = f.defaultValue;
    }
  }

  document.querySelector("#form-title").textContent = item ? `Editar ${mod.singular} #${item.id}` : `Registrar ${mod.singular}`;
  document.querySelector("#save").textContent = item ? "Guardar cambios" : `Registrar ${mod.singular}`;
  cancelEdit.hidden = !item;
}

function listButton(text, variant, onClick) {
  const button = document.createElement("button");
  button.type = "button";
  button.className = "button " + variant;
  button.textContent = text;
  button.addEventListener("click", onClick);
  return button;
}

function renderList() {
  const mod = MODULES[currentKey];
  document.querySelector("#total").textContent = items.length + (items.length === 1 ? " registro" : " registros");
  document.querySelector("#empty").hidden = items.length > 0;

  const rows = items.map(item => {
    const row = document.createElement("li");
    row.className = "artisan";

    const titleLine = document.createElement("div");
    const strong = document.createElement("strong");
    strong.textContent = mod.renderTitle(item);
    titleLine.append(strong);

    if (mod.renderBadge) {
      const b = mod.renderBadge(item);
      const badge = document.createElement("span");
      badge.className = "badge" + (b.warn ? " warn" : "");
      badge.textContent = b.text;
      titleLine.append(badge);
    }

    const details = document.createElement("p");
    details.className = "artisan-details";
    details.textContent = mod.renderDetails(item);

    const actions = document.createElement("div");
    actions.className = "actions";
    actions.append(
      listButton("Editar", "secondary", () => {
        if (saving) return;
        showFeedback();
        setEditing(item);
      }),
      listButton("Desactivar", "danger", () => deactivate(item)),
    );

    row.append(titleLine, details, actions);
    return row;
  });

  list.replaceChildren(...rows);
}

async function loadCurrentModule() {
  const mod = MODULES[currentKey];
  items = await request(mod.url);
  renderList();
}

async function switchModule(key) {
  if (saving || key === currentKey) return;
  currentKey = key;
  showFeedback();
  renderTabs();
  buildForm();
  try {
    await loadCurrentModule();
  } catch (error) {
    if (error.status === 401 || error.status === 403) showSession(false);
    showFeedback(error.message, true);
  }
}

function showSession(active) {
  loginPanel.hidden = active;
  workspaceShell.hidden = !active;
  logout.hidden = !active;
  if (!active) {
    accessToken = "";
    items = [];
    document.querySelector("#page-title").textContent = "Panel de curaduría";
    document.querySelector("#page-subtitle").textContent = "Inicia sesión para gestionar los módulos de Raíces Vivas.";
  }
}

async function saveAction(action) {
  if (saving) return;
  saving = true;
  crudFields.disabled = true;
  logout.disabled = true;
  for (const button of list.querySelectorAll("button")) button.disabled = true;
  showFeedback();
  try {
    await action();
  } catch (error) {
    if (error.status === 401 || error.status === 403) showSession(false);
    showFeedback(error.status === 401 ? "Tu sesión venció. Vuelve a iniciar sesión." : error.message, true);
  } finally {
    saving = false;
    crudFields.disabled = false;
    logout.disabled = false;
    for (const button of list.querySelectorAll("button")) button.disabled = false;
  }
}

async function deactivate(item) {
  const mod = MODULES[currentKey];
  if (saving || !window.confirm(`¿Desactivar ${mod.singular} #${item.id}?`)) return;
  await saveAction(async () => {
    await request(mod.url + item.id + "/", { method: "DELETE" });
    items = items.filter(x => x.id !== item.id);
    if (editingId === item.id) setEditing(null);
    renderList();
    showFeedback("Registro desactivado correctamente.");
  });
}

loginForm.addEventListener("submit", async event => {
  event.preventDefault();
  if (loginFields.disabled) return;
  const data = Object.fromEntries(new FormData(loginForm));
  loginFields.disabled = true;
  showFeedback();
  try {
    const { access } = await request("/api/token/", { method: "POST", data, token: "" });
    accessToken = access;
    loginForm.reset();
    renderTabs();
    buildForm();
    await loadCurrentModule();
    showSession(true);
  } catch (error) {
    showFeedback(error.status === 401 ? "Usuario o contraseña incorrectos." : error.message, true);
  } finally {
    loginFields.disabled = false;
  }
});

crudForm.addEventListener("submit", event => {
  event.preventDefault();
  const mod = MODULES[currentKey];
  const id = editingId;
  const raw = {};
  for (const f of mod.fields) {
    const el = crudForm.elements.namedItem(f.name);
    if (!el) continue;
    if (f.type === "checkbox") raw[f.name] = el.checked;
    else if (el.value !== "") raw[f.name] = el.value;
    else if (!f.optional) raw[f.name] = "";
  }
  const data = mod.transformPayload ? mod.transformPayload(raw, id !== null) : raw;

  void saveAction(async () => {
    const saved = await request(id === null ? mod.url : mod.url + id + "/", {
      method: id === null ? "POST" : "PATCH",
      data,
    });
    items = id === null ? [...items, saved] : items.map(x => x.id === id ? saved : x);
    setEditing(null);
    renderList();
    showFeedback(id === null ? "Registro creado correctamente." : "Cambios guardados.");
  });
});

cancelEdit.addEventListener("click", () => {
  setEditing(null);
  showFeedback();
});

logout.addEventListener("click", () => {
  showSession(false);
  showFeedback("Sesión cerrada.");
  loginForm.elements.namedItem("username").focus();
});
