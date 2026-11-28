from rest_framework import status
from rest_framework.exceptions import NotFound, ValidationError
from rest_framework.permissions import IsAuthenticated
from rest_framework.response import Response
from rest_framework.views import APIView

from . import service
from .permissions import EsCurador
from .serializers import ArtesanoSerializer


class BaseArtesanosAPI(APIView):
    permission_classes = (IsAuthenticated, EsCurador)

    def handle_exception(self, exc):
        if isinstance(exc, service.ArtesanoNoEncontrado):
            exc = NotFound("Artesano activo no encontrado.")
        if isinstance(exc, service.RutDuplicado):
            exc = ValidationError({"rut_nit": ["Ya existe un artesano activo con ese RUT/NIT."]})
        return super().handle_exception(exc)


class ArtesanosAPI(BaseArtesanosAPI):
    def get(self, request):
        artesanos = service.listar_artesanos()
        return Response(ArtesanoSerializer(artesanos, many=True).data)

    def post(self, request):
        serializer = ArtesanoSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        artesano = service.crear_artesano(serializer.validated_data)
        return Response(ArtesanoSerializer(artesano).data, status=status.HTTP_201_CREATED)


class ArtesanoDetalleAPI(BaseArtesanosAPI):
    def get(self, request, artesano_id):
        artesano = service.obtener_artesano(artesano_id)
        return Response(ArtesanoSerializer(artesano).data)

    def patch(self, request, artesano_id):
        serializer = ArtesanoSerializer(data=request.data, partial=True)
        serializer.is_valid(raise_exception=True)
        artesano = service.actualizar_artesano(artesano_id, serializer.validated_data)
        return Response(ArtesanoSerializer(artesano).data)

    def delete(self, request, artesano_id):
        service.desactivar_artesano(artesano_id)
        return Response(status=status.HTTP_204_NO_CONTENT)
