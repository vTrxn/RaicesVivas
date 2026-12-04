from django.urls import path

from .views import OrdenDetalleAPI, OrdenesAPI

urlpatterns = [
    path("", OrdenesAPI.as_view(), name="ordenes-lista"),
    path("<int:orden_id>/", OrdenDetalleAPI.as_view(), name="ordenes-detalle"),
]
