from django.db import models

from ordenes.models import OrdenCompra


class AporteComunitario(models.Model):
    orden = models.ForeignKey(OrdenCompra, on_delete=models.PROTECT, related_name="aportes")
    asociacion_id = models.CharField(max_length=60)
    porcentaje_aplicado = models.DecimalField(max_digits=5, decimal_places=2, default=5.00)
    monto_acumulado = models.DecimalField(max_digits=12, decimal_places=2)
    destino_fondo = models.CharField(max_length=120, default="Escuela_Oficios")
    created_at = models.DateTimeField(auto_now_add=True)
    deleted_at = models.DateTimeField(null=True)

    class Meta:
        db_table = "aportes_comunitarios"
        ordering = ("id",)
        constraints = [
            models.UniqueConstraint(
                fields=("orden",),
                condition=models.Q(deleted_at__isnull=True),
                name="aportes_orden_activa_unica",
            ),
        ]
