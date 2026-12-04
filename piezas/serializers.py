from rest_framework import serializers

from .models import PiezaArtesanal, PiezaMateriaPrima


class PiezaMateriaPrimaSerializer(serializers.ModelSerializer):
    class Meta:
        model = PiezaMateriaPrima
        fields = ("materia_prima", "proporcion_uso")


class PiezaArtesanalSerializer(serializers.ModelSerializer):
    insumos = PiezaMateriaPrimaSerializer(many=True, required=False)

    class Meta:
        model = PiezaArtesanal
        fields = (
            "id", "artesano", "nombre_pieza", "linea_oficio",
            "horas_mano_obra", "costo_materiales", "precio_final",
            "estado_curaduria", "insumos", "created_at",
        )
        read_only_fields = ("id", "created_at")

    def validate_precio_final(self, value):
        if value <= 0:
            raise serializers.ValidationError("El precio final debe ser mayor a 0.")
        return value
