from django.urls import path

from .views import PiezaDetalleAPI, PiezasAPI

urlpatterns = [
    path("", PiezasAPI.as_view(), name="piezas-lista"),
    path("<int:pieza_id>/", PiezaDetalleAPI.as_view(), name="piezas-detalle"),
]
