from django.urls import path

from .views import AporteDetalleAPI, AportesAPI

urlpatterns = [
    path("", AportesAPI.as_view(), name="aportes-lista"),
    path("<int:aporte_id>/", AporteDetalleAPI.as_view(), name="aportes-detalle"),
]
