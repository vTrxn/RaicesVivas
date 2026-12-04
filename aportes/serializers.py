from rest_framework import serializers

from .models import AporteComunitario


class AporteComunitarioSerializer(serializers.ModelSerializer):
    asociacion_id = serializers.RegexField(
        regex=r"\A[A-Z0-9\-]{3,60}\Z",
        max_length=60,
        error_messages={"invalid": "Use entre 3 y 60 caracteres en mayúsculas, números o guiones (ej. ASOC-LOCAL-01)."},
    )

    class Meta:
        model = AporteComunitario
        fields = (
            "id", "orden", "asociacion_id", "porcentaje_aplicado",
            "monto_acumulado", "destino_fondo", "created_at",
        )
        read_only_fields = ("id", "created_at")
