from decimal import Decimal, ROUND_HALF_UP
from django.db import transaction
from django.utils import timezone

from aportes import repository as aportes_repo
from . import repository


class OrdenNoEncontrada(Exception):
    pass


class FairSplitInvalido(Exception):
    pass


class OrdenYaDespachada(Exception):
    pass


def listar_ordenes():
    return repository.activos()


def obtener_orden(orden_id, *, bloquear=False):
    orden = repository.obtener_activo(orden_id, bloquear=bloquear)
    if orden is None:
        raise OrdenNoEncontrada
    return orden


def crear_orden(cliente, datos):
    total = datos["total_pagado"]
    monto_artesano = datos["monto_artesano"]
    minimo_justo = (total * Decimal("0.70")).quantize(Decimal("0.01"), rounding=ROUND_HALF_UP)

    if monto_artesano < minimo_justo:
        raise FairSplitInvalido

    monto_fondo = (total * Decimal("0.05")).quantize(Decimal("0.01"), rounding=ROUND_HALF_UP)
    datos["cliente"] = cliente
    datos["monto_fondo_comunitario"] = monto_fondo

    with transaction.atomic():
        orden = repository.crear(datos)
        aportes_repo.crear({
            "orden": orden,
            "asociacion_id": "ASOC-LOCAL-01",
            "porcentaje_aplicado": Decimal("5.00"),
            "monto_acumulado": monto_fondo,
            "destino_fondo": "Escuela_Oficios",
        })
        return orden


def actualizar_orden(orden_id, datos):
    with transaction.atomic():
        orden = obtener_orden(orden_id, bloquear=True)
        total = datos.get("total_pagado", orden.total_pagado)
        monto_artesano = datos.get("monto_artesano", orden.monto_artesano)
        minimo_justo = (total * Decimal("0.70")).quantize(Decimal("0.01"), rounding=ROUND_HALF_UP)
        if monto_artesano < minimo_justo:
            raise FairSplitInvalido
        return repository.actualizar(orden, datos)


def desactivar_orden(orden_id):
    with transaction.atomic():
        orden = obtener_orden(orden_id, bloquear=True)
        if orden.estado_transaccion == "Despachada":
            raise OrdenYaDespachada
        if not repository.desactivar(orden_id, timezone.now()):
            raise OrdenNoEncontrada
