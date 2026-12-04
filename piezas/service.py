from django.db import transaction
from django.utils import timezone

from artesanos import repository as artesanos_repo
from . import repository


class PiezaNoEncontrada(Exception):
    pass


class ArtesanoInvalido(Exception):
    pass


class MateriaEnVeda(Exception):
    pass


def listar_piezas():
    return repository.activos()


def obtener_pieza(pieza_id, *, bloquear=False):
    pieza = repository.obtener_activo(pieza_id, bloquear=bloquear)
    if pieza is None:
        raise PiezaNoEncontrada
    return pieza


def crear_pieza(datos):
    insumos = datos.pop("insumos", [])
    artesano = datos["artesano"]
    if artesanos_repo.obtener_activo(artesano.id) is None:
        raise ArtesanoInvalido
    with transaction.atomic():
        if datos.get("estado_curaduria") == "Aprobado":
            if any(item["materia_prima"].en_veda_ambiental for item in insumos):
                raise MateriaEnVeda
        return repository.crear(datos, insumos=insumos)


def actualizar_pieza(pieza_id, datos):
    datos.pop("insumos", None)
    with transaction.atomic():
        pieza = obtener_pieza(pieza_id, bloquear=True)
        if datos.get("estado_curaduria") == "Aprobado" and repository.tiene_materia_en_veda(pieza):
            raise MateriaEnVeda
        return repository.actualizar(pieza, datos)


def desactivar_pieza(pieza_id):
    if not repository.desactivar(pieza_id, timezone.now()):
        raise PiezaNoEncontrada
