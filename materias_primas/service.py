from django.db import IntegrityError, transaction
from django.utils import timezone

from . import repository


class MateriaPrimaNoEncontrada(Exception):
    pass


class MateriaPrimaDuplicada(Exception):
    pass


def listar_materias_primas():
    return repository.activos()


def obtener_materia_prima(materia_id, *, bloquear=False):
    materia = repository.obtener_activo(materia_id, bloquear=bloquear)
    if materia is None:
        raise MateriaPrimaNoEncontrada
    return materia


def crear_materia_prima(datos):
    try:
        with transaction.atomic():
            _validar_nombre(datos["nombre_materia"])
            return repository.crear(datos)
    except IntegrityError as error:
        _traducir_conflicto(error)
        raise


def actualizar_materia_prima(materia_id, datos):
    try:
        with transaction.atomic():
            materia = obtener_materia_prima(materia_id, bloquear=True)
            if "nombre_materia" in datos:
                _validar_nombre(datos["nombre_materia"], excluir_id=materia_id)
            return repository.actualizar(materia, datos)
    except IntegrityError as error:
        _traducir_conflicto(error)
        raise


def desactivar_materia_prima(materia_id):
    if not repository.desactivar(materia_id, timezone.now()):
        raise MateriaPrimaNoEncontrada


def _validar_nombre(nombre_materia, *, excluir_id=None):
    if repository.existe_nombre_activo(nombre_materia, excluir_id=excluir_id):
        raise MateriaPrimaDuplicada


def _traducir_conflicto(error):
    diagnostico = getattr(error.__cause__, "diag", None)
    if getattr(diagnostico, "constraint_name", None) == "materias_primas_nombre_activo_unico":
        raise MateriaPrimaDuplicada from error
