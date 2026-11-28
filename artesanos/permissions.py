from rest_framework.permissions import BasePermission

GRUPO_CURADORES = "Curadores"


class EsCurador(BasePermission):
    message = "Esta operación requiere el rol de curador."

    def has_permission(self, request, view):
        usuario = request.user
        return bool(
            usuario
            and usuario.is_authenticated
            and usuario.groups.filter(name=GRUPO_CURADORES).exists()
        )
