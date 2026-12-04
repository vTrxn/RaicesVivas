from .models import CertificadoOrigen


def activos():
    return CertificadoOrigen.objects.filter(deleted_at__isnull=True).select_related("pieza")


def obtener_activo(certificado_id, *, bloquear=False):
    queryset = activos()
    if bloquear:
        queryset = queryset.select_for_update()
    return queryset.filter(id=certificado_id).first()


def existe_para_pieza(pieza_id):
    return activos().filter(pieza_id=pieza_id).exists()


def crear(datos):
    return CertificadoOrigen.objects.create(**datos)


def actualizar(certificado, datos):
    for campo, valor in datos.items():
        setattr(certificado, campo, valor)
    certificado.save(update_fields=list(datos.keys()))
    return certificado


def desactivar(certificado_id, fecha):
    return activos().filter(id=certificado_id).update(deleted_at=fecha, valido=False) > 0
