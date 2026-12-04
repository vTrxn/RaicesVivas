import hashlib
from django.db import IntegrityError, transaction
from django.utils import timezone

from piezas import repository as piezas_repo
from . import repository


class CertificadoNoEncontrado(Exception):
    pass


class PiezaNoAprobada(Exception):
    pass


class CertificadoDuplicado(Exception):
    pass


def listar_certificados():
    return repository.activos()


def obtener_certificado(certificado_id, *, bloquear=False):
    certificado = repository.obtener_activo(certificado_id, bloquear=bloquear)
    if certificado is None:
        raise CertificadoNoEncontrado
    return certificado


def crear_certificado(datos):
    pieza = piezas_repo.obtener_activo(datos["pieza"].id)
    if pieza is None or pieza.estado_curaduria != "Aprobado":
        raise PiezaNoAprobada

    if repository.existe_para_pieza(pieza.id):
        raise CertificadoDuplicado

    cadena = f"{pieza.id}|{pieza.artesano_id}|{pieza.nombre_pieza}|{datos['denominacion_origen']}|{timezone.now().isoformat()}"
    datos["hash_autenticidad"] = hashlib.sha256(cadena.encode("utf-8")).hexdigest()

    try:
        with transaction.atomic():
            return repository.crear(datos)
    except IntegrityError as error:
        raise CertificadoDuplicado from error


def actualizar_certificado(certificado_id, datos):
    with transaction.atomic():
        certificado = obtener_certificado(certificado_id, bloquear=True)
        return repository.actualizar(certificado, datos)


def desactivar_certificado(certificado_id):
    if not repository.desactivar(certificado_id, timezone.now()):
        raise CertificadoNoEncontrado
