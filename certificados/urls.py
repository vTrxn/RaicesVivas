from django.urls import path

from .views import CertificadoDetalleAPI, CertificadosAPI

urlpatterns = [
    path("", CertificadosAPI.as_view(), name="certificados-lista"),
    path("<int:certificado_id>/", CertificadoDetalleAPI.as_view(), name="certificados-detalle"),
]
