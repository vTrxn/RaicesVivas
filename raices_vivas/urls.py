from django.urls import include, path
from django.views.generic import TemplateView
from rest_framework_simplejwt.views import TokenObtainPairView, TokenRefreshView

urlpatterns = [
    path("", TemplateView.as_view(template_name="artesanos/inicio.html"), name="inicio"),
    path("api/token/", TokenObtainPairView.as_view(), name="token"),
    path("api/token/refresh/", TokenRefreshView.as_view(), name="token-refresh"),
    path("api/artesanos/", include("artesanos.urls")),
    path("api/materias-primas/", include("materias_primas.urls")),
    path("api/piezas/", include("piezas.urls")),
    path("api/certificados/", include("certificados.urls")),
    path("api/ordenes/", include("ordenes.urls")),
    path("api/aportes/", include("aportes.urls")),
]
