import re
from decimal import Decimal

from rest_framework import serializers

from .models import Artesano


class ArtesanoSerializer(serializers.ModelSerializer):
    rut_nit = serializers.RegexField(
        regex=r"\A[0-9]{9,10}-[0-9]\Z",
        max_length=12,
        error_messages={"invalid": "Use 9 o 10 dígitos, guion y un dígito de verificación."},
    )
    biografia = serializers.CharField(required=False, allow_blank=True, min_length=50)
    coordenadas = serializers.CharField(required=False, allow_blank=True, max_length=60)

    class Meta:
        model = Artesano
        fields = (
            "id", "nombre_completo", "rut_nit", "departamento", "municipio",
            "comunidad", "biografia", "coordenadas", "created_at",
        )
        read_only_fields = ("id", "created_at")

    def validate_coordenadas(self, value):
        if not value:
            return value

        mensaje = "Use latitud y longitud separadas por coma, dentro de los rangos ±90 y ±180."
        match = re.fullmatch(r"([+-]?[0-9]+(?:\.[0-9]+)?),\s*([+-]?[0-9]+(?:\.[0-9]+)?)", value)
        if not match:
            raise serializers.ValidationError(mensaje)

        latitud, longitud = map(Decimal, match.groups())
        if abs(latitud) > 90 or abs(longitud) > 180:
            raise serializers.ValidationError(mensaje)
        return f"{match[1]}, {match[2]}"
