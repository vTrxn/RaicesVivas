from unittest.mock import patch

from django.contrib.auth import get_user_model
from django.contrib.auth.models import Group
from django.core.management import call_command
from django.urls import reverse
from rest_framework import status
from rest_framework.test import APITestCase

from .models import Artesano
from .permissions import GRUPO_CURADORES


class ArtesanosAPITest(APITestCase):
    password = "Prueba-local-7Vf4m!"
    datos = {
        "nombre_completo": "María Torres",
        "rut_nit": "900123456-7",
        "departamento": "Cundinamarca",
        "municipio": "Ubaté",
        "comunidad": "Asociación de tejedores",
        "biografia": "Enseña técnicas de tejido en el taller comunitario de su municipio.",
        "coordenadas": "5.308, -73.815",
    }

    @classmethod
    def setUpTestData(cls):
        with patch(
            "artesanos.management.commands.crear_curador.getpass",
            side_effect=[cls.password, cls.password],
        ):
            call_command("crear_curador", "curador", verbosity=0)
        get_user_model().objects.create_user(username="lector", password=cls.password)

    def setUp(self):
        self.lista = reverse("artesano-lista")

    def autenticar(self, usuario="curador"):
        respuesta = self.client.post(
            reverse("token"),
            {"username": usuario, "password": self.password},
            format="json",
        )
        self.assertEqual(respuesta.status_code, status.HTTP_200_OK)
        self.client.credentials(HTTP_AUTHORIZATION=f"Bearer {respuesta.data['access']}")
        return respuesta.data

    def crear(self, **cambios):
        return self.client.post(self.lista, self.datos | cambios, format="json")

    def detalle(self, artesano_id):
        return reverse("artesano-detalle", args=[artesano_id])

    def test_exige_autenticacion(self):
        respuesta = self.client.get(self.lista)
        self.assertEqual(respuesta.status_code, status.HTTP_401_UNAUTHORIZED)
        self.assertTrue(respuesta["WWW-Authenticate"].startswith("Bearer"))

    def test_usuario_autenticado_sin_rol_recibe_403(self):
        self.autenticar("lector")
        self.assertEqual(self.client.get(self.lista).status_code, status.HTTP_403_FORBIDDEN)
        self.assertEqual(self.crear().status_code, status.HTTP_403_FORBIDDEN)

    def test_permisos_reflejan_cambios_del_grupo_con_el_mismo_token(self):
        self.autenticar()
        grupo = Group.objects.get(name=GRUPO_CURADORES)
        grupo.user_set.remove(get_user_model().objects.get(username="curador"))
        self.assertEqual(self.client.get(self.lista).status_code, status.HTTP_403_FORBIDDEN)

    def test_renueva_token(self):
        tokens = self.autenticar()
        respuesta = self.client.post(
            reverse("token-refresh"), {"refresh": tokens["refresh"]}, format="json"
        )
        self.assertEqual(respuesta.status_code, status.HTTP_200_OK)
        self.assertIn("access", respuesta.data)

    def test_registro_duplicado_y_desactivacion_conservan_historial(self):
        self.autenticar()
        creada = self.crear()
        self.assertEqual(creada.status_code, status.HTTP_201_CREATED)
        artesano_id = creada.data["id"]
        detalle = self.detalle(artesano_id)
        self.assertEqual(self.client.get(detalle).data["rut_nit"], self.datos["rut_nit"])

        duplicada = self.crear()
        self.assertEqual(duplicada.status_code, status.HTTP_400_BAD_REQUEST)
        self.assertIn("rut_nit", duplicada.data)

        self.assertEqual(self.client.delete(detalle).status_code, status.HTTP_204_NO_CONTENT)
        self.assertEqual(self.client.get(self.lista).data, [])
        self.assertEqual(self.client.get(detalle).status_code, status.HTTP_404_NOT_FOUND)
        self.assertEqual(self.client.delete(detalle).status_code, status.HTTP_404_NOT_FOUND)
        self.assertEqual(
            self.client.patch(detalle, {"municipio": "Tunja"}, format="json").status_code,
            status.HTTP_404_NOT_FOUND,
        )

        conservada = Artesano.objects.get(pk=artesano_id)
        self.assertIsNotNone(conservada.deleted_at)
        self.assertEqual(conservada.nombre_completo, self.datos["nombre_completo"])
        nueva = self.crear()
        self.assertEqual(nueva.status_code, status.HTTP_201_CREATED)
        self.assertNotEqual(nueva.data["id"], artesano_id)

    def test_validaciones_de_formato(self):
        self.autenticar()
        respuesta = self.crear(rut_nit="ABC", biografia="Breve", coordenadas="90.1, -180")
        self.assertEqual(respuesta.status_code, status.HTTP_400_BAD_REQUEST)
        self.assertEqual(set(respuesta.data), {"rut_nit", "biografia", "coordenadas"})
        self.assertEqual(self.crear(coordenadas="-90, 180").status_code, status.HTTP_201_CREATED)

    def test_edicion_parcial_y_duplicado_al_actualizar(self):
        self.autenticar()
        original = self.crear()
        otro = self.crear(rut_nit="900123457-5")
        ruta = self.detalle(original.data["id"])
        cambio = self.client.patch(
            ruta, {"municipio": "Zipaquirá", "rut_nit": self.datos["rut_nit"]}, format="json"
        )
        self.assertEqual(cambio.status_code, status.HTTP_200_OK)
        self.assertEqual(cambio.data["municipio"], "Zipaquirá")

        duplicado = self.client.patch(ruta, {"rut_nit": otro.data["rut_nit"]}, format="json")
        self.assertEqual(duplicado.status_code, status.HTTP_400_BAD_REQUEST)
        self.assertIn("rut_nit", duplicado.data)
        self.assertEqual(self.client.get(ruta).data["rut_nit"], self.datos["rut_nit"])

    def test_restriccion_de_postgresql_cubre_conflictos_despues_de_la_consulta(self):
        self.autenticar()
        self.assertEqual(self.crear().status_code, status.HTTP_201_CREATED)
        with patch("artesanos.repository.existe_rut_activo", return_value=False):
            respuesta = self.crear()
        self.assertEqual(respuesta.status_code, status.HTTP_400_BAD_REQUEST)
        self.assertIn("rut_nit", respuesta.data)
        self.assertEqual(Artesano.objects.count(), 1)
