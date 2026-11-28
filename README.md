# Raíces Vivas · Directorio de artesanos

Aplicación web con una API en Python, Django REST Framework y PostgreSQL. Adapta las reglas del módulo de artesanos del prototipo Android. La pantalla web permite iniciar sesión, registrar, editar y desactivar artesanos. El RUT/NIT se valida por formato.

## Arranque local en PowerShell

Requisitos de la demo local: Python 3.12, Docker Desktop con Compose y un navegador. Abre Docker Desktop y espera a que esté iniciado. Ejecuta los comandos en la terminal de Android Studio o en PowerShell, desde la carpeta que contiene `manage.py`.

```powershell
python -m venv .venv
$python = '.\.venv\Scripts\python.exe'
& $python -m pip install -r requirements.txt

$env:POSTGRES_DB = 'raices_vivas'
$env:POSTGRES_USER = 'raices_vivas'
$env:POSTGRES_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Contraseña local de PostgreSQL' -AsSecureString)).Password
$env:RAICES_SECRET_KEY = & $python -c "from django.core.management.utils import get_random_secret_key; print(get_random_secret_key())"
$env:RAICES_DEBUG = '1'

docker compose up -d --wait
& $python manage.py migrate
& $python manage.py crear_curador curador
& $python manage.py test
& $python manage.py runserver 127.0.0.1:8000 --noreload
```

El comando `crear_curador` pide la contraseña que usarás para iniciar sesión en la app o en Postman. En arranques posteriores, usa la misma contraseña de PostgreSQL con la que se inicializó el volumen y puedes omitir `crear_curador` si el usuario ya existe. Si usas PostgreSQL instalado localmente, configura las mismas variables para tu instancia y omite Docker. El usuario de PostgreSQL necesita permiso `CREATEDB` para ejecutar la suite de Django. Si el puerto 5432 está ocupado, define `POSTGRES_PORT` antes de iniciar Compose.

## Prueba rápida en el navegador

1. Con Django en ejecución, abre <http://127.0.0.1:8000/>. El modo local `RAICES_DEBUG=1` permite que Django sirva el CSS y JavaScript.
2. Inicia sesión con el usuario `curador` y la contraseña que elegiste al ejecutar `crear_curador`.
3. Registra a **María Torres**, con RUT/NIT ficticio **900123456-7**, departamento **Cundinamarca**, municipio **Ubaté** y comunidad **Asociación de tejedores**. Puedes dejar vacías la biografía y las coordenadas.
4. Intenta registrar los mismos datos. La pantalla debe indicar que ya existe un artesano activo con ese RUT/NIT.
5. Pulsa **Editar** en el directorio, cambia el municipio a **Zipaquirá** y guarda. Después pulsa **Desactivar** y confirma. El artesano desaparece del directorio activo.

Para detener Django, pulsa `Ctrl+C`. Si usaste Docker, `docker compose stop` detiene PostgreSQL y conserva los datos.

## Rutas

| Método | Ruta | Respuesta exitosa |
|---|---|---|
| POST | `/api/token/` | `200` con tokens de acceso y renovación |
| POST | `/api/token/refresh/` | `200` con un nuevo token de acceso |
| GET | `/api/artesanos/` | `200` con la lista de activos |
| POST | `/api/artesanos/` | `201` con el artesano registrado |
| GET | `/api/artesanos/{id}/` | `200` con el perfil activo |
| PATCH | `/api/artesanos/{id}/` | `200` con el perfil actualizado |
| DELETE | `/api/artesanos/{id}/` | `204` y marca de desactivación en la base |

Las rutas de artesanos requieren `Authorization: Bearer <access>` y pertenencia al grupo `Curadores`. La API devuelve JSON. Un token ausente o inválido devuelve `401`. Un usuario autenticado sin el rol recibe `403`.

## Demo de la API en Postman

1. Importa `RaicesVivas.postman_collection.json`. Configura `username` y `password` con tu usuario local. Usa un entorno local para la contraseña y evita exportarla. Ejecuta las peticiones en orden. La colección genera un RUT/NIT ficticio y guarda el token y el ID durante la demo.
2. Muestra el `401` sin token, el `201` del registro, el `400` del duplicado, el `204` de la desactivación y el `404` al consultar el registro desactivado. La última petición confirma que el ID desapareció del directorio.
3. En otra terminal, desde la carpeta del proyecto y con las variables de PostgreSQL configuradas, muestra la fila desactivada. Sustituye `1` por el ID que devolvió Postman.

```powershell
docker compose exec postgres psql -U raices_vivas -d raices_vivas -c "SELECT id, rut_nit, deleted_at FROM artesanos WHERE id = 1;"
```

> Partimos de las reglas de registro y desactivación del prototipo de Raíces Vivas. Aquí el curador consume una API por HTTP. El serializador valida los datos de entrada, el servicio aplica las reglas, el repositorio usa el ORM y PostgreSQL conserva el historial.

Para explicar el duplicado, muestra la validación del servicio y el índice único parcial que crea la migración. La consulta del servicio devuelve un error claro. El índice protege la unicidad aunque dos solicitudes pasen esa consulta al mismo tiempo. Para el borrado lógico, muestra que `deleted_at` queda registrado y que el repositorio excluye esa fila de las consultas de activos.

Las pruebas cubren autenticación, permisos, renovación del token, datos inválidos, edición parcial, duplicados, y la conservación de la fila tras desactivarla.
