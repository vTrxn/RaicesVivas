from django.db import IntegrityError, transaction
from django.utils import timezone

from . import repository


class AporteNoEncontrado(Exception):
    pass


class AporteDuplicado(Exception):
    pass


def listar_aportes():
    return repository.activos()


def obtener_aporte(aporte_id, *, bloquear=False):
    aporte = repository.obtener_activo(aporte_id, bloquear=bloquear)
    if aporte is None:
        raise AporteNoEncontrado
    return aporte


def crear_aporte(datos):
    if repository.existe_para_orden(datos["orden"].id):
        raise AporteDuplicado
    try:
        with transaction.atomic():
            return repository.crear(datos)
    except IntegrityError as error:
        raise AporteDuplicado from error


def actualizar_aporte(aporte_id, datos):
    with transaction.atomic():
        aporte = obtener_aporte(aporte_id, bloquear=True)
        return repository.actualizar(aporte, datos)


def desactivar_aporte(aporte_id):
    if not repository.desactivar(aporte_id, timezone.now()):
        raise AporteNoEncontrado
