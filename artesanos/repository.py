from .models import Artesano


def activos():
    return Artesano.objects.filter(deleted_at__isnull=True)


def obtener_activo(artesano_id, *, bloquear=False):
    consulta = activos()
    if bloquear:
        consulta = consulta.select_for_update()
    return consulta.filter(pk=artesano_id).first()


def existe_rut_activo(rut_nit, *, excluir_id=None):
    return activos().filter(rut_nit=rut_nit).exclude(pk=excluir_id).exists()


def crear(datos):
    return Artesano.objects.create(**datos)


def actualizar(artesano, datos):
    for campo, valor in datos.items():
        setattr(artesano, campo, valor)
    if datos:
        artesano.save(update_fields=tuple(datos))
    return artesano


def desactivar(artesano_id, fecha):
    return activos().filter(pk=artesano_id).update(deleted_at=fecha)
