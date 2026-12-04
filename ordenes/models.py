from django.conf import settings
from django.db import models


class OrdenCompra(models.Model):
    ESTADO_CHOICES = [
        ("Pendiente", "Pendiente"),
        ("Pagada", "Pagada"),
        ("Despachada", "Despachada"),
        ("Anulada", "Anulada"),
    ]

    cliente = models.ForeignKey(settings.AUTH_USER_MODEL, on_delete=models.PROTECT, related_name="ordenes")
    total_pagado = models.DecimalField(max_digits=12, decimal_places=2)
    monto_artesano = models.DecimalField(max_digits=12, decimal_places=2)
    monto_fondo_comunitario = models.DecimalField(max_digits=12, decimal_places=2)
    costo_envio = models.DecimalField(max_digits=12, decimal_places=2, default=0)
    estado_transaccion = models.CharField(max_length=20, choices=ESTADO_CHOICES, default="Pendiente")
    created_at = models.DateTimeField(auto_now_add=True)
    deleted_at = models.DateTimeField(null=True)

    class Meta:
        db_table = "ordenes_compra"
        ordering = ("id",)
