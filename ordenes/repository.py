from .models import OrdenCompra


def activos():
    return OrdenCompra.objects.filter(deleted_at__isnull=True).select_related("cliente")


def obtener_activo(orden_id, *, bloquear=False):
    queryset = activos()
    if bloquear:
        queryset = queryset.select_for_update()
    return queryset.filter(id=orden_id).first()


def crear(datos):
    return OrdenCompra.objects.create(**datos)


def actualizar(orden, datos):
    for campo, valor in datos.items():
        setattr(orden, campo, valor)
    orden.save(update_fields=list(datos.keys()))
    return orden


def desactivar(orden_id, fecha):
    return activos().filter(id=orden_id).update(deleted_at=fecha, estado_transaccion="Anulada") > 0
