from .models import MateriaPrima


def activos():
    return MateriaPrima.objects.filter(deleted_at__isnull=True)


def obtener_activo(materia_id, *, bloquear=False):
    queryset = activos()
    if bloquear:
        queryset = queryset.select_for_update()
    return queryset.filter(id=materia_id).first()


def existe_nombre_activo(nombre_materia, *, excluir_id=None):
    queryset = activos().filter(nombre_materia__iexact=nombre_materia)
    if excluir_id is not None:
        queryset = queryset.exclude(id=excluir_id)
    return queryset.exists()


def crear(datos):
    return MateriaPrima.objects.create(**datos)


def actualizar(materia, datos):
    for campo, valor in datos.items():
        setattr(materia, campo, valor)
    materia.save(update_fields=list(datos.keys()))
    return materia


def desactivar(materia_id, fecha):
    return activos().filter(id=materia_id).update(deleted_at=fecha) > 0
