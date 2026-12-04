from .models import PiezaArtesanal, PiezaMateriaPrima


def activos():
    return PiezaArtesanal.objects.filter(deleted_at__isnull=True).select_related("artesano")


def obtener_activo(pieza_id, *, bloquear=False):
    queryset = activos()
    if bloquear:
        queryset = queryset.select_for_update()
    return queryset.filter(id=pieza_id).first()


def crear(datos, insumos=None):
    pieza = PiezaArtesanal.objects.create(**datos)
    if insumos:
        for item in insumos:
            PiezaMateriaPrima.objects.create(pieza=pieza, **item)
    return pieza


def actualizar(pieza, datos):
    for campo, valor in datos.items():
        setattr(pieza, campo, valor)
    pieza.save(update_fields=list(datos.keys()))
    return pieza


def desactivar(pieza_id, fecha):
    return activos().filter(id=pieza_id).update(deleted_at=fecha) > 0


def tiene_materia_en_veda(pieza):
    return pieza.insumos.filter(
        deleted_at__isnull=True, materia_prima__en_veda_ambiental=True
    ).exists()
