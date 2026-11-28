from django.db import models


class Artesano(models.Model):
    nombre_completo = models.CharField(max_length=160)
    rut_nit = models.CharField(max_length=12)
    departamento = models.CharField(max_length=80)
    municipio = models.CharField(max_length=80)
    comunidad = models.CharField(max_length=120)
    biografia = models.TextField(blank=True)
    coordenadas = models.CharField(max_length=60, blank=True)
    created_at = models.DateTimeField(auto_now_add=True)
    deleted_at = models.DateTimeField(null=True)

    class Meta:
        db_table = "artesanos"
        ordering = ("id",)
        constraints = [
            models.UniqueConstraint(
                fields=("rut_nit",),
                condition=models.Q(deleted_at__isnull=True),
                name="artesanos_rut_nit_activo_unico",
            ),
        ]
