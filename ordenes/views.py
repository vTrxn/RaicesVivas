from rest_framework import status
from rest_framework.exceptions import NotFound, ValidationError
from rest_framework.permissions import IsAuthenticated
from rest_framework.response import Response
from rest_framework.views import APIView

from artesanos.permissions import EsCurador
from . import service
from .serializers import OrdenCompraSerializer


class BaseOrdenesAPI(APIView):
    permission_classes = (IsAuthenticated, EsCurador)

    def handle_exception(self, exc):
        if isinstance(exc, service.OrdenNoEncontrada):
            exc = NotFound("Orden de compra activa no encontrada.")
        if isinstance(exc, service.FairSplitInvalido):
            exc = ValidationError({"monto_artesano": ["El monto para el artesano debe ser al menos el 70% del total pagado."]})
        if isinstance(exc, service.OrdenYaDespachada):
            exc = ValidationError({"estado_transaccion": ["No se puede anular una orden que ya fue despachada."]})
        return super().handle_exception(exc)


class OrdenesAPI(BaseOrdenesAPI):
    def get(self, request):
        ordenes = service.listar_ordenes()
        return Response(OrdenCompraSerializer(ordenes, many=True).data)

    def post(self, request):
        serializer = OrdenCompraSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        orden = service.crear_orden(request.user, serializer.validated_data)
        return Response(OrdenCompraSerializer(orden).data, status=status.HTTP_201_CREATED)


class OrdenDetalleAPI(BaseOrdenesAPI):
    def get(self, request, orden_id):
        orden = service.obtener_orden(orden_id)
        return Response(OrdenCompraSerializer(orden).data)

    def patch(self, request, orden_id):
        serializer = OrdenCompraSerializer(data=request.data, partial=True)
        serializer.is_valid(raise_exception=True)
        orden = service.actualizar_orden(orden_id, serializer.validated_data)
        return Response(OrdenCompraSerializer(orden).data)

    def delete(self, request, orden_id):
        service.desactivar_orden(orden_id)
        return Response(status=status.HTTP_204_NO_CONTENT)
