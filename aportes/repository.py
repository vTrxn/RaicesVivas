from .models import AporteComunitario


def activos():
    return AporteComunitario.objects.filter(deleted_at__isnull=True).select_related("orden")


def obtener_activo(aporte_id, *, bloquear=False):
    queryset = activos()
    if bloquear:
        queryset = queryset.select_for_update()
    return queryset.filter(id=aporte_id).first()


def existe_para_orden(orden_id):
    return activos().filter(orden_id=orden_id).exists()


def crear(datos):
    return AporteComunitario.objects.create(**datos)


def actualizar(aporte, datos):
    for campo, valor in datos.items():
        setattr(aporte, campo, valor)
    aporte.save(update_fields=list(datos.keys()))
    return aporte


def desactivar(aporte_id, fecha):
    return activos().filter(id=aporte_id).update(deleted_at=fecha) > 0
