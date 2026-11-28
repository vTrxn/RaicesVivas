from django.db import IntegrityError, transaction
from django.utils import timezone

from . import repository


class ArtesanoNoEncontrado(Exception):
    pass


class RutDuplicado(Exception):
    pass


def listar_artesanos():
    return repository.activos()


def obtener_artesano(artesano_id, *, bloquear=False):
    artesano = repository.obtener_activo(artesano_id, bloquear=bloquear)
    if artesano is None:
        raise ArtesanoNoEncontrado
    return artesano


def crear_artesano(datos):
    try:
        with transaction.atomic():
            _validar_rut(datos["rut_nit"])
            return repository.crear(datos)
    except IntegrityError as error:
        _traducir_conflicto(error)
        raise


def actualizar_artesano(artesano_id, datos):
    try:
        with transaction.atomic():
            artesano = obtener_artesano(artesano_id, bloquear=True)
            if "rut_nit" in datos:
                _validar_rut(datos["rut_nit"], excluir_id=artesano_id)
            return repository.actualizar(artesano, datos)
    except IntegrityError as error:
        _traducir_conflicto(error)
        raise


def desactivar_artesano(artesano_id):
    if not repository.desactivar(artesano_id, timezone.now()):
        raise ArtesanoNoEncontrado


def _validar_rut(rut_nit, *, excluir_id=None):
    if repository.existe_rut_activo(rut_nit, excluir_id=excluir_id):
        raise RutDuplicado


def _traducir_conflicto(error):
    diagnostico = getattr(error.__cause__, "diag", None)
    if getattr(diagnostico, "constraint_name", None) == "artesanos_rut_nit_activo_unico":
        raise RutDuplicado from error
