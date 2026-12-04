from django.db import models

from artesanos.models import Artesano
from materias_primas.models import MateriaPrima


class PiezaArtesanal(models.Model):
    ESTADO_CHOICES = [
        ("Borrador", "Borrador"),
        ("Curaduria", "En Curaduría"),
        ("Aprobado", "Aprobado"),
    ]

    artesano = models.ForeignKey(Artesano, on_delete=models.PROTECT, related_name="piezas")
    nombre_pieza = models.CharField(max_length=160)
    linea_oficio = models.CharField(max_length=100)
    horas_mano_obra = models.DecimalField(max_digits=6, decimal_places=2)
    costo_materiales = models.DecimalField(max_digits=12, decimal_places=2)
    precio_final = models.DecimalField(max_digits=12, decimal_places=2)
    estado_curaduria = models.CharField(max_length=20, choices=ESTADO_CHOICES, default="Borrador")
    materias_primas = models.ManyToManyField(
        MateriaPrima, through="PiezaMateriaPrima", related_name="piezas"
    )
    created_at = models.DateTimeField(auto_now_add=True)
    deleted_at = models.DateTimeField(null=True)

    class Meta:
        db_table = "piezas_artesanales"
        ordering = ("id",)


class PiezaMateriaPrima(models.Model):
    pieza = models.ForeignKey(PiezaArtesanal, on_delete=models.CASCADE, related_name="insumos")
    materia_prima = models.ForeignKey(MateriaPrima, on_delete=models.PROTECT)
    proporcion_uso = models.DecimalField(max_digits=5, decimal_places=2)
    created_at = models.DateTimeField(auto_now_add=True)
    deleted_at = models.DateTimeField(null=True)

    class Meta:
        db_table = "pieza_materia_prima"
        ordering = ("id",)
