from django.db import models


class MateriaPrima(models.Model):
    TIPO_ORIGEN_CHOICES = [
        ("vegetal", "Vegetal"),
        ("mineral", "Mineral"),
        ("animal", "Animal"),
    ]

    nombre_materia = models.CharField(max_length=120)
    tipo_origen = models.CharField(max_length=20, choices=TIPO_ORIGEN_CHOICES)
    origen_recoleccion = models.CharField(max_length=160)
    es_sostenible = models.BooleanField(default=True)
    en_veda_ambiental = models.BooleanField(default=False)
    created_at = models.DateTimeField(auto_now_add=True)
    deleted_at = models.DateTimeField(null=True)

    class Meta:
        db_table = "materias_primas"
        ordering = ("id",)
        constraints = [
            models.UniqueConstraint(
                fields=("nombre_materia",),
                condition=models.Q(deleted_at__isnull=True),
                name="materias_primas_nombre_activo_unico",
            ),
        ]
