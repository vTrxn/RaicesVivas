"use strict";

const artisanUrl = "/api/artesanos/";
const labels = {
  nombre_completo: "Nombre completo",
  rut_nit: "RUT/NIT",
  departamento: "Departamento",
  municipio: "Municipio",
  comunidad: "Comunidad",
  biografia: "Biografía",
  coordenadas: "Coordenadas",
};
const loginPanel = document.querySelector("#login-panel");
const loginForm = document.querySelector("#login-form");
const loginFields = document.querySelector("#login-fields");
const workspace = document.querySelector("#workspace");
const artisanForm = document.querySelector("#artisan-form");
const artisanFields = document.querySelector("#artisan-fields");
const cancelEdit = document.querySelector("#cancel-edit");
const logout = document.querySelector("#logout");
const feedback = document.querySelector("#feedback");
const list = document.querySelector("#artisans");

let accessToken = "";
let artisans = [];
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
      return labels[field] ? labels[field] + ": " + message : message;
    }).join(" ");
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

function setEditing(artisan = null) {
  editingId = artisan?.id ?? null;
  artisanForm.reset();
  if (artisan) {
    for (const field of Object.keys(labels)) {
      artisanForm.elements.namedItem(field).value = artisan[field] ?? "";
    }
  }
  document.querySelector("#form-title").textContent = artisan ? "Editar artesano" : "Registrar artesano";
  document.querySelector("#save").textContent = artisan ? "Guardar cambios" : "Registrar artesano";
  cancelEdit.hidden = !artisan;
}

function showSession(active) {
  loginPanel.hidden = active;
  workspace.hidden = !active;
  logout.hidden = !active;
  if (!active) {
    accessToken = "";
    artisans = [];
    setEditing();
    renderDirectory();
  }
}

function listButton(text, variant, options) {
  const button = document.createElement("button");
  button.type = "button";
  button.className = "button " + variant;
  button.textContent = text;
  button.addEventListener("click", options);
  return button;
}

function renderDirectory() {
  const total = document.querySelector("#total");
  total.textContent = artisans.length + (artisans.length === 1 ? " registro" : " registros");
  document.querySelector("#empty").hidden = artisans.length > 0;

  const rows = artisans.map(artisan => {
    const row = document.createElement("li");
    row.className = "artisan";
    const name = document.createElement("strong");
    name.textContent = artisan.nombre_completo;
    const details = document.createElement("p");
    details.className = "artisan-details";
    details.textContent = [artisan.rut_nit, artisan.comunidad, artisan.municipio, artisan.departamento].join(" · ");
    const actions = document.createElement("div");
    actions.className = "actions";
    actions.append(
      listButton("Editar", "secondary", () => {
        if (saving) return;
        showFeedback();
        setEditing(artisan);
        artisanForm.elements.namedItem("nombre_completo").focus();
      }),
      listButton("Desactivar", "danger", () => deactivate(artisan)),
    );
    row.append(name, details, actions);
    return row;
  });
  list.replaceChildren(...rows);
}

async function saveAction(action) {
  if (saving) return;
  saving = true;
  artisanFields.disabled = true;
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
    artisanFields.disabled = false;
    logout.disabled = false;
    for (const button of list.querySelectorAll("button")) button.disabled = false;
  }
}

async function deactivate(artisan) {
  if (saving || !window.confirm("¿Desactivar a " + artisan.nombre_completo + "? Se conservará su historial.")) return;
  await saveAction(async () => {
    await request(artisanUrl + artisan.id + "/", { method: "DELETE" });
    artisans = artisans.filter(item => item.id !== artisan.id);
    if (editingId === artisan.id) setEditing();
    renderDirectory();
    showFeedback("Artesano desactivado. Su historial permanece guardado.");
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
    artisans = await request(artisanUrl, { token: access });
    accessToken = access;
    loginForm.reset();
    renderDirectory();
    showSession(true);
  } catch (error) {
    showFeedback(error.status === 401 ? "Usuario o contraseña incorrectos." : error.message, true);
  } finally {
    loginFields.disabled = false;
  }
});

artisanForm.addEventListener("submit", event => {
  event.preventDefault();
  const id = editingId;
  const data = Object.fromEntries(new FormData(artisanForm));
  void saveAction(async () => {
    const artisan = await request(id === null ? artisanUrl : artisanUrl + id + "/", {
      method: id === null ? "POST" : "PATCH",
      data,
    });
    artisans = id === null
      ? [...artisans, artisan]
      : artisans.map(item => item.id === id ? artisan : item);
    setEditing();
    renderDirectory();
    showFeedback(id === null ? "Artesano registrado." : "Cambios guardados.");
  });
});

cancelEdit.addEventListener("click", () => {
  setEditing();
  showFeedback();
});
logout.addEventListener("click", () => {
  showSession(false);
  showFeedback("Sesión cerrada.");
  loginForm.elements.namedItem("username").focus();
});
