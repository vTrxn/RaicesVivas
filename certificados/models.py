import uuid
from django.db import models

from piezas.models import PiezaArtesanal


class CertificadoOrigen(models.Model):
    pieza = models.ForeignKey(PiezaArtesanal, on_delete=models.PROTECT, related_name="certificados")
    hash_autenticidad = models.CharField(max_length=64)
    denominacion_origen = models.CharField(max_length=120)
    fecha_expedicion = models.DateTimeField(auto_now_add=True)
    qr_token = models.UUIDField(default=uuid.uuid4, unique=True, editable=False)
    valido = models.BooleanField(default=True)
    created_at = models.DateTimeField(auto_now_add=True)
    deleted_at = models.DateTimeField(null=True)

    class Meta:
        db_table = "certificados_origen"
        ordering = ("id",)
        constraints = [
            models.UniqueConstraint(
                fields=("pieza",),
                condition=models.Q(deleted_at__isnull=True),
                name="certificados_pieza_activa_unica",
            ),
        ]
