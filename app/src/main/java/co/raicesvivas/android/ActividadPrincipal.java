package co.raicesvivas.android;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class ActividadPrincipal extends Activity {
    private enum Pantalla { INICIO_SESION, PANEL, FORMULARIO }

    private static final String ESTADO_TOKEN = "token";
    private static final String ESTADO_PANTALLA = "pantalla";
    private static final String ESTADO_MODULO = "modulo";
    private static final String ESTADO_REGISTRO = "registro";

    private final ClienteApi api = new ClienteApi();
    private final ExecutorService hiloRed = Executors.newSingleThreadExecutor();

    private Interfaz interfaz;
    private LinearLayout contenedorLista;
    private String token;
    private Pantalla pantalla = Pantalla.INICIO_SESION;
    private String claveModulo = "artesanos";
    private JSONObject registroEditando;
    private boolean ocupado;

    @Override
    protected void onCreate(Bundle estadoGuardado) {
        super.onCreate(estadoGuardado);
        getWindow().setStatusBarColor(Interfaz.VERDE_OSCURO);
        getWindow().setNavigationBarColor(Interfaz.VERDE_OSCURO);

        if (estadoGuardado != null) {
            token = estadoGuardado.getString(ESTADO_TOKEN);
            String moduloGuardado = estadoGuardado.getString(ESTADO_MODULO);
            if (moduloGuardado != null) {
                claveModulo = moduloGuardado;
            }
            String pantallaGuardada = estadoGuardado.getString(ESTADO_PANTALLA);
            if (pantallaGuardada != null) {
                pantalla = Pantalla.valueOf(pantallaGuardada);
            }
            String registroJson = estadoGuardado.getString(ESTADO_REGISTRO);
            if (registroJson != null) {
                try {
                    registroEditando = new JSONObject(registroJson);
                } catch (JSONException ignored) {
                    registroEditando = null;
                }
            }
        }

        if (token == null || pantalla == Pantalla.INICIO_SESION) {
            mostrarInicioSesion("");
        } else if (pantalla == Pantalla.FORMULARIO) {
            mostrarFormulario(registroEditando);
        } else {
            mostrarPanel("");
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle estadoSalida) {
        super.onSaveInstanceState(estadoSalida);
        estadoSalida.putString(ESTADO_TOKEN, token);
        estadoSalida.putString(ESTADO_PANTALLA, pantalla.name());
        estadoSalida.putString(ESTADO_MODULO, claveModulo);
        if (registroEditando != null) {
            estadoSalida.putString(ESTADO_REGISTRO, registroEditando.toString());
        }
    }

    @Override
    protected void onDestroy() {
        hiloRed.shutdownNow();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (ocupado) return;
        if (pantalla == Pantalla.FORMULARIO) {
            mostrarPanel("");
        } else {
            super.onBackPressed();
        }
    }

    private void cambiarPantalla(Pantalla siguiente, String titulo) {
        pantalla = siguiente;
        interfaz = new Interfaz(this, titulo);
        setContentView(interfaz.raiz);
    }

    private void mostrarInicioSesion(String mensaje) {
        token = null;
        registroEditando = null;
        cambiarPantalla(Pantalla.INICIO_SESION, "Iniciar sesión");
        interfaz.mostrarMensaje(mensaje);

        EditText usuario = interfaz.campoTexto("Usuario", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        usuario.setAutofillHints("username");
        EditText contrasena = interfaz.campoTexto("Contraseña", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        contrasena.setAutofillHints("password");

        interfaz.boton("Entrar", boton -> {
            String nombre = Interfaz.textoDe(usuario);
            String clave = contrasena.getText().toString();
            if (nombre.isEmpty() || clave.isEmpty()) {
                interfaz.mostrarMensaje("Ingresa el usuario y la contraseña del curador.");
                return;
            }
            ejecutar(boton, () -> {
                String acceso = api.iniciarSesion(nombre, clave);
                return () -> {
                    token = acceso;
                    mostrarPanel("");
                };
            });
        });
    }

    private void mostrarPanel(String aviso) {
        registroEditando = null;
        Modulo modulo = Modulo.porClave(claveModulo);
        cambiarPantalla(Pantalla.PANEL, modulo.titulo);

        interfaz.barraPestanas(Modulo.TODOS, claveModulo, seleccionado -> {
            if (ocupado || seleccionado.clave.equals(claveModulo)) return;
            claveModulo = seleccionado.clave;
            mostrarPanel("");
        });

        interfaz.boton("Registrar " + modulo.singular, boton -> {
            if (!ocupado) mostrarFormulario(null);
        });
        Button actualizar = interfaz.botonSecundario("Actualizar lista", boton -> cargarLista(boton, ""));
        interfaz.botonSecundario("Cerrar sesión", boton -> {
            if (!ocupado) mostrarInicioSesion("");
        });

        contenedorLista = new LinearLayout(this);
        contenedorLista.setOrientation(LinearLayout.VERTICAL);
        interfaz.agregarA(interfaz.contenido, contenedorLista, 0);

        cargarLista(actualizar, aviso);
    }

    private void cargarLista(Button boton, String aviso) {
        String acceso = token;
        Modulo modulo = Modulo.porClave(claveModulo);
        ejecutar(boton, () -> {
            JSONArray registros = api.listar(modulo.ruta, acceso);
            return () -> mostrarRegistros(modulo, registros, aviso);
        });
    }

    private void mostrarRegistros(Modulo modulo, JSONArray registros, String aviso) {
        contenedorLista.removeAllViews();
        interfaz.mostrarMensaje(registros.length() == 0 && aviso.isEmpty() ? modulo.vacio : aviso);
        for (int i = 0; i < registros.length(); i++) {
            JSONObject fila = registros.optJSONObject(i);
            if (fila == null) continue;
            String titulo = modulo.tituloTarjeta.aplicar(fila);
            String cuerpo = modulo.detalleTarjeta.aplicar(fila);
            String estado = modulo.estadoTarjeta == null ? null : modulo.estadoTarjeta.aplicar(fila);
            LinearLayout tarjeta = interfaz.tarjetaRegistro(
                    titulo, cuerpo, estado,
                    () -> {
                        if (!ocupado) mostrarFormulario(fila);
                    },
                    () -> confirmarDesactivacion(modulo, fila.optInt("id"), titulo)
            );
            interfaz.agregarA(contenedorLista, tarjeta, 10);
        }
    }

    private void confirmarDesactivacion(Modulo modulo, int id, String titulo) {
        if (ocupado) return;
        interfaz.confirmar(
                "Desactivar " + modulo.singular,
                "¿Deseas desactivar '" + titulo + "'? El registro se ocultará conservando el historial en PostgreSQL.",
                () -> {
                    String acceso = token;
                    ejecutar(null, () -> {
                        api.desactivar(modulo.ruta, acceso, id);
                        return () -> mostrarPanel("Registro desactivado.");
                    });
                }
        );
    }

    private void mostrarFormulario(JSONObject registro) {
        registroEditando = registro;
        boolean esEdicion = registro != null;
        Modulo modulo = Modulo.porClave(claveModulo);
        String titulo = (esEdicion ? "Editar " : "Registrar ") + modulo.singular;
        cambiarPantalla(Pantalla.FORMULARIO, titulo);

        List<ControlCampo> controles = new ArrayList<>();
        for (Modulo.Campo campo : modulo.campos) {
            if (esEdicion && campo.soloCrear) continue;
            View vista = crearControl(campo, registro);
            controles.add(new ControlCampo(campo, vista));
        }

        interfaz.boton(esEdicion ? "Guardar cambios" : "Guardar " + modulo.singular,
                boton -> guardarRegistro(boton, modulo, controles, registro));
        interfaz.botonSecundario("Volver a " + modulo.pestana, boton -> {
            if (!ocupado) mostrarPanel("");
        });
    }

    private View crearControl(Modulo.Campo campo, JSONObject registro) {
        boolean esEdicion = registro != null;
        if (campo.tipo == Modulo.TipoCampo.CASILLA) {
            boolean marcado = esEdicion
                    ? registro.optBoolean(campo.clave, false)
                    : "true".equals(campo.valorInicial);
            return interfaz.casilla(campo.etiqueta, marcado);
        }
        if (campo.tipo == Modulo.TipoCampo.SELECTOR) {
            Spinner spinner = interfaz.selector(campo.etiqueta, campo.opciones);
            String actual = esEdicion ? registro.optString(campo.clave, campo.valorInicial) : campo.valorInicial;
            for (int i = 0; i < campo.opciones.length; i++) {
                if (campo.opciones[i].valor.equals(actual)) {
                    spinner.setSelection(i);
                    break;
                }
            }
            return spinner;
        }
        int tipoEntrada = InputType.TYPE_CLASS_TEXT;
        if (campo.tipo == Modulo.TipoCampo.AREA) {
            tipoEntrada = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE;
        } else if (campo.tipo == Modulo.TipoCampo.ENTERO) {
            tipoEntrada = InputType.TYPE_CLASS_NUMBER;
        } else if (campo.tipo == Modulo.TipoCampo.DECIMAL) {
            tipoEntrada = InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL;
        }
        EditText entrada = interfaz.campoTexto(campo.etiqueta, tipoEntrada);
        String inicial = esEdicion ? registro.optString(campo.clave, "") : campo.valorInicial;
        if (inicial != null && !inicial.isEmpty() && !"null".equals(inicial)) {
            entrada.setText(inicial);
        }
        return entrada;
    }

    private void guardarRegistro(Button boton, Modulo modulo, List<ControlCampo> controles, JSONObject registro) {
        boolean esEdicion = registro != null;
        JSONObject datos = new JSONObject();
        try {
            for (ControlCampo item : controles) {
                Modulo.Campo c = item.campo;
                if (c.tipo == Modulo.TipoCampo.CASILLA) {
                    datos.put(c.clave, ((CheckBox) item.vista).isChecked());
                } else if (c.tipo == Modulo.TipoCampo.SELECTOR) {
                    int pos = ((Spinner) item.vista).getSelectedItemPosition();
                    datos.put(c.clave, c.opciones[pos].valor);
                } else {
                    EditText entrada = (EditText) item.vista;
                    String valor = Interfaz.textoDe(entrada);
                    if (c.obligatorio && valor.isEmpty()) {
                        entrada.setError("Campo obligatorio");
                        entrada.requestFocus();
                        return;
                    }
                    if (!valor.isEmpty() || esEdicion) {
                        if (c.tipo == Modulo.TipoCampo.ENTERO && !valor.isEmpty()) {
                            datos.put(c.clave, Integer.parseInt(valor));
                        } else {
                            datos.put(c.clave, valor);
                        }
                    }
                }
            }
            modulo.prepararCarga(datos, esEdicion);
        } catch (NumberFormatException error) {
            interfaz.mostrarMensaje("Revisa que los campos numéricos tengan un número válido.");
            return;
        } catch (JSONException error) {
            interfaz.mostrarMensaje("No se pudo construir la petición.");
            return;
        }

        String acceso = token;
        ejecutar(boton, () -> {
            if (esEdicion) {
                api.actualizar(modulo.ruta, acceso, registro.getInt("id"), datos);
                return () -> mostrarPanel("Cambios guardados.");
            }
            api.crear(modulo.ruta, acceso, datos);
            return () -> mostrarPanel("Registro guardado.");
        });
    }

    private void ejecutar(Button boton, TareaApi tarea) {
        if (ocupado) return;
        ocupado = true;
        if (boton != null) boton.setEnabled(false);
        interfaz.mostrarMensaje("Conectando con Raíces Vivas…");
        hiloRed.execute(() -> {
            Runnable resultado;
            try {
                resultado = tarea.ejecutar();
            } catch (ClienteApi.ErrorApi error) {
                resultado = () -> {
                    if (error.codigo == 401 && token != null) {
                        mostrarInicioSesion("Tu sesión venció. Ingresa de nuevo.");
                    } else {
                        interfaz.mostrarMensaje(error.getMessage());
                    }
                };
            } catch (IOException error) {
                resultado = () -> interfaz.mostrarMensaje("No se pudo conectar con Django. Comprueba el servidor y la conexión del emulador.");
            } catch (JSONException error) {
                resultado = () -> interfaz.mostrarMensaje("La API devolvió una respuesta inesperada.");
            }
            Runnable actualizacion = resultado;
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                ocupado = false;
                if (boton != null) boton.setEnabled(true);
                actualizacion.run();
            });
        });
    }

    private static final class ControlCampo {
        final Modulo.Campo campo;
        final View vista;

        ControlCampo(Modulo.Campo campo, View vista) {
            this.campo = campo;
            this.vista = vista;
        }
    }

    private interface TareaApi {
        Runnable ejecutar() throws IOException, JSONException;
    }
}
