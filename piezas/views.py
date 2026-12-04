from rest_framework import status
from rest_framework.exceptions import NotFound, ValidationError
from rest_framework.permissions import IsAuthenticated
from rest_framework.response import Response
from rest_framework.views import APIView

from artesanos.permissions import EsCurador
from . import service
from .serializers import PiezaArtesanalSerializer


class BasePiezasAPI(APIView):
    permission_classes = (IsAuthenticated, EsCurador)

    def handle_exception(self, exc):
        if isinstance(exc, service.PiezaNoEncontrada):
            exc = NotFound("Pieza artesanal activa no encontrada.")
        if isinstance(exc, service.ArtesanoInvalido):
            exc = ValidationError({"artesano": ["El artesano no existe o está desactivado."]})
        if isinstance(exc, service.MateriaEnVeda):
            exc = ValidationError({"estado_curaduria": ["No se puede aprobar una pieza con materias primas en veda ambiental."]})
        return super().handle_exception(exc)


class PiezasAPI(BasePiezasAPI):
    def get(self, request):
        piezas = service.listar_piezas()
        return Response(PiezaArtesanalSerializer(piezas, many=True).data)

    def post(self, request):
        serializer = PiezaArtesanalSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        pieza = service.crear_pieza(serializer.validated_data)
        return Response(PiezaArtesanalSerializer(pieza).data, status=status.HTTP_201_CREATED)


class PiezaDetalleAPI(BasePiezasAPI):
    def get(self, request, pieza_id):
        pieza = service.obtener_pieza(pieza_id)
        return Response(PiezaArtesanalSerializer(pieza).data)

    def patch(self, request, pieza_id):
        serializer = PiezaArtesanalSerializer(data=request.data, partial=True)
        serializer.is_valid(raise_exception=True)
        pieza = service.actualizar_pieza(pieza_id, serializer.validated_data)
        return Response(PiezaArtesanalSerializer(pieza).data)

    def delete(self, request, pieza_id):
        service.desactivar_pieza(pieza_id)
        return Response(status=status.HTTP_204_NO_CONTENT)
