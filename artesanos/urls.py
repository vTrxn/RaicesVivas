from django.urls import path

from .views import ArtesanoDetalleAPI, ArtesanosAPI

urlpatterns = [
    path("", ArtesanosAPI.as_view(), name="artesano-lista"),
    path("<int:artesano_id>/", ArtesanoDetalleAPI.as_view(), name="artesano-detalle"),
]
