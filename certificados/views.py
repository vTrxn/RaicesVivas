from rest_framework import status
from rest_framework.exceptions import NotFound, ValidationError
from rest_framework.permissions import IsAuthenticated
from rest_framework.response import Response
from rest_framework.views import APIView

from artesanos.permissions import EsCurador
from . import service
from .serializers import CertificadoOrigenSerializer


class BaseCertificadosAPI(APIView):
    permission_classes = (IsAuthenticated, EsCurador)

    def handle_exception(self, exc):
        if isinstance(exc, service.CertificadoNoEncontrado):
            exc = NotFound("Certificado activo no encontrado.")
        if isinstance(exc, service.PiezaNoAprobada):
            exc = ValidationError({"pieza": ["La pieza debe existir y estar en estado Aprobado para certificarse."]})
        if isinstance(exc, service.CertificadoDuplicado):
            exc = ValidationError({"pieza": ["Esta pieza ya cuenta con un certificado activo."]})
        return super().handle_exception(exc)


class CertificadosAPI(BaseCertificadosAPI):
    def get(self, request):
        certificados = service.listar_certificados()
        return Response(CertificadoOrigenSerializer(certificados, many=True).data)

    def post(self, request):
        serializer = CertificadoOrigenSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        certificado = service.crear_certificado(serializer.validated_data)
        return Response(CertificadoOrigenSerializer(certificado).data, status=status.HTTP_201_CREATED)


class CertificadoDetalleAPI(BaseCertificadosAPI):
    def get(self, request, certificado_id):
        certificado = service.obtener_certificado(certificado_id)
        return Response(CertificadoOrigenSerializer(certificado).data)

    def patch(self, request, certificado_id):
        serializer = CertificadoOrigenSerializer(data=request.data, partial=True)
        serializer.is_valid(raise_exception=True)
        certificado = service.actualizar_certificado(certificado_id, serializer.validated_data)
        return Response(CertificadoOrigenSerializer(certificado).data)

    def delete(self, request, certificado_id):
        service.desactivar_certificado(certificado_id)
        return Response(status=status.HTTP_204_NO_CONTENT)
