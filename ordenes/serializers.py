from rest_framework import serializers

from .models import OrdenCompra


class OrdenCompraSerializer(serializers.ModelSerializer):
    class Meta:
        model = OrdenCompra
        fields = (
            "id", "cliente", "total_pagado", "monto_artesano",
            "monto_fondo_comunitario", "costo_envio",
            "estado_transaccion", "created_at",
        )
        read_only_fields = ("id", "cliente", "monto_fondo_comunitario", "created_at")

    def validate_total_pagado(self, value):
        if value <= 0:
            raise serializers.ValidationError("El total pagado debe ser mayor a 0.")
        return value
