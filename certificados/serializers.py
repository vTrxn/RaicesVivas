from rest_framework import serializers

from .models import CertificadoOrigen


class CertificadoOrigenSerializer(serializers.ModelSerializer):
    denominacion_origen = serializers.RegexField(
        regex=r"\A[A-Za-zÁÉÍÓÚáéíóúÑñ0-9\s\-]{4,120}\Z",
        max_length=120,
        error_messages={"invalid": "Use entre 4 y 120 caracteres válidos para la denominación de origen."},
    )

    class Meta:
        model = CertificadoOrigen
        fields = (
            "id", "pieza", "hash_autenticidad", "denominacion_origen",
            "fecha_expedicion", "qr_token", "valido", "created_at",
        )
        read_only_fields = ("id", "hash_autenticidad", "fecha_expedicion", "qr_token", "created_at")
