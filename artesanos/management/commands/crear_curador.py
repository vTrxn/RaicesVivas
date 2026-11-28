from getpass import getpass

from django.contrib.auth import get_user_model, password_validation
from django.contrib.auth.models import Group
from django.core.exceptions import ValidationError
from django.core.management.base import BaseCommand, CommandError
from django.db import IntegrityError, transaction

from artesanos.permissions import GRUPO_CURADORES


class Command(BaseCommand):
    help = "Crea un usuario local en el grupo Curadores."

    def add_arguments(self, parser):
        parser.add_argument("username")

    def handle(self, *args, **options):
        username = options["username"]
        usuario_modelo = get_user_model()
        usuario = usuario_modelo(username=username)
        if usuario_modelo.objects.filter(username=username).exists():
            raise CommandError("Ya existe un usuario con ese nombre.")

        password = getpass("Contraseña del curador: ")
        if password != getpass("Confirme la contraseña: "):
            raise CommandError("Las contraseñas son diferentes.")
        try:
            usuario.full_clean(exclude=["password"])
            password_validation.validate_password(password, usuario)
        except ValidationError as error:
            raise CommandError(" ".join(error.messages)) from error

        usuario.set_password(password)
        try:
            with transaction.atomic():
                usuario.save()
                grupo, _ = Group.objects.get_or_create(name=GRUPO_CURADORES)
                usuario.groups.add(grupo)
        except IntegrityError as error:
            raise CommandError("No se pudo crear el curador. Compruebe el nombre de usuario.") from error

        self.stdout.write(self.style.SUCCESS(f"Curador creado: {username}"))
