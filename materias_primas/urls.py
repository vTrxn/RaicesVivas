from django.urls import path

from .views import MateriaPrimaDetalleAPI, MateriasPrimasAPI

urlpatterns = [
    path("", MateriasPrimasAPI.as_view(), name="materias-primas-lista"),
    path("<int:materia_id>/", MateriaPrimaDetalleAPI.as_view(), name="materias-primas-detalle"),
]
