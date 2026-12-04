from rest_framework import status
from rest_framework.exceptions import NotFound, ValidationError
from rest_framework.permissions import IsAuthenticated
from rest_framework.response import Response
from rest_framework.views import APIView

from artesanos.permissions import EsCurador
from . import service
from .serializers import AporteComunitarioSerializer


class BaseAportesAPI(APIView):
    permission_classes = (IsAuthenticated, EsCurador)

    def handle_exception(self, exc):
        if isinstance(exc, service.AporteNoEncontrado):
            exc = NotFound("Aporte comunitario activo no encontrado.")
        if isinstance(exc, service.AporteDuplicado):
            exc = ValidationError({"orden": ["Esta orden ya tiene un aporte comunitario activo registrado."]})
        return super().handle_exception(exc)


class AportesAPI(BaseAportesAPI):
    def get(self, request):
        aportes = service.listar_aportes()
        return Response(AporteComunitarioSerializer(aportes, many=True).data)

    def post(self, request):
        serializer = AporteComunitarioSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        aporte = service.crear_aporte(serializer.validated_data)
        return Response(AporteComunitarioSerializer(aporte).data, status=status.HTTP_201_CREATED)


class AporteDetalleAPI(BaseAportesAPI):
    def get(self, request, aporte_id):
        aporte = service.obtener_aporte(aporte_id)
        return Response(AporteComunitarioSerializer(aporte).data)

    def patch(self, request, aporte_id):
        serializer = AporteComunitarioSerializer(data=request.data, partial=True)
        serializer.is_valid(raise_exception=True)
        aporte = service.actualizar_aporte(aporte_id, serializer.validated_data)
        return Response(AporteComunitarioSerializer(aporte).data)

    def delete(self, request, aporte_id):
        service.desactivar_aporte(aporte_id)
        return Response(status=status.HTTP_204_NO_CONTENT)
