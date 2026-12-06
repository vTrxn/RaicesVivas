package co.raicesvivas.android;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.function.Consumer;

final class Interfaz {
    static final int VERDE_OSCURO = 0xff15352a;
    static final int VERDE_SUAVE = 0xff506759;
    static final int FONDO_PAPEL = 0xfff4f3eb;
    static final int FONDO_TARJETA = 0xffe3ebdf;

    final ScrollView raiz;
    final LinearLayout contenido;
    final TextView estado;
    private final Context contexto;

    Interfaz(Context contexto, String titulo) {
        this.contexto = contexto;

        ScrollView desplazamiento = new ScrollView(contexto);
        desplazamiento.setFillViewport(true);
        desplazamiento.setBackgroundColor(FONDO_PAPEL);
        desplazamiento.setOnApplyWindowInsetsListener((vista, insets) -> {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets barras = insets.getInsets(WindowInsets.Type.systemBars());
                vista.setPadding(barras.left, barras.top, barras.right, barras.bottom);
            }
            return insets;
        });

        contenido = new LinearLayout(contexto);
        contenido.setOrientation(LinearLayout.VERTICAL);
        contenido.setPadding(dp(24), dp(24), dp(24), dp(24));
        desplazamiento.addView(contenido);

        TextView marca = texto("Raíces Vivas", 17, VERDE_SUAVE);
        marca.setTypeface(null, Typeface.BOLD);
        agregar(marca, 8);

        TextView encabezado = texto(titulo, 32, VERDE_OSCURO);
        encabezado.setTypeface(null, Typeface.BOLD);
        encabezado.setAccessibilityHeading(true);
        agregar(encabezado, 12);

        estado = texto("", 16, VERDE_OSCURO);
        estado.setAccessibilityLiveRegion(TextView.ACCESSIBILITY_LIVE_REGION_POLITE);
        estado.setVisibility(View.GONE);
        agregar(estado, 12);

        this.raiz = desplazamiento;
    }

    void mostrarMensaje(String valor) {
        estado.setText(valor);
        estado.setVisibility(valor.isEmpty() ? View.GONE : View.VISIBLE);
    }

    EditText campoTexto(String etiqueta, int tipoEntrada) {
        EditText entrada = new EditText(contexto);
        entrada.setId(View.generateViewId());
        entrada.setSingleLine(true);
        entrada.setInputType(tipoEntrada);

        TextView descripcion = texto(etiqueta, 15, VERDE_OSCURO);
        descripcion.setLabelFor(entrada.getId());
        agregar(descripcion, 2);
        agregar(entrada, 12);
        return entrada;
    }

    Button boton(String etiqueta, Consumer<Button> alPulsar) {
        Button vista = new Button(contexto);
        vista.setText(etiqueta);
        vista.setAllCaps(false);
        vista.setTextColor(0xffffffff);
        vista.setBackground(fondoRedondeado(VERDE_OSCURO));
        vista.setMinHeight(dp(48));
        vista.setOnClickListener(v -> alPulsar.accept(vista));
        agregar(vista, 10);
        return vista;
    }

    LinearLayout tarjeta(String titulo, String cuerpo) {
        LinearLayout tarjeta = new LinearLayout(contexto);
        tarjeta.setOrientation(LinearLayout.VERTICAL);
        tarjeta.setPadding(dp(16), dp(12), dp(16), dp(12));
        tarjeta.setBackground(fondoRedondeado(FONDO_TARJETA));

        TextView encabezado = texto(titulo, 19, VERDE_OSCURO);
        encabezado.setTypeface(null, Typeface.BOLD);
        tarjeta.addView(encabezado);
        tarjeta.addView(texto(cuerpo, 15, VERDE_SUAVE));
        return tarjeta;
    }

    void agregarA(LinearLayout contenedor, View vista, int margenInferiorDp) {
        LinearLayout.LayoutParams parametros = new LinearLayout.LayoutParams(-1, -2);
        parametros.bottomMargin = dp(margenInferiorDp);
        contenedor.addView(vista, parametros);
    }

    private void agregar(View vista, int margenInferiorDp) {
        agregarA(contenido, vista, margenInferiorDp);
    }

    private TextView texto(String valor, int tamanoSp, int color) {
        TextView vista = new TextView(contexto);
        vista.setText(valor);
        vista.setTextSize(tamanoSp);
        vista.setTextColor(color);
        return vista;
    }

    private GradientDrawable fondoRedondeado(int color) {
        GradientDrawable forma = new GradientDrawable();
        forma.setColor(color);
        forma.setCornerRadius(dp(12));
        return forma;
    }

    private int dp(int valor) {
        return Math.round(valor * contexto.getResources().getDisplayMetrics().density);
    }

    static String textoDe(EditText campo) {
        return campo.getText().toString().trim();
    }
}
