from rest_framework import status
from rest_framework.exceptions import NotFound, ValidationError
from rest_framework.permissions import IsAuthenticated
from rest_framework.response import Response
from rest_framework.views import APIView

from artesanos.permissions import EsCurador
from . import service
from .serializers import MateriaPrimaSerializer


class BaseMateriasPrimasAPI(APIView):
    permission_classes = (IsAuthenticated, EsCurador)

    def handle_exception(self, exc):
        if isinstance(exc, service.MateriaPrimaNoEncontrada):
            exc = NotFound("Materia prima activa no encontrada.")
        if isinstance(exc, service.MateriaPrimaDuplicada):
            exc = ValidationError({"nombre_materia": ["Ya existe una materia prima activa con ese nombre."]})
        return super().handle_exception(exc)


class MateriasPrimasAPI(BaseMateriasPrimasAPI):
    def get(self, request):
        materias = service.listar_materias_primas()
        return Response(MateriaPrimaSerializer(materias, many=True).data)

    def post(self, request):
        serializer = MateriaPrimaSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        materia = service.crear_materia_prima(serializer.validated_data)
        return Response(MateriaPrimaSerializer(materia).data, status=status.HTTP_201_CREATED)


class MateriaPrimaDetalleAPI(BaseMateriasPrimasAPI):
    def get(self, request, materia_id):
        materia = service.obtener_materia_prima(materia_id)
        return Response(MateriaPrimaSerializer(materia).data)

    def patch(self, request, materia_id):
        serializer = MateriaPrimaSerializer(data=request.data, partial=True)
        serializer.is_valid(raise_exception=True)
        materia = service.actualizar_materia_prima(materia_id, serializer.validated_data)
        return Response(MateriaPrimaSerializer(materia).data)

    def delete(self, request, materia_id):
        service.desactivar_materia_prima(materia_id)
        return Response(status=status.HTTP_204_NO_CONTENT)
