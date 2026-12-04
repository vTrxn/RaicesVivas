from rest_framework import serializers

from .models import MateriaPrima


class MateriaPrimaSerializer(serializers.ModelSerializer):
    nombre_materia = serializers.RegexField(
        regex=r"\A[A-Za-zÁÉÍÓÚáéíóúÑñ0-9\s\-]{3,120}\Z",
        max_length=120,
        error_messages={"invalid": "Use entre 3 y 120 caracteres (letras, números, espacios o guiones)."},
    )

    class Meta:
        model = MateriaPrima
        fields = (
            "id", "nombre_materia", "tipo_origen", "origen_recoleccion",
            "es_sostenible", "en_veda_ambiental", "created_at",
        )
        read_only_fields = ("id", "created_at")
